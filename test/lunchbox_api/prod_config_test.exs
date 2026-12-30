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
    old = Map.new(["PUBLIC_HOST" | Map.keys(@env)], &{&1, System.get_env(&1)})
    System.put_env(@env)
    System.delete_env("PUBLIC_HOST")
    on_exit(fn -> System.put_env(old) end)

    {:ok, config: read_config()}
  end

  defp read_config do
    Config.Reader.merge(
      Config.Reader.read!("config/config.exs", env: :prod),
      Config.Reader.read!("config/runtime.exs", env: :prod)
    )[:lunchbox_api]
  end

  test "the server refuses to start without its database name and mail settings" do
    for name <- Map.keys(@env) -- ["DATABASE_URL"] do
      System.delete_env(name)
      assert_raise System.EnvError, ~r/#{name}/, &read_config/0
      System.put_env(name, @env[name])
    end
  end

  test "HTTP/2 is on, with a Bandit that has its known HTTP/2 flaws fixed", %{config: config} do
    refute config[LunchboxApiWeb.Endpoint][:http][:http_2_options][:enabled] == false
    # CVE-2026-105659 was fixed in 1.13.0, others up to 1.15.0.
    assert Version.match?(to_string(Application.spec(:bandit, :vsn)), ">= 1.15.0")
  end

  test "plain http is redirected, and emailed links are https", %{config: config} do
    endpoint = config[LunchboxApiWeb.Endpoint]
    # Gigalixir ends TLS in front of the app and says so in this header.
    assert endpoint[:force_ssl] == [host: nil, hsts: true, rewrite_on: [:x_forwarded_proto]]

    assert [host: "yellow-grubby-xenopus.gigalixirapp.com"] =
             Keyword.take(endpoint[:url], [:host])

    assert endpoint[:url][:scheme] == "https" and endpoint[:url][:port] == 443

    System.put_env("PUBLIC_HOST", "lunch.example.com")
    assert read_config()[LunchboxApiWeb.Endpoint][:url][:host] == "lunch.example.com"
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
