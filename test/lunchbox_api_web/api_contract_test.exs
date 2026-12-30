defmodule LunchboxApiWeb.ApiContractTest do
  @moduledoc """
  What the API offers and to whom. This is the reference: the docs are checked against it below.
  """
  use LunchboxApiWeb.ConnCase

  alias LunchboxApiWeb.Router

  @without_token ["POST /api/v1/login", "POST /api/v1/session"]
  @with_token [
    "DELETE /api/v1/session",
    "DELETE /api/v1/sessions",
    "DELETE /api/v1/users/me",
    "GET /api/v1/foods",
    "POST /api/v1/foods",
    "GET /api/v1/foods/:id",
    "PUT /api/v1/foods/:id",
    "PATCH /api/v1/foods/:id",
    "DELETE /api/v1/foods/:id",
    "GET /api/v1/time_now"
  ]
  @docs ["README.md", "claude.md", "arc42-architecture.md", "mobile/lunchquest/README.md"] ++
          Path.wildcard("docs/**/*.md")

  defp api_routes do
    for %{verb: verb, path: "/api/" <> _ = path} <- Router.__routes__(),
        do: "#{verb |> to_string() |> String.upcase()} #{path}"
  end

  defp call(route) do
    [verb, path] = String.split(route)
    verb = verb |> String.downcase() |> String.to_existing_atom()
    dispatch(build_conn(), @endpoint, verb, String.replace(path, ":id", "1"), %{"login" => %{}})
  end

  test "these are all the endpoints" do
    assert Enum.sort(api_routes()) == Enum.sort(@without_token ++ @with_token)
  end

  test "every endpoint but the two that sign in needs a token" do
    for route <- api_routes() -- @without_token do
      conn = call(route)
      assert {route, json_response(conn, 401)["errors"]["detail"]} == {route, "Unauthorized"}
      assert get_resp_header(conn, "www-authenticate") == ["Bearer"]
    end

    for route <- @without_token, do: assert({route, call(route).status} == {route, 422})
  end

  test "the docs only name endpoints that exist" do
    named =
      for file <- ["test_server.sh" | @docs],
          [_, verb, path] <-
            Regex.scan(
              ~r{\b(GET|POST|PUT|PATCH|DELETE) [^\s`]*?(/api/v1/[\w/:]+)},
              File.read!(file)
            ),
          do: {file, verb, String.replace(path, ":id", "1")}

    assert length(named) > 10

    for {file, verb, path} <- named do
      assert {file, verb, path, Phoenix.Router.route_info(Router, verb, path, "") != :error} ==
               {file, verb, path, true}
    end
  end

  test "the docs' HTTPie examples without a verb name existing endpoints too" do
    for file <- @docs,
        [_, path] <- Regex.scan(~r{https? .*?(/api/v1/[\w/]+)}, File.read!(file)) do
      found =
        for verb <- ~w(GET POST DELETE), do: Phoenix.Router.route_info(Router, verb, path, "")

      assert {file, path, Enum.any?(found, &(&1 != :error))} == {file, path, true}
    end
  end

  test "the docs only link to files that exist" do
    for file <- @docs,
        [_, target] <- Regex.scan(~r/\]\(([^)\s#]+)/, File.read!(file)),
        not String.contains?(target, "://") do
      path = Path.join(Path.dirname(file), target)
      assert {file, target, File.exists?(path)} == {file, target, true}
    end
  end

  test "the production runbook lists every setting the server reads" do
    runbook = File.read!("docs/production.md")

    for [_, name] <- Regex.scan(~r/env!?\("(\w+)"/, File.read!("config/runtime.exs")),
        do: assert({name, runbook =~ "| `#{name}` |"} == {name, true})
  end

  test "the socket offers nothing to join" do
    require Phoenix.ChannelTest
    assert {:ok, socket} = Phoenix.ChannelTest.connect(LunchboxApiWeb.UserSocket, %{})
    assert LunchboxApiWeb.UserSocket.id(socket) == nil
    assert LunchboxApiWeb.UserSocket.__channel__("room:lobby") == nil
  end
end
