defmodule Lunchquest.SignInScreenTest do
  # async: false because the fake API and the secure store directory are app-wide.
  use Mob.ScreenCase, async: false

  alias Lunchquest.{HomeScreen, Session, SignInScreen}

  defmodule FakeApi do
    def sign_in("a@example.com", "right"), do: {:ok, session()}
    def sign_in("a@example.com", "unverified"), do: {:error, :unverified}
    def sign_in(_, _), do: {:error, "Wrong email or password."}
    def register(_, _), do: {:ok, %{"id" => 1, "email" => "a@example.com"}}
    def verify_email("a@example.com", "ABCD-2345", _password), do: {:ok, session()}
    def verify_email(_, _, _), do: {:error, "Code is wrong or has expired."}
    def forgot_password("a@example.com"), do: :ok
    def forgot_password("busy@example.com"), do: {:error, "Too many attempts."}
    def reset_password("a@example.com", "ABCD-2345", "a new password"), do: {:ok, session()}
    defp session, do: %{"id" => 1, "email" => "a@example.com", "token" => "tok"}
  end

  setup do
    dir = Path.join(System.tmp_dir!(), "lunchquest_sign_in_#{System.unique_integer([:positive])}")
    Application.put_env(:mob_secure_store, :dir, dir)
    Application.put_env(:lunchquest, :api, FakeApi)

    on_exit(fn ->
      File.rm_rf!(dir)
      Application.delete_env(:lunchquest, :api)
    end)
  end

  defp fill(view, password) do
    view
    |> render_info({:change, :email, "a@example.com"})
    |> render_info({:change, :password, password})
  end

  test "a wrong password shows why, the right one opens the lunchbox and is not stored" do
    view = mount_screen(SignInScreen)
    assert_renderable(view)
    view = view |> fill("wrong") |> render_info({:tap, :go}) |> render_async()
    assert text(view) =~ "Wrong email or password."
    assert Session.get() == nil

    view = view |> fill("right") |> render_info({:submit, :go}) |> render_async()
    assert navigated_to(view) == HomeScreen
    assert Session.get() == %{"id" => 1, "email" => "a@example.com", "token" => "tok"}
  end

  defp enter_code(view, code),
    do: view |> render_info({:change, :code, code}) |> render_info({:tap, :go}) |> render_async()

  test "new users create an account and prove their address with the emailed code" do
    view = SignInScreen |> mount_screen() |> render_info({:tap, {:step, :sign_up}})
    assert find(view, :button, text: "Create account")
    assert view |> render_info({:tap, :go}) |> text() =~ "Enter your email"

    view = view |> fill("a long new password") |> render_info({:tap, :go}) |> render_async()
    assert navigated_to(view) == nil
    assert Session.get() == nil
    assert_renderable(view)
    assert text(view) =~ "code we emailed to a@example.com"

    view = enter_code(view, "WRONG")
    assert text(view) =~ "Code is wrong"
    assert view |> enter_code("ABCD-2345") |> navigated_to() == HomeScreen
    assert Session.get()["token"] == "tok"
  end

  test "signing in with an unverified address asks for the code and can send another" do
    view = SignInScreen |> mount_screen() |> fill("unverified")
    view = view |> render_info({:tap, :go}) |> render_async()
    assert text(view) =~ "code we emailed"
    view = view |> render_info({:tap, :resend}) |> render_async()
    assert text(view) =~ "code we emailed"
    assert view |> enter_code("ABCD-2345") |> navigated_to() == HomeScreen
  end

  test "a forgotten password is replaced with an emailed code" do
    view = SignInScreen |> mount_screen() |> render_info({:tap, :forgot})
    assert text(view) =~ "Enter your email"

    view = view |> fill("old guess") |> render_info({:tap, :forgot}) |> render_async()
    assert_renderable(view)
    # Not a promise: the server doesn't tell whether the address has an account.
    assert text(view) =~ "If a@example.com has an account"
    assert find(view, :text_field, id: "password").props[:value] in [nil, ""]

    view = render_info(view, {:change, :password, "a new password"})
    assert view |> enter_code("ABCD-2345") |> navigated_to() == HomeScreen
  end

  test "a code already received can still be used after a restart or when no more are sent" do
    view = SignInScreen |> mount_screen() |> render_info({:tap, {:step, :reset}})
    view = render_info(view, {:change, :email, "busy@example.com"})
    view = view |> render_info({:tap, :forgot}) |> render_async()
    assert text(view) =~ "Too many attempts."

    view = fill(view, "a new password")
    assert view |> enter_code("ABCD-2345") |> navigated_to() == HomeScreen
  end

  test "a phone that can't store the token says so instead of continuing" do
    Application.put_env(:mob_secure_store, :dir, "/dev/null/nope")
    view = SignInScreen |> mount_screen() |> fill("right") |> render_info({:tap, :go})
    view = render_async(view)
    assert navigated_to(view) == nil
    assert text(view) =~ "couldn't store"
  end
end
