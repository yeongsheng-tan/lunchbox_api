defmodule Lunchquest.Repo do
  use Ecto.Repo,
    otp_app: :lunchquest,
    adapter: Ecto.Adapters.SQLite3

  require Logger

  @doc """
  Opens the database and runs the `migrations` in that folder.

  Nothing is stored in it yet, so the app goes on without it when that fails: `:error`, with the
  reason in the log. The file is left as it is.
  """
  # shortcut: no repair, a damaged file stays unused; decide what to do once it holds data
  def start(migrations) do
    {:ok, _} = start_link()
    Ecto.Migrator.run(__MODULE__, migrations, :up, all: true)
    :ok
  rescue
    error in [DBConnection.ConnectionError, Exqlite.Error] ->
      Logger.error("Going on without the database: " <> Exception.message(error))
      # Or it would try to connect again and again.
      stop()
      :error
  end

  @impl true
  def init(_type, config) do
    # MOB_DATA_DIR is set by mob_beam.c (Android) and mob_beam.m (iOS) to the
    # platform's appropriate persistent storage directory:
    #   Android — context.getFilesDir()  (app-private, survives updates)
    #   iOS     — NSDocumentDirectory    (app-private, iCloud-backed)
    #
    # When not running on device (e.g. mix ecto.migrate in dev), falls back to
    # priv/repo/ in the project root so local development works without any setup.
    data_dir = System.get_env("MOB_DATA_DIR") || Path.join(File.cwd!(), "priv/repo")

    File.mkdir_p!(data_dir)
    {:ok, Keyword.merge(config, database: Path.join(data_dir, "app.db"), pool_size: 1)}
  end
end
