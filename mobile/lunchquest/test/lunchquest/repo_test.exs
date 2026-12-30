defmodule Lunchquest.RepoTest do
  use ExUnit.Case, async: false

  @tag :tmp_dir
  test "the database lives in the phone's data folder and takes the app's migrations", %{
    tmp_dir: dir
  } do
    old = System.get_env("MOB_DATA_DIR")
    on_exit(fn -> System.put_env(%{"MOB_DATA_DIR" => old}) end)
    data = Path.join(dir, "not/there/yet")
    System.put_env("MOB_DATA_DIR", data)

    {:ok, _} = Application.ensure_all_started(:ecto_sqlite3)
    start_supervised!(Lunchquest.Repo)
    Ecto.Migrator.run(Lunchquest.Repo, "priv/repo/migrations", :up, all: true, log: false)

    assert File.exists?(Path.join(data, "app.db"))
    versions = Ecto.Migrator.migrations(Lunchquest.Repo, "priv/repo/migrations")
    assert versions != [] and Enum.all?(versions, &match?({:up, _, _}, &1))
  end
end
