defmodule LunchboxApiWeb.ConnCase do
  @moduledoc """
  This module defines the test case to be used by
  tests that require setting up a connection.

  Such tests rely on `Phoenix.ConnTest` and also
  import other functionality to make it easier
  to build common data structures and query the data layer.

  Finally, if the test case interacts with the database,
  it cannot be async. For this reason, every test runs
  inside a transaction which is reset at the beginning
  of the test unless the test case is marked as async.
  """

  use ExUnit.CaseTemplate
  import ExUnit.Assertions, only: [assert_receive: 2]

  using do
    quote do
      use LunchboxApiWeb, :verified_routes
      # Import conveniences for testing with connections
      import Plug.Conn
      import Phoenix.ConnTest
      # alias LunchboxApiWeb.Router.Helpers, as: Routes
      import LunchboxApiWeb.ConnCase

      alias LunchboxApiWeb.Router.Helpers, as: Routes
      # The default endpoint for testing
      @endpoint LunchboxApiWeb.Endpoint
    end
  end

  @doc "Creates a user with a verified email address."
  def user_fixture(email \\ "user#{System.unique_integer([:positive])}@example.com") do
    %LunchboxApi.Accounts.User{verified_at: NaiveDateTime.utc_now(:second)}
    |> LunchboxApi.Accounts.User.registration_changeset(%{
      email: email,
      password: "correct horse battery"
    })
    |> LunchboxApi.Repo.insert!()
  end

  @doc "Sends `user`'s bearer token with every request on `conn`."
  def log_in(conn, user) do
    {:ok, token} = LunchboxApi.Accounts.create_token(user)
    Plug.Conn.put_req_header(conn, "authorization", "Bearer " <> token)
  end

  setup tags do
    owner = Ecto.Adapters.SQL.Sandbox.start_owner!(LunchboxApi.Repo, shared: !tags[:async])

    on_exit(fn ->
      # Mail goes out in background tasks that still need the database.
      for pid <- Task.Supervisor.children(LunchboxApi.TaskSupervisor) do
        ref = Process.monitor(pid)
        assert_receive {:DOWN, ^ref, _, _, _}, 1000
      end

      Ecto.Adapters.SQL.Sandbox.stop_owner(owner)
    end)

    {:ok, conn: Phoenix.ConnTest.build_conn()}
  end
end
