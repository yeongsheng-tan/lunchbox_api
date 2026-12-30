defmodule LunchboxApiWeb.PageLiveTest do
  use LunchboxApiWeb.ConnCase
  import Phoenix.LiveViewTest

  test "the home page renders", %{conn: conn} do
    {:ok, _view, html} = live(conn, "/")
    assert html =~ "Phoenix"
  end

  test "in development, the home page finds the docs of installed packages", %{conn: conn} do
    alias LunchboxApiWeb.Endpoint
    config = Application.fetch_env!(:lunchbox_api, Endpoint)

    development = fn on? ->
      changed = [{Endpoint, Keyword.put(config, :code_reloader, on?)}]
      LunchboxApi.Application.config_change(changed, [], [])
    end

    on_exit(fn -> development.(false) end)
    development.(true)
    version = to_string(Application.spec(:phoenix, :vsn))

    {:ok, view, _html} = live(conn, "/")
    assert render_change(view, "suggest", %{"q" => "phoen"}) =~ "phoenix_live_view"
    assert render_submit(view, "search", %{"q" => "nope"}) =~ "No dependencies found"
    render_submit(view, "search", %{"q" => "phoenix"})
    assert_redirect(view, "https://hexdocs.pm/phoenix/#{version}")
  end

  test "visitors can't list the server's packages outside development", %{conn: conn} do
    Process.flag(:trap_exit, true)

    for event <- ["suggest", "search"] do
      {:ok, view, _html} = live(conn, "/")

      ExUnit.CaptureLog.capture_log(fn ->
        assert {{%RuntimeError{message: "action disabled" <> _}, _}, _} =
                 catch_exit(render_change(view, event, %{"q" => "phoenix"}))
      end)
    end
  end
end
