defmodule Lunchquest.ApiTest do
  # async: false because it points the app-wide API URL at a local socket.
  use ExUnit.Case, async: false

  alias Lunchquest.{Api, Session}

  setup do
    dir = Path.join(System.tmp_dir!(), "lunchquest_api_#{System.unique_integer([:positive])}")
    Application.put_env(:mob_secure_store, :dir, dir)
    on_exit(fn -> File.rm_rf!(dir) end)
    :ok = Session.put(%{"id" => 1, "email" => "a@example.com", "token" => "tok"})
  end

  # Answers one HTTP request and sends the raw request to the test.
  defp serve(response) do
    {:ok, listener} = :gen_tcp.listen(0, [:binary, active: false, ip: {127, 0, 0, 1}])
    {:ok, port} = :inet.port(listener)
    previous = Application.get_env(:lunchquest, :api_url)
    Application.put_env(:lunchquest, :api_url, "http://127.0.0.1:#{port}")
    on_exit(fn -> Application.put_env(:lunchquest, :api_url, previous) end)
    test = self()

    spawn_link(fn ->
      {:ok, socket} = :gen_tcp.accept(listener)
      send(test, {:request, read(socket, "")})
      :gen_tcp.send(socket, response)
      :gen_tcp.close(socket)
    end)

    listener
  end

  defp read(socket, acc) do
    case :gen_tcp.recv(socket, 0, 200) do
      {:ok, data} -> read(socket, acc <> data)
      {:error, _} -> acc
    end
  end

  defp json(status, body),
    do:
      "HTTP/1.1 #{status} X\r\ncontent-type: application/json\r\ncontent-length: #{byte_size(body)}\r\nconnection: close\r\n\r\n#{body}"

  test "creates a packed food with the user's token" do
    serve(json(201, ~s({"data":{"id":1,"name":"Apple","status":"packed"}})))
    assert {:ok, %{"id" => 1}} = Api.create_food("Apple")
    assert_receive {:request, "POST /api/v1/foods HTTP/1.1" <> rest}
    assert rest =~ "authorization: Bearer tok\r\n"
    assert rest =~ ~s("status":"packed")
  end

  test "delete returns :ok on 204" do
    serve("HTTP/1.1 204 No Content\r\nconnection: close\r\n\r\n")
    assert Api.delete_food(3) == :ok
  end

  test "server errors and unreachable servers become messages" do
    serve(json(401, "{}"))
    assert {:error, :unauthorized} = Api.list_foods()
    # Port 1 on loopback: nothing listens there. serve/1 restores the URL.
    Application.put_env(:lunchquest, :api_url, "http://127.0.0.1:1")
    assert {:error, "Can't reach" <> _} = Api.list_foods()
  end

  test "asking for a code sends a hash of the phone's secret, signing in the secret itself" do
    serve("HTTP/1.1 204 No Content\r\nconnection: close\r\n\r\n")
    assert Api.request_code("a@example.com", "the-secret") == :ok
    assert_receive {:request, "POST /api/v1/login " <> rest}
    refute rest =~ "the-secret"
    challenge = Base.url_encode64(:crypto.hash(:sha256, "the-secret"), padding: false)
    assert rest =~ ~s("challenge":"#{challenge}") and rest =~ ~s("email":"a@example.com")

    serve(json(201, ~s({"data":{"id":1,"email":"a@example.com","token":"t"}})))
    assert {:ok, %{"token" => "t"}} = Api.sign_in("ABCD-2345", "the-secret")
    assert_receive {:request, "POST /api/v1/session " <> rest}
    assert rest =~ ~s("code":"ABCD-2345") and rest =~ ~s("verifier":"the-secret")
  end

  test "sign-in errors are readable" do
    serve(json(422, ~s|{"errors":{"code":["is wrong or has expired"]}}|))
    assert {:error, "Code is wrong or has expired."} = Api.sign_in("x", "y")
    serve(json(422, ~s|{"errors":{"email":["must be an email address"]}}|))
    assert {:error, "Email must be an email address."} = Api.request_code("x", "y")
  end

  test "signs out everywhere" do
    serve("HTTP/1.1 204 No Content\r\nconnection: close\r\n\r\n")
    assert Api.sign_out_everywhere() == :ok
    assert_receive {:request, "DELETE /api/v1/sessions " <> _}
  end

  test "secrets never go over plain http, except to a local dev server" do
    for url <- ["http://example.com", "http://8.8.8.8", "http://10.evil.com", "ftp://127.0.0.1"] do
      Application.put_env(:lunchquest, :api_url, url)
      assert {:error, "This app is set up with an unencrypted" <> _} = Api.list_foods()
    end

    Application.delete_env(:lunchquest, :api_url)
  end

  test "https without post-quantum key exchange is refused, with it accepted" do
    {:ok, _} = Application.ensure_all_started(:ssl)
    %{server_config: server} = certs = :public_key.pkix_test_data(cert_chains())
    :ok = :public_key.cacerts_load(cacert_file(certs.client_config[:cacerts]))
    on_exit(fn -> :public_key.cacerts_clear() end)

    assert {:error, "Can't reach" <> _} = tls_call(server, [:x25519])
    assert {:ok, []} = tls_call(server, [:x25519mlkem768])
  end

  defp cert_chains do
    key = [digest: :sha256, key: {:namedCurve, :secp256r1}]
    san = {:Extension, {2, 5, 29, 17}, false, [dNSName: ~c"localhost"]}
    chain = %{root: key, intermediates: [], peer: key}
    %{server_chain: %{chain | peer: [extensions: [san]] ++ key}, client_chain: chain}
  end

  defp cacert_file(ders) do
    path = Path.join(Application.get_env(:mob_secure_store, :dir), "ca.pem")

    File.write!(
      path,
      :public_key.pem_encode(for der <- ders, do: {:Certificate, der, :not_encrypted})
    )

    path
  end

  defp tls_call(server_config, groups) do
    options = [versions: [:"tlsv1.3"], supported_groups: groups, active: false, mode: :binary]
    {:ok, listener} = :ssl.listen(0, options ++ server_config)
    {:ok, {_, port}} = :ssl.sockname(listener)
    Application.put_env(:lunchquest, :api_url, "https://localhost:#{port}")

    server =
      Task.async(fn ->
        {:ok, socket} = :ssl.transport_accept(listener)

        with {:ok, socket} <- :ssl.handshake(socket, 5_000) do
          {:ok, _} = :ssl.recv(socket, 0, 5_000)
          :ssl.send(socket, json(200, ~s({"data":[]})))
          :ssl.close(socket)
        end
      end)

    result = Api.list_foods()
    Task.await(server)
    Application.delete_env(:lunchquest, :api_url)
    result
  end
end
