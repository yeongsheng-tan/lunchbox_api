defmodule LunchboxApiWeb.AccountControllerTest do
  use LunchboxApiWeb.ConnCase

  alias LunchboxApi.{Accounts, Lunchbox, Repo}
  alias LunchboxApi.Accounts.{LoginCode, LoginLimiter, User, UserToken}

  setup do
    :ets.delete_all_objects(LoginLimiter)
    :ok
  end

  # What the app keeps on the phone, and the hash of it that it sends.
  defp verifier, do: Base.url_encode64(:crypto.strong_rand_bytes(32), padding: false)
  defp challenge(verifier), do: Base.url_encode64(:crypto.hash(:sha256, verifier), padding: false)

  defp request_code(email, verifier),
    do:
      post(build_conn(), "/api/v1/login", login: %{email: email, challenge: challenge(verifier)})

  defp sign_in(code, verifier),
    do: post(build_conn(), "/api/v1/session", login: %{code: code, verifier: verifier})

  defp foods(token),
    do:
      build_conn() |> put_req_header("authorization", "Bearer " <> token) |> get("/api/v1/foods")

  defp mail_text(address) do
    assert_receive {:email, %{to: [{_, ^address}], text_body: text}}, 1000
    text
  end

  defp age(schema, seconds) do
    then = NaiveDateTime.add(NaiveDateTime.utc_now(:second), -seconds, :second)
    Repo.update_all(schema, set: [inserted_at: then])
  end

  # The code in the next email sent to `address`.
  defp mailed_code(address) do
    [code] = Regex.run(~r/^[A-Z2-7]{4}-[A-Z2-7]{4}$/m, mail_text(address))
    code
  end

  test "a new address gets an account only once its emailed code is used" do
    phone = verifier()
    assert response(request_code(" Ann@Example.com ", phone), 204)
    code = mailed_code("ann@example.com")
    assert Repo.all(User) == []

    typed = code |> String.downcase() |> String.replace("-", " ")
    conn = sign_in(typed, phone)
    assert get_resp_header(conn, "cache-control") == ["no-store"]
    assert %{"email" => "ann@example.com", "token" => token} = json_response(conn, 201)["data"]
    assert json_response(foods(token), 200)["data"] == []
    assert json_response(sign_in(code, phone), 422)["errors"]["code"]
  end

  test "an existing user gets the same account back, and other sessions go on" do
    user = user_fixture("ann@example.com")
    {:ok, elsewhere} = Accounts.create_token(user)
    phone = verifier()
    request_code("Ann@example.com", phone)
    data = json_response(sign_in(mailed_code("ann@example.com"), phone), 201)["data"]
    assert data["id"] == user.id
    assert foods(elsewhere).status == 200
  end

  test "a stolen email is useless without the phone that asked for it" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")
    assert sign_in(code, verifier()).status == 422
    # What travels to the server first is a hash, which doesn't work either.
    assert sign_in(code, challenge(phone)).status == 422
    assert sign_in(code, phone).status == 201
  end

  test "a code someone else asked for can't sign them in with a guess at ours" do
    [ours, theirs] = [verifier(), verifier()]
    request_code("ann@example.com", ours)
    code = mailed_code("ann@example.com")
    request_code("ann@example.com", theirs)
    mailed_code("ann@example.com")
    assert sign_in(code, theirs).status == 422
  end

  test "the email's link opens the sign-in page and keeps the code out of requests and logs" do
    request_code("ann@example.com", verifier())
    text = mail_text("ann@example.com")
    [code] = Regex.run(~r/^[A-Z2-7]{4}-[A-Z2-7]{4}$/m, text)
    [link] = Regex.run(~r/^http.*$/m, text)
    assert %URI{path: "/sign-in", query: nil, fragment: ^code} = URI.parse(link)
  end

  test "the sign-in page hands over to the app and runs no other script", %{conn: conn} do
    conn = get(conn, "/sign-in")
    page = html_response(conn, 200)
    assert page =~ "lunchquest://sign-in#"
    [_, script] = Regex.run(~r/<script>(.*)<\/script>/s, page)
    hash = Base.encode64(:crypto.hash(:sha256, script))
    [policy] = get_resp_header(conn, "content-security-policy")
    assert policy =~ "default-src 'none'"
    assert policy =~ "script-src 'sha256-#{hash}'"
    assert get_resp_header(conn, "referrer-policy") == ["no-referrer"]
  end

  test "neither tokens, codes nor phone secrets are stored readable" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")
    assert [%{code_hash: hash, challenge: challenge}] = Repo.all(LoginCode)
    refute challenge == phone

    # A plain hash of so short a code could be reversed by anyone reading the database.
    refute hash in [
             :crypto.hash(:sha256, code),
             :crypto.hash(:sha256, String.replace(code, "-", ""))
           ]

    token = json_response(sign_in(code, phone), 201)["data"]["token"]
    assert Repo.all(LoginCode) == []
    assert [%{token_hash: hash}] = Repo.all(UserToken)
    assert hash == :crypto.hash(:sha256, token)
    assert byte_size(Base.url_decode64!(token, padding: false)) == 32
  end

  test "a code dies after 5 wrong guesses" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")
    for _ <- 1..5, do: assert(sign_in("AAAA-AAAA", phone).status == 422)
    assert sign_in(code, phone).status == 422
  end

  test "four wrong guesses still leave one try" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")
    for _ <- 1..4, do: sign_in("AAAA-AAAA", phone)
    assert sign_in(code, phone).status == 201
  end

  test "codes expire, old ones are cleaned up, and none works as a login token" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")
    assert foods(code).status == 401

    old = NaiveDateTime.add(NaiveDateTime.utc_now(:second), -6, :minute)
    Repo.update_all(LoginCode, set: [inserted_at: old])
    assert sign_in(code, phone).status == 422
    request_code("bob@example.com", verifier())
    mailed_code("bob@example.com")
    assert [%{email: "bob@example.com"}] = Repo.all(LoginCode)
  end

  test "a code lives as long as its email says" do
    phone = verifier()
    request_code("ann@example.com", phone)
    text = mail_text("ann@example.com")
    [code] = Regex.run(~r/^[A-Z2-7]{4}-[A-Z2-7]{4}$/m, text)
    [_, minutes] = Regex.run(~r/for (\d+) minutes/, text)
    assert minutes == "5"

    age(LoginCode, String.to_integer(minutes) * 60 + 1)
    assert sign_in(code, phone).status == 422
    age(LoginCode, String.to_integer(minutes) * 60 - 30)
    assert sign_in(code, phone).status == 201
  end

  test "a session lasts 3 days, as the docs say, and signing in again clears out the expired ones" do
    assert File.read!("claude.md") =~ "tokens last 3 days"
    assert File.read!("mobile/lunchquest/README.md") =~ "signs you out after 3 days"
    user = user_fixture()
    {:ok, token} = Accounts.create_token(user)
    age(UserToken, 3 * 86_400 - 30)
    assert foods(token).status == 200
    age(UserToken, 3 * 86_400 + 1)
    assert foods(token).status == 401

    {:ok, _new} = Accounts.create_token(user)
    assert Repo.aggregate(UserToken, :count) == 1
  end

  test "of two requests with the same code, only the one that claims it signs in" do
    phone = verifier()
    request_code("ann@example.com", phone)
    code = mailed_code("ann@example.com")

    # The other request deletes the code right after this one has checked it.
    :telemetry.attach(
      "claim",
      [:lunchbox_api, :repo, :query],
      fn _, _, %{query: query}, _ ->
        if query =~ ~s(UPDATE "login_codes"), do: Repo.delete_all(LoginCode)
      end,
      nil
    )

    on_exit(fn -> :telemetry.detach("claim") end)
    assert sign_in(code, phone).status == 422
    assert Repo.all(User) == []
  end

  test "refuses bad emails, bad challenges and malformed sign-ins" do
    assert json_response(request_code("nope", verifier()), 422)["errors"]["email"]
    assert json_response(request_code(%{"a" => 1}, verifier()), 422)["errors"]["email"]
    too_long = String.duplicate("a", 160) <> "@example.com"

    assert json_response(request_code(too_long, verifier()), 422)["errors"]["email"] ==
             ["should be at most 160 byte(s)"]

    for bad <- ["short", nil, %{"a" => 1}] do
      login = %{email: "ann@example.com", challenge: bad}

      assert json_response(post(build_conn(), "/api/v1/login", login: login), 422)["errors"][
               "challenge"
             ]
    end

    assert sign_in(%{"a" => 1}, verifier()).status == 422
    assert sign_in("AAAA-AAAA", nil).status == 422
    refute_receive {:email, _}, 50
  end

  test "the password endpoints are gone" do
    for path <- ["/api/v1/users", "/api/v1/password/forgot", "/api/v1/password/reset"],
        do: assert(post(build_conn(), path, user: %{}).status == 404)
  end

  defmodule BrokenMailer do
    use Swoosh.Adapter
    def deliver(_email, _config), do: {:error, :auth_failed}
  end

  test "a mail that can't be sent is logged, without the code or the address" do
    mailer = Application.fetch_env!(:lunchbox_api, LunchboxApi.Mailer)
    on_exit(fn -> Application.put_env(:lunchbox_api, LunchboxApi.Mailer, mailer) end)
    Application.put_env(:lunchbox_api, LunchboxApi.Mailer, adapter: BrokenMailer)

    log =
      log_of_mails(fn -> assert request_code("ann@example.com", verifier()).status == 204 end)

    assert log =~ "Sending a login code failed: :auth_failed"
    refute log =~ "ann@example.com"
    refute log =~ ~r/[A-Z2-7]{4}-[A-Z2-7]{4}/
  end

  test "all mails together are capped, which is logged" do
    user_fixture("ann@example.com")
    for _ <- 1..100, do: LoginLimiter.allow?(:mails, 100)

    log =
      log_of_mails(fn -> assert request_code("ann@example.com", verifier()).status == 204 end)

    assert log =~ "Mail limit reached, login code not sent"
    refute_receive {:email, _}, 50
  end

  test "mails to strangers are capped per day, so they can't use up the mail users need" do
    user_fixture("ann@example.com")
    for _ <- 1..150, do: LoginLimiter.allow_daily?(:new_addresses, 150)
    send(LoginLimiter, :new_window)
    :sys.get_state(LoginLimiter)
    # Same answer as for a user: it doesn't tell who has an account.
    log = log_of_mails(fn -> assert request_code("new@example.com", verifier()).status == 204 end)
    assert log =~ "Mail limit reached"
    refute_receive {:email, _}, 50
    request_code("ann@example.com", verifier())
    assert mailed_code("ann@example.com")
  end

  test "one address gets at most 10 mails a day, so nobody can use up everyone's mail with it" do
    for name <- ["ann", "bob"], do: user_fixture("#{name}@example.com")

    for _ <- 1..10 do
      # Skips the 5-minute limit, but not the daily one.
      send(LoginLimiter, :new_window)
      :sys.get_state(LoginLimiter)
      request_code("ann@example.com", verifier())
      mailed_code("ann@example.com")
    end

    send(LoginLimiter, :new_window)
    :sys.get_state(LoginLimiter)
    log = log_of_mails(fn -> assert request_code("ANN@example.com", verifier()).status == 204 end)
    assert log =~ "Mail limit reached"
    refute_receive {:email, _}, 50
    request_code("bob@example.com", verifier())
    assert mailed_code("bob@example.com")
  end

  test "asking on and on for one new address leaves the other new addresses their mails" do
    log_of_mails(fn ->
      for _ <- 1..200 do
        :ets.delete(LoginLimiter, {:mail, "new@example.com"})
        request_code("new@example.com", verifier())
      end
    end)

    for _ <- 1..10, do: mailed_code("new@example.com")
    send(LoginLimiter, :new_window)
    :sys.get_state(LoginLimiter)
    request_code("other@example.com", verifier())
    assert mailed_code("other@example.com")
  end

  # The mail service only takes ASCII recipients, so domains are stored and mailed as such.
  test "Chinese domains work, in either spelling" do
    phone = verifier()
    assert response(request_code("\u3000Ann@例子。公司 \n", phone), 204)
    ascii = "ann@xn--fsqu00a.xn--55qx5d"
    assert json_response(sign_in(mailed_code(ascii), phone), 201)["data"]["email"] == ascii
    request_code(ascii, phone)
    assert sign_in(mailed_code(ascii), phone).status == 201
    assert [%User{email: ^ascii}] = Repo.all(User)
  end

  test "addresses the mail service can't send to are refused, not claimed as sent" do
    for {email, error} <- [
          {"小明@example.com",
           "can't have special characters before the @: our mail service can't send there"},
          {"ann@例..com", "must be an email address"},
          {"ann@例 子.com", "must be an email address"},
          {"ann@bob@example.com", "must be an email address"}
        ] do
      conn = request_code(email, verifier())
      assert {email, json_response(conn, 422)["errors"]["email"]} == {email, [error]}
    end
  end

  test "a second email doesn't break the first, and signing in ends both" do
    phone = verifier()
    request_code("ann@example.com", phone)
    first = mailed_code("ann@example.com")
    request_code("ann@example.com", phone)
    second = mailed_code("ann@example.com")
    assert sign_in(first, phone).status == 201
    assert sign_in(second, phone).status == 422
  end

  test "asking again gives fresh guesses for the new code only" do
    phone = verifier()
    request_code("ann@example.com", phone)
    first = mailed_code("ann@example.com")
    for _ <- 1..5, do: sign_in("AAAA-AAAA", phone)
    request_code("ann@example.com", phone)
    second = mailed_code("ann@example.com")
    assert sign_in(first, phone).status == 422
    assert sign_in(second, phone).status == 201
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

  test "nobody can flood an inbox, until the window ends" do
    for _ <- 1..3, do: assert(request_code("ann@example.com", verifier()).status == 204)
    assert request_code("ann@example.com", verifier()).status == 429
    for _ <- 1..3, do: mailed_code("ann@example.com")
    refute_receive {:email, _}, 50

    send(LoginLimiter, :new_window)
    :sys.get_state(LoginLimiter)
    assert request_code("ann@example.com", verifier()).status == 204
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

  test "signing out everywhere ends all of this user's sessions and nobody else's" do
    [user, other] = [user_fixture(), user_fixture()]
    [{:ok, here}, {:ok, stolen}] = for _ <- 1..2, do: Accounts.create_token(user)
    {:ok, others} = Accounts.create_token(other)
    conn = put_req_header(build_conn(), "authorization", "Bearer " <> here)
    assert response(delete(conn, "/api/v1/sessions"), 204)
    assert [foods(here).status, foods(stolen).status, foods(others).status] == [401, 401, 200]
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
