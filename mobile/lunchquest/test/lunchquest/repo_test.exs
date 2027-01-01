defmodule Lunchquest.RepoTest do
  @moduledoc "The app's own SQLite database. It holds nothing yet, so it must never be in the way."
  use ExUnit.Case, async: false

  import ExUnit.CaptureLog

  alias Lunchquest.Repo

  @migrations "priv/repo/migrations"
  @moduletag :tmp_dir
  @moduletag :capture_log

  setup %{tmp_dir: dir} do
    old = System.get_env("MOB_DATA_DIR")
    data = Path.join(dir, "not/there/yet")
    System.put_env("MOB_DATA_DIR", data)
    {:ok, _} = Application.ensure_all_started(:ecto_sqlite3)

    on_exit(fn ->
      # It ends with the test's process, but may need a moment.
      ref = Process.monitor(Repo)
      assert_receive {:DOWN, ^ref, _, _, _}, 1000
      System.put_env(%{"MOB_DATA_DIR" => old})
    end)

    %{db: Path.join(data, "app.db")}
  end

  test "it lives in the phone's data folder and takes the app's migrations", %{db: db} do
    assert start() == :ok
    assert File.exists?(db)
    versions = Ecto.Migrator.migrations(Repo, @migrations)
    assert versions != [] and Enum.all?(versions, &match?({:up, _, _}, &1))
  end

  test "its rows survive a restart, and migrations don't run twice" do
    assert start() == :ok
    Repo.query!("INSERT INTO mob_screen_states VALUES ('key', 1, x'00', 1)")
    Repo.stop()

    assert start() == :ok
    assert Repo.query!("SELECT key FROM mob_screen_states").rows == [["key"]]
  end

  test "a damaged file is reported and left alone, and the app goes on without it", %{db: db} do
    garbage = String.duplicate("not a database", 1000)
    File.mkdir_p!(Path.dirname(db))
    File.write!(db, garbage)

    assert capture_log(fn -> assert start() == :error end) =~ "Going on without the database"
    # Otherwise it would try to connect again and again.
    assert Process.whereis(Repo) == nil
    assert File.read!(db) == garbage
  end

  test "a failed migration doesn't stop the app either", %{db: db} do
    assert start() == :ok
    Repo.query!("DELETE FROM schema_migrations")
    Repo.stop()

    assert capture_log(fn -> assert start() == :error end) =~ ~s("rounds" already exists)
    assert Process.whereis(Repo) == nil
    assert File.exists?(db)
  end

  test "on a computer it stays in the project, out of the home folder" do
    System.delete_env("MOB_DATA_DIR")
    {:ok, config} = Repo.init(:runtime, [])
    assert config[:database] == Path.join(File.cwd!(), "priv/repo/app.db")
  end

  # With a repo, Mob runs a query at every sign-in and sign-out, and an error in it ends all
  # screens (mob 0.10.1, `Mob.ScreenState.delete_all/0`). Only screens with a `vsn:` need one.
  test "signing in and out doesn't depend on it" do
    assert Application.get_env(:mob, :repo) == nil

    for screen <- [Lunchquest.HomeScreen, Lunchquest.SignInScreen],
        do: refute(screen.__mob_persist__())
  end

  defp start, do: Repo.start(@migrations)
end
