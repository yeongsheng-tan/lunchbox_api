import Config

# Register the Repo so Mix tasks (mix ecto.create, mix ecto.migrate) can
# discover it. The actual database path is configured at runtime in
# Lunchquest.Repo.init/2 via the MOB_DATA_DIR environment variable.
config :lunchquest, ecto_repos: [Lunchquest.Repo]

# No `config :mob, :repo`: no screen uses `vsn:` to keep its state, and with a repo a database
# error would end all screens when signing in or out. See test/lunchquest/repo_test.exs.
