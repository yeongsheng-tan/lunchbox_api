# This file is responsible for configuring your application
# and its dependencies with the aid of the Mix.Config module.
#
# This configuration file is loaded before any dependency and
# is restricted to this project.

# General application configuration
import Config

config :lunchbox_api,
  ecto_repos: [LunchboxApi.Repo]

# Configures the endpoint
config :lunchbox_api, LunchboxApiWeb.Endpoint,
  adapter: Bandit.PhoenixAdapter,
  url: [host: "localhost"],
  secret_key_base: "7R/dI10x1tt/FnDkKsdB3QTWRQkX9VVtVGOVFBAuobw/T2G23RJ9RM7nvMsj0+T3",
  render_errors: [view: LunchboxApiWeb.ErrorView, accepts: ~w(json), layout: false],
  pubsub_server: LunchboxApi.PubSub,
  live_view: [signing_salt: "7R/dI10x1tt/FnDkKsdB3QTWRQkX9VVtVGOVFBAuobw/T2G23RJ9RM7nvMsj0+T3"]

# Configures Elixir's Logger
config :logger, :console,
  format: "$time $metadata[$level] $message\n",
  metadata: [:request_id]

# Use Jason for JSON parsing in Phoenix
config :phoenix, :json_library, Jason

# Argon2id at 32 MiB per login: above OWASP's minimum, small enough for a 300 MB instance
config :argon2_elixir, t_cost: 3, m_cost: 15, parallelism: 1

# Mail goes to the dev mailbox (/dev/mailbox) unless another environment says otherwise
config :lunchbox_api, LunchboxApi.Mailer, adapter: Swoosh.Adapters.Local
config :lunchbox_api, :mail_from, "lunchbox@localhost"
config :swoosh, api_client: false

config :phoenix, :filter_parameters, ["password", "code", "token"]

# BasicAuth
config :lunchbox_api, :basic_auth,
  username: System.get_env("BASIC_AUTH_USERNAME"),
  password: System.get_env("BASIC_AUTH_PASSWORD")

# esbuild
config :esbuild,
  version: "0.19.5",
  default: [
    args:
      ~w(js/app.js --bundle --target=es2021 --outdir=../priv/static/assets --external:/fonts/* --external:/images/* --external:*.css --external:tailwindcss),
    cd: Path.expand("../assets", __DIR__),
    env: %{"NODE_PATH" => Path.expand("../deps", __DIR__)}
  ]

# tailwind
config :tailwind,
  version: "4.0.9",
  default: [
    args: ~w(
      --input=css/app.css
      --output=../priv/static/assets/app.css
    ),
    cd: Path.expand("../assets", __DIR__)
  ]

# Import environment specific config. This must remain at the bottom
# of this file so it overrides the configuration defined above.
import_config "#{config_env()}.exs"
