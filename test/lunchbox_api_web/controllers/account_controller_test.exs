defmodule LunchboxApiWeb.AccountControllerTest do
  use LunchboxApiWeb.ConnCase

  alias LunchboxApi.{Accounts, Lunchbox, Repo}
  alias LunchboxApi.Accounts.{LoginLimiter, User, UserToken}

  @password "correct horse battery"

  setup do
    :ets.delete_all_objects(LoginLimiter)
    :ok
  end

  defp register(conn, email, password \\ @password),
    do: post(conn, "/api/v1/users", user: %{email: email, password: password})

  defp login(conn, email, password),
    do: post(conn, "/api/v1/session", user: %{email: email, password: password})

  defp foods(token),
    do:
      build_conn() |> put_req_header("authorization", "Bearer " <> token) |> get("/api/v1/foods")

  defp verify(email, code, password \\ @password),
    do:
      post(build_conn(), "/api/v1/users/verify",
        user: %{email: email, code: code, password: password}
      )

  defp forgot(email),
    do: post(build_conn(), "/api/v1/password/forgot", user: %{email: email})

  defp reset(email, code, password),
    do:
      post(build_conn(), "/api/v1/password/reset",
        user: %{email: email, code: code, password: password}
      )

  # The code in the next email sent to `address`.
  defp mailed_code(address) do
    assert_receive {:email, %{to: [{_, ^address}], text_body: text}}, 1000
    [code] = Regex.run(~r/^[A-Z2-7]{4}-[A-Z2-7]{4}$/m, text)
    code
  end

  test "registering gives no token until the emailed code proves the address", %{conn: conn} do
    data = json_response(register(conn, " Ann@Example.com "), 201)["data"]
    assert %{"email" => "ann@example.com", "id" => _} = data
    refute data["token"]
    code = mailed_code("ann@example.com")

    assert json_response(verify("ann@example.com", "AAAA-AAAA"), 422)["errors"]["code"]
    assert json_response(verify("bob@example.com", code), 422)["errors"]["code"]
    assert json_response(verify("ann@example.com", %{"a" => 1}), 422)["errors"]["code"]

    typed = code |> String.downcase() |> String.replace("-", " ")
    data = json_response(verify("Ann@example.com", typed), 201)["data"]
    assert json_response(foods(data["token"]), 200)["data"] == []
    assert verify("ann@example.com", code).status == 422
  end

  test "neither passwords, tokens nor codes are stored readable", %{conn: conn} do
    register(conn, "ann@example.com")
    code = mailed_code("ann@example.com")
    assert "$argon2id$" <> _ = Repo.get_by!(User, email: "ann@example.com").password_hash
    # A plain hash of so short a code could be reversed by anyone reading the database.
    assert [%{token_hash: hash}] = Repo.all(UserToken)

    refute hash in [
             :crypto.hash(:sha256, code),
             :crypto.hash(:sha256, String.replace(code, "-", ""))
           ]

    token = json_response(verify("ann@example.com", code), 201)["data"]["token"]
    assert [%{token_hash: hash}] = Repo.all(UserToken)
    assert hash == :crypto.hash(:sha256, token)
    assert byte_size(Base.url_decode64!(token, padding: false)) == 32
  end

  test "an unverified user who logs in gets a new code instead of a token", %{conn: conn} do
    register(conn, "ann@example.com")
    first = mailed_code("ann@example.com")
    assert login(conn, "ann@example.com", "wrong password!").status == 401
    refute_receive {:email, _}, 50
    assert login(conn, "ann@example.com", @password).status == 403
    assert mailed_code("ann@example.com") != first
    assert verify("ann@example.com", first).status == 201
    assert login(conn, "ann@example.com", @password).status == 201
  end

  test "a forgotten password can be reset by email, which ends every session", %{conn: conn} do
    user = user_fixture("ann@example.com")
    {:ok, stolen} = Accounts.create_token(user)
    assert response(forgot("Ann@example.com"), 204)
    code = mailed_code("ann@example.com")

    # A rejected password doesn't use up the code.
    assert json_response(reset("ann@example.com", code, "short"), 422)["errors"]["password"]
    data = json_response(reset("ann@example.com", code, "a brand new password"), 201)["data"]
    assert foods(data["token"]).status == 200
    assert foods(stolen).status == 401
    assert login(conn, "ann@example.com", @password).status == 401
    assert login(conn, "ann@example.com", "a brand new password").status == 201
    assert reset("ann@example.com", code, "yet another password").status == 422
  end

  test "resetting also takes an address back from whoever registered it first", %{conn: conn} do
    register(conn, "ann@example.com", "somebody else's password")
    verify_code = mailed_code("ann@example.com")
    forgot("ann@example.com")
    code = mailed_code("ann@example.com")
    assert reset("ann@example.com", verify_code, "a brand new password").status == 422
    assert verify("ann@example.com", code).status == 422
    # Ann entering the code must not switch on the password somebody else chose.
    assert verify("ann@example.com", verify_code).status == 401
    refute Repo.get_by!(User, email: "ann@example.com").verified_at
    assert reset("ann@example.com", code, "a brand new password").status == 201
    assert verify("ann@example.com", verify_code).status == 422
  end

  test "a login that was checked before a reset gets no token after it" do
    user = user_fixture("ann@example.com")
    forgot("ann@example.com")
    code = mailed_code("ann@example.com")
    {:ok, checked} = Accounts.authenticate("ann@example.com", @password)
    assert reset("ann@example.com", code, "a brand new password").status == 201
    assert Accounts.create_token(checked) == {:error, :unauthorized}
    assert Accounts.create_token(%{user | id: -1}) == {:error, :unauthorized}
  end

  test "asking to reset an unknown address answers the same and sends nothing" do
    assert response(forgot("nobody@example.com"), 204)
    assert response(forgot(%{"a" => 1}), 204)
    refute_receive {:email, _}, 100
  end

  test "codes expire, can't be guessed forever and never work as a login token" do
    user_fixture("ann@example.com")
    forgot("ann@example.com")
    code = mailed_code("ann@example.com")
    assert foods(code).status == 401

    for _ <- 1..10, do: reset("ann@example.com", "AAAA-AAAA", "a brand new password")
    assert reset("ann@example.com", code, "a brand new password").status == 429

    :ets.delete_all_objects(LoginLimiter)
    old = NaiveDateTime.add(NaiveDateTime.utc_now(:second), -16, :minute)
    Repo.update_all(UserToken, set: [inserted_at: old])
    assert reset("ann@example.com", code, "a brand new password").status == 422
  end

  defmodule BrokenMailer do
    use Swoosh.Adapter
    def deliver(_email, _config), do: {:error, :auth_failed}
  end

  test "a mail that can't be sent is logged, without the code or the address", %{conn: conn} do
    mailer = Application.fetch_env!(:lunchbox_api, LunchboxApi.Mailer)
    on_exit(fn -> Application.put_env(:lunchbox_api, LunchboxApi.Mailer, mailer) end)
    Application.put_env(:lunchbox_api, LunchboxApi.Mailer, adapter: BrokenMailer)

    log = log_of_mails(fn -> assert register(conn, "ann@example.com").status == 201 end)
    assert log =~ "Sending a verify code failed: :auth_failed"
    refute log =~ "ann@example.com"
    refute log =~ ~r/[A-Z2-7]{4}-[A-Z2-7]{4}/
  end

  test "all mails together are capped, which is logged" do
    user_fixture("ann@example.com")
    for _ <- 1..100, do: LoginLimiter.allow?(:mails, 100)
    log = log_of_mails(fn -> assert forgot("ann@example.com").status == 204 end)
    assert log =~ "Mail limit reached, reset code not sent"
    refute_receive {:email, _}, 50
  end

  # Runs `fun` and waits for the background mails it started.
  defp log_of_mails(fun) do
    ExUnit.CaptureLog.capture_log(fn ->
      fun.()

      for pid <- Task.Supervisor.children(LunchboxApi.TaskSupervisor) do
        ref = Process.monitor(pid)
        assert_receive {:DOWN, ^ref, _, _, _}, 1000
      end
    end)
  end

  test "nobody can flood an inbox" do
    user_fixture("ann@example.com")
    for _ <- 1..3, do: assert(forgot("ann@example.com").status == 204)
    assert forgot("ann@example.com").status == 429
    for _ <- 1..3, do: mailed_code("ann@example.com")
    refute_receive {:email, _}, 50
  end

  test "rejects weak passwords, bad emails and taken emails", %{conn: conn} do
    assert json_response(register(conn, "a@example.com", "short"), 422)["errors"]["password"]
    assert json_response(register(conn, "nope"), 422)["errors"]["email"]
    assert json_response(register(conn, "a@example.com"), 201)
    assert json_response(register(conn, "A@example.com"), 422)["errors"]["email"]
  end

  test "login accepts the right password and answers wrong and unknown alike", %{conn: conn} do
    user_fixture("ann@example.com")
    assert json_response(login(conn, "Ann@example.com", @password), 201)["data"]["token"]
    wrong = json_response(login(conn, "ann@example.com", "wrong password!"), 401)
    assert wrong == json_response(login(conn, "bob@example.com", "wrong password!"), 401)
    assert json_response(login(conn, %{"a" => 1}, nil), 401)
  end

  test "guessing is cut off, even with the right password, until the window ends", %{conn: conn} do
    user_fixture("ann@example.com")
    for _ <- 1..10, do: assert(login(conn, "ann@example.com", "wrong password!").status == 401)
    assert login(conn, "ann@example.com", @password).status == 429

    send(LoginLimiter, :new_window)
    :sys.get_state(LoginLimiter)
    assert login(conn, "ann@example.com", @password).status == 201
  end

  test "sign-ups are capped in total, and only two passwords are hashed at once", %{conn: conn} do
    LoginLimiter.hashing(fn ->
      assert register(conn, "a@example.com").status == 201

      LoginLimiter.hashing(fn ->
        assert register(conn, "b@example.com").status == 503
        assert login(conn, "a@example.com", @password).status == 503
      end)
    end)

    assert register(conn, "b@example.com").status == 201
    for _ <- 1..50, do: LoginLimiter.allow?(:sign_ups, 50)
    assert register(conn, "c@example.com").status == 429
  end

  test "the API refuses missing, unknown and expired tokens and the old shared login" do
    assert json_response(get(build_conn(), "/api/v1/foods"), 401)
    assert foods("made-up").status == 401

    basic = Plug.BasicAuth.encode_basic_auth("specialUserName", "superSecretPassword")

    assert build_conn()
           |> put_req_header("authorization", basic)
           |> get("/api/v1/foods")
           |> response(401)

    {:ok, token} = Accounts.create_token(user_fixture())
    assert foods(token).status == 200

    Repo.update_all(UserToken,
      set: [inserted_at: NaiveDateTime.add(~N[2026-01-01 00:00:00], -1, :day)]
    )

    assert foods(token).status == 401
  end

  test "logout ends only this session" do
    user = user_fixture()
    [{:ok, here}, {:ok, elsewhere}] = for _ <- 1..2, do: Accounts.create_token(user)
    conn = put_req_header(build_conn(), "authorization", "Bearer " <> here)
    assert response(delete(conn, "/api/v1/session"), 204)
    assert foods(here).status == 401
    assert foods(elsewhere).status == 200
  end

  test "deleting the account removes the user, their foods and tokens, and nobody else's" do
    [user, other] = [user_fixture(), user_fixture()]
    for owner <- [user, other], do: Lunchbox.create_food(owner, %{name: "a", status: "packed"})
    {:ok, token} = Accounts.create_token(user)
    conn = put_req_header(build_conn(), "authorization", "Bearer " <> token)
    assert response(delete(conn, "/api/v1/users/me"), 204)
    assert foods(token).status == 401
    assert [%{user_id: id}] = Repo.all(Lunchbox.Food)
    assert id == other.id
  end
end
