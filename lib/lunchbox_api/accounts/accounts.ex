defmodule LunchboxApi.Accounts do
  @moduledoc """
  Users, their login tokens and the emailed codes they sign in with. There are no passwords.

  The app makes up a random `verifier`, keeps it, and sends its SHA-256 as the `challenge`
  when it asks for a code (as PKCE does). The code only works together with the verifier,
  so an email that is stolen, forwarded or opened by a link scanner signs nobody in.

  Tokens are 256 random bits, and only their SHA-256 is stored. Nothing here relies on
  RSA or elliptic curves, which a quantum computer would break, and unlike a JWT a
  token stops working the moment its row is deleted.

  Codes are short enough to type, so they are stored as an HMAC keyed with the server's
  secret: reading the database is not enough to work one out.
  """

  import Ecto.Query, warn: false

  require Logger

  alias LunchboxApi.Accounts.{CodeEmail, LoginCode, LoginLimiter, User, UserToken}
  alias LunchboxApi.{Mailer, Repo}

  @token_bytes 32
  @token_days 3
  @code_minutes 5
  @max_guesses 5
  @max_codes_per_email 3
  @max_mails 100
  # Per day: mail to strangers must leave some of the mail service's 300 a day for users.
  @max_new_addresses 150
  @max_daily_per_email 10

  @doc """
  Emails a sign-in code that works for `sign_in/2` with the verifier behind `challenge`.

  Works in the background, so neither the answer nor its timing tells who has an account.
  """
  def request_code(attrs) do
    with {:ok, login} <- attrs |> LoginCode.changeset() |> Ecto.Changeset.apply_action(:insert),
         {:allowed, true} <-
           {:allowed, LoginLimiter.allow?({:mail, login.email}, @max_codes_per_email)} do
      Task.Supervisor.start_child(LunchboxApi.TaskSupervisor, fn -> mail_code(login) end)
      :ok
    else
      {:allowed, false} -> {:error, :too_many_requests}
      {:error, changeset} -> {:error, changeset}
    end
  end

  defp mail_code(%LoginCode{email: email} = login) do
    with true <- may_mail?(email),
         {:ok, _} <- email |> CodeEmail.new(new_code(login)) |> Mailer.deliver() do
      :ok
    else
      false -> Logger.warning("Mail limit reached, login code not sent")
      {:error, reason} -> Logger.error("Sending a login code failed: #{inspect(reason)}")
    end
  end

  defp may_mail?(email) do
    known? = Repo.exists?(from u in User, where: u.email == ^email)

    # Looks before counting: an address past its limit must not use up the one for all new
    # addresses, and made-up addresses must not fill the memory until midnight.
    LoginLimiter.daily_left?({:mail, email}, @max_daily_per_email) and
      (known? or LoginLimiter.allow_daily?(:new_addresses, @max_new_addresses)) and
      LoginLimiter.allow_daily?({:mail, email}, @max_daily_per_email) and
      LoginLimiter.allow?(:mails, @max_mails)
  end

  defp new_code(login) do
    Repo.delete_all(from c in LoginCode, where: c.inserted_at <= ^oldest_code())
    <<first::binary-size(4), last::binary>> = code = Base.encode32(:crypto.strong_rand_bytes(5))

    # Asking again adds a code: the first email may just be slow.
    Repo.insert!(%{login | code_hash: code_hash(login.challenge, code)})

    first <> "-" <> last
  end

  @doc """
  Exchanges an emailed code for a session token, creating the user on their first sign-in.
  """
  def sign_in(code, verifier)
      when is_binary(code) and byte_size(code) <= 64 and
             is_binary(verifier) and byte_size(verifier) <= 128 do
    code = code |> String.upcase() |> String.replace(~r/[\s-]/, "")
    challenge = verifier |> hash() |> Base.url_encode64(padding: false)
    hash = code_hash(challenge, code)

    case Enum.find(count_guess(challenge), &Plug.Crypto.secure_compare(&1.code_hash, hash)) do
      nil -> {:error, :invalid_code}
      login -> Repo.transaction(fn -> open_session(login) end)
    end
  end

  def sign_in(_code, _verifier), do: {:error, :invalid_code}

  # Counts before comparing, so parallel guesses can't get past the limit.
  defp count_guess(challenge) do
    live =
      from c in LoginCode,
        where: c.challenge == ^challenge and c.attempts < @max_guesses,
        where: c.inserted_at > ^oldest_code(),
        select: c

    {_count, logins} = Repo.update_all(live, inc: [attempts: 1])
    logins
  end

  defp open_session(%LoginCode{challenge: challenge, email: email}) do
    # Deleting is what claims the code, so two requests can't both use it.
    case Repo.delete_all(from c in LoginCode, where: c.challenge == ^challenge) do
      {count, _} when count > 0 ->
        Repo.insert!(%User{email: email}, on_conflict: :nothing, conflict_target: :email)
        user = Repo.get_by!(User, email: email)
        {:ok, token} = create_token(user)
        {user, token}

      {0, _} ->
        Repo.rollback(:invalid_code)
    end
  end

  defp code_hash(challenge, code) do
    secret = LunchboxApiWeb.Endpoint.config(:secret_key_base)
    :crypto.mac(:hmac, :sha256, secret, Enum.join(["login", challenge, code], "\n"))
  end

  @doc "Creates a token for `user`. This is the only time the raw token exists on the server."
  def create_token(%User{id: id}) do
    Repo.delete_all(
      from t in UserToken, where: t.user_id == ^id and t.inserted_at <= ^oldest_valid()
    )

    token = @token_bytes |> :crypto.strong_rand_bytes() |> Base.url_encode64(padding: false)
    Repo.insert!(%UserToken{user_id: id, token_hash: hash(token)})
    {:ok, token}
  end

  @doc "Returns the user a live token belongs to, or nil."
  def get_user_by_token(token) do
    Repo.one(
      from u in User,
        join: t in UserToken,
        on: t.user_id == u.id,
        where: t.token_hash == ^hash(token),
        where: t.inserted_at > ^oldest_valid()
    )
  end

  def delete_token(token) do
    Repo.delete_all(from t in UserToken, where: t.token_hash == ^hash(token))
    :ok
  end

  @doc "Signs the user out on every device, for when one is lost."
  def delete_all_tokens(%User{id: id}) do
    Repo.delete_all(from t in UserToken, where: t.user_id == ^id)
    :ok
  end

  @doc "Deletes the user together with their tokens and foods."
  def delete_user(%User{} = user), do: Repo.delete(user)

  defp hash(token), do: :crypto.hash(:sha256, token)
  defp oldest_code, do: NaiveDateTime.add(NaiveDateTime.utc_now(), -@code_minutes, :minute)
  defp oldest_valid, do: NaiveDateTime.add(NaiveDateTime.utc_now(), -@token_days, :day)
end
