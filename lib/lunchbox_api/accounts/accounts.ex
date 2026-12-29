defmodule LunchboxApi.Accounts do
  @moduledoc """
  Users, their login tokens and the codes emailed to them.

  Tokens are 256 random bits, and only their SHA-256 is stored. Nothing here relies on
  RSA or elliptic curves, which a quantum computer would break, and unlike a JWT a
  token stops working the moment its row is deleted.

  Codes are short enough to type, so they are stored as an HMAC keyed with the server's
  secret: reading the database is not enough to work one out.
  """

  import Ecto.Query, warn: false

  require Logger

  alias LunchboxApi.Accounts.{CodeEmail, LoginLimiter, User, UserToken}
  alias LunchboxApi.{Mailer, Repo}

  @token_bytes 32
  @token_days 60
  @max_sign_ups 50
  @code_minutes 15
  @max_codes_per_email 3
  @max_mails 100

  @doc "Creates an unverified user and emails them a code for `verify_email/3`."
  def register_user(attrs) do
    if LoginLimiter.allow?(:sign_ups, @max_sign_ups),
      do: create_user(attrs),
      else: {:error, :too_many_requests}
  end

  defp create_user(attrs) do
    with {:ok, user} <- LoginLimiter.hashing(fn -> insert_user(attrs) end) do
      send_code(user.email, "verify")
      {:ok, user}
    end
  end

  defp insert_user(attrs),
    do: %User{} |> User.registration_changeset(attrs) |> Repo.insert()

  @doc "Checks a login. Unverified users get a new code by email and `{:error, :unverified}`."
  # The size limit keeps made-up emails from filling the limiter's memory.
  def authenticate(email, password)
      when is_binary(email) and byte_size(email) <= 200 and is_binary(password) do
    email = User.normalize_email(email)

    if LoginLimiter.allow?(email) do
      LoginLimiter.hashing(fn -> check_password(email, password) end)
    else
      {:error, :too_many_requests}
    end
  end

  def authenticate(_email, _password), do: {:error, :unauthorized}

  defp check_password(email, password) do
    user = Repo.get_by(User, email: email)

    if valid_password?(user, password) do
      LoginLimiter.reset(email)
      if user.verified_at, do: {:ok, user}, else: resend_code(email)
    else
      {:error, :unauthorized}
    end
  end

  defp resend_code(email) do
    send_code(email, "verify")
    {:error, :unverified}
  end

  # Spends the same time on unknown emails, so timing doesn't reveal who has an account.
  defp valid_password?(nil, _password), do: Argon2.no_user_verify()
  defp valid_password?(user, password), do: Argon2.verify_pass(password, user.password_hash)

  @doc """
  Emails a code for `context`, "verify" or "reset", if `email` has an account.

  Works in the background, so neither the answer nor its timing tells who has one.
  """
  def send_code(email, context) when is_binary(email) and byte_size(email) <= 200 do
    email = User.normalize_email(email)

    if LoginLimiter.allow?({:mail, email}, @max_codes_per_email) do
      Task.Supervisor.start_child(LunchboxApi.TaskSupervisor, fn -> mail_code(email, context) end)
      :ok
    else
      {:error, :too_many_requests}
    end
  end

  def send_code(_email, _context), do: :ok

  defp mail_code(email, context) do
    with %User{} = user <- Repo.get_by(User, email: email),
         {:allowed, true} <- {:allowed, LoginLimiter.allow?(:mails, @max_mails)},
         code = new_code(user, context),
         {:ok, _} <- email |> CodeEmail.new(context, code) |> Mailer.deliver() do
      :ok
    else
      nil -> :ok
      {:allowed, false} -> Logger.warning("Mail limit reached, #{context} code not sent")
      {:error, reason} -> Logger.error("Sending a #{context} code failed: #{inspect(reason)}")
    end
  end

  defp new_code(user, context) do
    Repo.delete_all(
      from t in UserToken,
        where:
          t.user_id == ^user.id and t.context != "session" and t.inserted_at <= ^oldest_code()
    )

    <<first::binary-size(4), last::binary>> = code = Base.encode32(:crypto.strong_rand_bytes(5))

    Repo.insert!(%UserToken{
      user_id: user.id,
      context: context,
      token_hash: code_hash(context, user.email, code)
    })

    first <> "-" <> last
  end

  @doc """
  Marks the user's email as theirs, given the code sent to it.

  Needs the password too: otherwise someone could sign up with another person's address
  and have its owner switch on that account by entering the code.
  """
  def verify_email(email, code, password) when is_binary(password),
    do: use_code("verify", email, code, password)

  def verify_email(_email, _code, _password), do: {:error, :invalid_code}

  @doc "Sets a new password, given the code sent to `email`, and ends all of the user's sessions."
  def reset_password(email, code, password),
    do: use_code("reset", email, code, password)

  defp use_code(context, email, code, password)
       when is_binary(email) and byte_size(email) <= 200 and
              is_binary(code) and byte_size(code) <= 64 do
    email = User.normalize_email(email)

    if LoginLimiter.allow?({:code, email}),
      do: Repo.transaction(fn -> redeem_code(context, email, code, password) end),
      else: {:error, :too_many_requests}
  end

  defp use_code(_context, _email, _code, _password), do: {:error, :invalid_code}

  # Rolls back, keeping the code, when the password is refused.
  defp redeem_code(context, email, code, password) do
    with {:ok, user} <- take_code(context, email, code),
         {:ok, user} <- LoginLimiter.hashing(fn -> verify(context, user, password) end) do
      Repo.delete_all(from t in UserToken, where: t.user_id == ^user.id)
      user
    else
      {:error, reason} -> Repo.rollback(reason)
    end
  end

  # Deleting is what claims the code, so two requests can't both use it.
  defp take_code(context, email, code) do
    code = code |> String.upcase() |> String.replace(~r/[\s-]/, "")

    query =
      from t in UserToken,
        join: u in User,
        on: u.id == t.user_id,
        where: u.email == ^email and t.context == ^context,
        where: t.token_hash == ^code_hash(context, email, code),
        where: t.inserted_at > ^oldest_code(),
        select: u

    case Repo.delete_all(query) do
      {1, [user]} -> {:ok, user}
      {0, _} -> {:error, :invalid_code}
    end
  end

  defp verify("verify", user, password) do
    if valid_password?(user, password),
      do: user |> verified() |> Repo.update(),
      else: {:error, :unauthorized}
  end

  # A reset code proves the user reads this mailbox just as well.
  defp verify("reset", user, password),
    do: user |> verified() |> User.password_changeset(%{password: password}) |> Repo.update()

  defp verified(user),
    do: Ecto.Changeset.change(user, verified_at: NaiveDateTime.utc_now(:second))

  defp code_hash(context, email, code) do
    secret = LunchboxApiWeb.Endpoint.config(:secret_key_base)
    :crypto.mac(:hmac, :sha256, secret, Enum.join([context, email, code], "\n"))
  end

  @doc """
  Creates a token for `user`. This is the only time the raw token exists on the server.

  Refused if the password changed since `user` was loaded, or a login racing with a reset
  would survive it. The lock makes one wait for the other.
  """
  def create_token(%User{id: id, password_hash: password_hash}) do
    current = from u in User, where: u.id == ^id and u.password_hash == ^password_hash

    Repo.transaction(fn ->
      if !Repo.one(from u in current, select: u.id, lock: "FOR UPDATE"),
        do: Repo.rollback(:unauthorized)

      Repo.delete_all(
        from t in UserToken, where: t.user_id == ^id and t.inserted_at <= ^oldest_valid()
      )

      token = @token_bytes |> :crypto.strong_rand_bytes() |> Base.url_encode64(padding: false)
      Repo.insert!(%UserToken{user_id: id, token_hash: hash(token)})
      token
    end)
  end

  @doc "Returns the user a live token belongs to, or nil."
  def get_user_by_token(token) do
    Repo.one(
      from u in User,
        join: t in UserToken,
        on: t.user_id == u.id,
        where: t.token_hash == ^hash(token) and t.context == "session",
        where: t.inserted_at > ^oldest_valid()
    )
  end

  def delete_token(token) do
    Repo.delete_all(from t in UserToken, where: t.token_hash == ^hash(token))
    :ok
  end

  @doc "Deletes the user together with their tokens and foods."
  def delete_user(%User{} = user), do: Repo.delete(user)

  defp hash(token), do: :crypto.hash(:sha256, token)
  defp oldest_code, do: NaiveDateTime.add(NaiveDateTime.utc_now(), -@code_minutes, :minute)
  defp oldest_valid, do: NaiveDateTime.add(NaiveDateTime.utc_now(), -@token_days, :day)
end
