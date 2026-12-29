defmodule LunchboxApi.ProdConfigTest do
  # async: false because it sets environment variables.
  use ExUnit.Case, async: false

  @env %{
    "DATABASE_URL" => "ecto://user:pw@db.example.com:5432/lunchbox",
    "DATABASE_SSL_HOST" => "db.gigalixir.example",
    "SMTP_HOST" => "smtp.example.com",
    "SMTP_USERNAME" => "mailer",
    "SMTP_PASSWORD" => "pw",
    "MAIL_FROM" => "lunchbox@example.com"
  }

  setup do
    old = Map.new(@env, fn {name, _} -> {name, System.get_env(name)} end)
    System.put_env(@env)
    on_exit(fn -> System.put_env(old) end)

    config =
      Config.Reader.merge(
        Config.Reader.read!("config/config.exs", env: :prod),
        Config.Reader.read!("config/runtime.exs", env: :prod)
      )

    {:ok, config: config[:lunchbox_api]}
  end

  test "the database certificate is checked against Gigalixir's CA", %{config: config} do
    repo = config[LunchboxApi.Repo]
    # Postgrex checks certificate and hostname by default, unless these turn it off.
    assert repo[:ssl_opts] == nil
    assert [cacertfile: file, server_name_indication: ~c"db.gigalixir.example"] = repo[:ssl]

    [{:Certificate, der, _}] = file |> File.read!() |> :public_key.pem_decode()
    # Fingerprint of "O=Gigalixir, CN=Gigalixir CA"
    assert Base.encode16(:crypto.hash(:sha256, der)) ==
             "F769FF917CBA80503420BE4949C42D85C58B7027BAF4D5AAB0D7C48B5CC3CE11"
  end

  test "mail is only sent over a verified, encrypted connection", %{config: config} do
    mailer = config[LunchboxApi.Mailer]
    assert mailer[:relay] == "smtp.example.com"
    assert mailer[:tls] == :always
    assert mailer[:tls_options][:verify] == :verify_peer
    assert mailer[:tls_options][:server_name_indication] == ~c"smtp.example.com"
  end
end
