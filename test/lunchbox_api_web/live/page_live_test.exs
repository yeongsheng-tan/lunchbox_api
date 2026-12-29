defmodule LunchboxApiWeb.PageLiveTest do
  use LunchboxApiWeb.ConnCase
  import Phoenix.LiveViewTest

  test "the home page renders", %{conn: conn} do
    {:ok, _view, html} = live(conn, "/")
    assert html =~ "Phoenix"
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
