defmodule Lunchquest.SignInScreenTest do
  # async: false because the fake API and the secure store directory are app-wide.
  use Mob.ScreenCase, async: false

  alias Lunchquest.{HomeScreen, Session, SignInScreen}

  # Like the server, it only accepts a code together with the secret of the latest request.
  defmodule FakeApi do
    def request_code("busy@example.com", _verifier), do: {:error, "Too many attempts."}

    def request_code(_email, verifier) do
      if Application.get_env(:lunchquest, :refuse),
        do: {:error, "Too many attempts."},
        else: Application.put_env(:lunchquest, :verifier, verifier)
    end

    def sign_in("CRASH", _verifier), do: exit(:crash)

    def sign_in("ABCD-2345", verifier) do
      if verifier == Application.get_env(:lunchquest, :verifier),
        do: {:ok, %{"id" => 1, "email" => "a@example.com", "token" => "tok"}},
        else: {:error, "Code is wrong or has expired."}
    end

    def sign_in(_code, _verifier), do: {:error, "Code is wrong or has expired."}
  end

  @link {:link, %{url: "lunchquest://sign-in#ABCD-2345", source: :running}}

  setup do
    dir = Path.join(System.tmp_dir!(), "lunchquest_sign_in_#{System.unique_integer([:positive])}")
    Application.put_env(:mob_secure_store, :dir, dir)
    Application.put_env(:lunchquest, :api, FakeApi)

    on_exit(fn ->
      File.rm_rf!(dir)
      for key <- [:api, :verifier, :refuse], do: Application.delete_env(:lunchquest, key)
    end)
  end

  defp ask(view, email \\ "a@example.com") do
    view
    |> render_info({:change, :email, email})
    |> render_info({:tap, :go})
    |> render_async()
  end

  defp enter_code(view, code),
    do:
      view |> render_info({:change, :code, code}) |> render_info({:submit, :go}) |> render_async()

  test "the emailed link signs in" do
    view = mount_screen(SignInScreen)
    assert_renderable(view)
    assert view |> render_info({:tap, :go}) |> text() =~ "Enter your email"

    view = ask(view)
    assert_renderable(view)
    assert text(view) =~ "emailed a@example.com"
    assert Session.get() == nil

    view = view |> render_info(@link) |> render_async()
    assert navigated_to(view) == HomeScreen
    assert Session.get() == %{"id" => 1, "email" => "a@example.com", "token" => "tok"}
    assert Session.pending() == nil
  end

  test "the code can be typed instead, and a wrong one says so" do
    view = SignInScreen |> mount_screen() |> ask()
    assert view |> enter_code(" ") |> text() =~ "Enter the code"
    view = enter_code(view, "WRONG")
    assert text(view) =~ "Code is wrong"
    assert view |> enter_code("ABCD-2345") |> navigated_to() == HomeScreen
  end

  test "the link still works when the phone closed the app meanwhile" do
    SignInScreen |> mount_screen() |> ask()
    view = mount_screen(SignInScreen)
    assert text(view) =~ "emailed a@example.com"
    assert view |> render_info(@link) |> render_async() |> navigated_to() == HomeScreen
  end

  test "a link this phone didn't ask for is explained, and other links are ignored" do
    view = mount_screen(SignInScreen)
    assert view |> render_info(@link) |> text() =~ "only works on the phone"

    view = ask(view)

    for url <- [
          "lunchquest://other#ABCD-2345",
          "lunchquest://sign-in",
          "https://sign-in#ABCD-2345",
          "%"
        ] do
      view = render_info(view, {:link, %{url: url, source: :running}})
      refute assigns(view).busy
    end
  end

  test "another email keeps the phone's secret, so the first one still works" do
    view = SignInScreen |> mount_screen() |> ask()
    pending = Session.pending()
    view = view |> render_info({:tap, :resend}) |> render_async()
    assert Session.pending() == pending
    assert view |> render_info(@link) |> render_async() |> navigated_to() == HomeScreen
  end

  test "the keyboard doesn't start emails and codes with a capital" do
    view = mount_screen(SignInScreen)
    # Mob turns capitals off for this keyboard.
    assert find(view, :text_field, id: "email").props.keyboard == :email

    assert view |> ask() |> find(:text_field, id: "code") |> then(& &1.props.autocapitalize) ==
             :none
  end

  test "a different email gets a secret of its own" do
    view = SignInScreen |> mount_screen() |> ask() |> render_info({:tap, :start_over})
    assert find(view, :text_field, id: "email")
    %{"verifier" => first} = Session.pending()
    view = ask(view, "b@example.com")
    assert text(view) =~ "emailed b@example.com"
    assert Session.pending()["verifier"] != first
  end

  test "the link works even when the answer to the request got lost" do
    view = SignInScreen |> mount_screen() |> ask("busy@example.com")
    assert text(view) =~ "Too many attempts."
    Application.put_env(:lunchquest, :verifier, Session.pending()["verifier"])
    assert view |> render_info(@link) |> render_async() |> navigated_to() == HomeScreen
  end

  test "a reopened app doesn't claim an email that was refused, but its link would still work" do
    SignInScreen |> mount_screen() |> ask("busy@example.com")
    view = mount_screen(SignInScreen)
    refute text(view) =~ "emailed"
    assert find(view, :text_field, id: "email")

    Application.put_env(:lunchquest, :verifier, Session.pending()["verifier"])
    assert view |> render_info(@link) |> render_async() |> navigated_to() == HomeScreen
  end

  test "a useless link doesn't claim an email that was refused either" do
    SignInScreen |> mount_screen() |> ask("busy@example.com")
    view = SignInScreen |> mount_screen() |> render_info(@link) |> render_async()
    assert text(view) =~ "Code is wrong"
    refute text(view) =~ "emailed"
    assert find(view, :text_field, id: "email")
  end

  test "a refused second email doesn't hide the first one from a reopened app" do
    view = SignInScreen |> mount_screen() |> ask()
    Application.put_env(:lunchquest, :refuse, true)
    view = view |> render_info({:tap, :resend}) |> render_async()
    assert text(view) =~ "Too many attempts."
    assert SignInScreen |> mount_screen() |> text() =~ "emailed a@example.com"
  end

  test "a phone that can't store secrets says so instead of continuing" do
    view = SignInScreen |> mount_screen() |> ask()
    Application.put_env(:mob_secure_store, :dir, "/dev/null/nope")
    assert SignInScreen |> mount_screen() |> ask() |> text() =~ "couldn't store"

    view = enter_code(view, "ABCD-2345")
    assert text(view) =~ "couldn't store"
    assert navigated_to(view) == nil
  end

  @tag :capture_log
  test "taps and links during a request are ignored, a crashed one is reported" do
    view = SignInScreen |> mount_screen() |> render_info({:change, :email, "a@example.com"})
    view = render_info(view, {:tap, :go})
    waiting = assigns(view)
    assert waiting.busy

    for message <- [{:tap, :go}, {:tap, :start_over}, @link, :unknown],
        do: assert(view |> render_info(message) |> assigns() == waiting)

    view = view |> render_async() |> enter_code("CRASH")
    assert text(view) =~ "Something went wrong"
    refute assigns(view).busy
  end
end
