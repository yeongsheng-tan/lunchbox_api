defmodule LunchboxApiWeb.TimeControllerTest do
  import Plug.Conn
  import Phoenix.ConnTest
  use LunchboxApiWeb.ConnCase

  # setup auth on conn
  setup %{conn: _conn} do
    conn =
      build_conn()
      |> log_in(user_fixture())
      |> put_req_header("accept", "application/json")

    {:ok, conn: conn}
  end

  describe "GET /api/v1/time_now" do
    test "returns a dummy datetime string", %{conn: conn} do
      conn = get(conn, "/api/v1/time_now")

      # Verify the endpoint is reachable
      assert %{"time" => _time_string} = json_response(conn, 200)
    end

    test "returns a real current datetime string", %{conn: conn} do
      conn = get(conn, "/api/v1/time_now")
      assert %{"time" => time_string} = json_response(conn, 200)

      # Verify the time string is in ISO 8601 format with timezone
      assert {:ok, _returned_datetime, _offset} = DateTime.from_iso8601(time_string)
    end

    test "returns a real current datetime string in Singapore timezone", %{conn: conn} do
      conn = get(conn, "/api/v1/time_now")
      assert %{"time" => time_string} = json_response(conn, 200)

      # Verify the timezone is Singapore (+08:00 or +0800)
      assert String.contains?(time_string, "+08:00") or String.contains?(time_string, "+0800")
    end
  end
end
