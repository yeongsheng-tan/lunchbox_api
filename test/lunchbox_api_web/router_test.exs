defmodule LunchboxApiWeb.RouterTest do
  use LunchboxApiWeb.ConnCase
  import Phoenix.LiveViewTest, only: [live: 2]

  defp basic_auth(conn, username, password) do
    header = Plug.BasicAuth.encode_basic_auth(username, password)
    put_req_header(conn, "authorization", header)
  end

  # Same defaults as the router
  defp log_in_to_dashboard(conn) do
    basic_auth(
      conn,
      System.get_env("BASIC_AUTH_USERNAME") || "specialUserName",
      System.get_env("BASIC_AUTH_PASSWORD") || "superSecretPassword"
    )
  end

  for path <- ["/dashboard/home", "/dev/mailbox", "/dev/mailbox/json"] do
    test "#{path} is only for the shared login", %{conn: conn} do
      assert conn |> get(unquote(path)) |> response(401)
      assert conn |> basic_auth("specialUserName", "wrong") |> get(unquote(path)) |> response(401)
      assert conn |> log_in(user_fixture()) |> get(unquote(path)) |> response(401)
      assert conn |> log_in_to_dashboard() |> get(unquote(path)) |> response(200)
    end
  end

  test "the dashboard shows the app's metrics", %{conn: conn} do
    {:ok, _view, html} = conn |> log_in_to_dashboard() |> live("/dashboard/metrics?nav=vm")
    assert html =~ "vm.memory.total"
  end

  test "browsers asking for a favicon get no error", %{conn: conn} do
    assert get(conn, "/favicon.ico").status in [200, 204]
  end

  test "unknown API paths answer with a JSON 404", %{conn: conn} do
    conn = conn |> put_req_header("accept", "application/json") |> get("/api/v1/nope")
    assert json_response(conn, 404) == %{"errors" => %{"detail" => "Not Found"}}
  end
end
