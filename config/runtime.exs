import Config

if config_env() == :prod do
  config :lunchbox_api, LunchboxApiWeb.Endpoint,
    http: [ip: {0, 0, 0, 0, 0, 0, 0, 0}, port: System.get_env("PORT") || 4000],
    server: true,
    check_origin: ["//*.gigalixirapp.com"],
    secret_key_base: System.get_env("SECRET_KEY_BASE"),
    # Where emailed sign-in links point. Not taken from requests: their Host header can be forged.
    url: [
      scheme: "https",
      host: System.get_env("PUBLIC_HOST", "yellow-grubby-xenopus.gigalixirapp.com"),
      port: 443
    ],
    cache_static_manifest: "priv/static/cache_manifest.json"

  config :lunchbox_api, LunchboxApi.Repo,
    adapter: Ecto.Adapters.Postgres,
    url: System.get_env("DATABASE_URL"),
    database: "",
    # Gigalixir signs its database certificates with its own CA, so trust that one and no other.
    # DATABASE_SSL_HOST is the name its certificate must carry (`gigalixir pg` shows it);
    # DATABASE_URL may still use an older name for the same server.
    ssl: [
      cacertfile: Application.app_dir(:lunchbox_api, "priv/cert/gigalixir_ca.pem"),
      server_name_indication: String.to_charlist(System.fetch_env!("DATABASE_SSL_HOST"))
    ],
    # The free tier allows very few connections
    pool_size: 2

  # Without mail nobody can sign in, so refuse to start without it.
  smtp_host = System.fetch_env!("SMTP_HOST")

  config :lunchbox_api, LunchboxApi.Mailer,
    adapter: Swoosh.Adapters.SMTP,
    relay: smtp_host,
    port: 587,
    username: System.fetch_env!("SMTP_USERNAME"),
    password: System.fetch_env!("SMTP_PASSWORD"),
    auth: :always,
    tls: :always,
    tls_options: [
      verify: :verify_peer,
      cacerts: :public_key.cacerts_get(),
      server_name_indication: String.to_charlist(smtp_host),
      customize_hostname_check: [match_fun: :public_key.pkix_verify_hostname_match_fun(:https)],
      versions: [:"tlsv1.3", :"tlsv1.2"],
      depth: 3
    ],
    retries: 1,
    no_mx_lookups: true

  config :lunchbox_api, :mail_from, System.fetch_env!("MAIL_FROM")
end
