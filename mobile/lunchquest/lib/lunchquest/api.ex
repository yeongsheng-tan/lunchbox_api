defmodule Lunchquest.Api do
  @moduledoc """
  Client for the Lunchbox REST API (`/api/v1`).

  Every call returns `{:ok, data}`, `:ok` or `{:error, message}`; calls that need a
  signed-in user return `{:error, :unauthorized}` once their token stops working.
  """

  @timeout 10_000

  @doc "Creates an account. The server emails a code for `verify_email/3`."
  def register(email, password), do: request(:post, "/users", user(email, password))

  def verify_email(email, code, password) do
    body = %{user: %{email: email, code: code, password: password}}

    with {:error, :unauthorized} <- request(:post, "/users/verify", body),
         do: {:error, "Wrong email or password."}
  end

  @doc "Asks for an emailed code for `reset_password/3`."
  def forgot_password(email), do: request(:post, "/password/forgot", %{user: %{email: email}})

  def reset_password(email, code, password),
    do:
      request(:post, "/password/reset", %{user: %{email: email, code: code, password: password}})

  @doc "Returns `{:error, :unverified}`, and a new code is emailed, until the address is verified."
  def sign_in(email, password) do
    with {:error, :unauthorized} <- request(:post, "/session", user(email, password)),
         do: {:error, "Wrong email or password."}
  end

  def sign_out, do: request(:delete, "/session")
  def delete_account, do: request(:delete, "/users/me")

  def list_foods, do: request(:get, "/foods")
  def create_food(name), do: request(:post, "/foods", %{food: %{name: name, status: "packed"}})
  def set_status(id, status), do: request(:put, "/foods/#{id}", %{food: %{status: status}})
  def delete_food(id), do: request(:delete, "/foods/#{id}")

  defp user(email, password), do: %{user: %{email: email, password: password}}

  defp request(method, path, body \\ nil) do
    url = base_url()

    if safe?(URI.parse(url)),
      do: send_request(method, url <> "/api/v1" <> path, body),
      else: {:error, "This app is set up with an unencrypted server, so it won't connect."}
  end

  defp send_request(method, url, body) do
    {:ok, _} = Application.ensure_all_started([:inets, :ssl])
    url = String.to_charlist(url)
    headers = [{~c"accept", ~c"application/json"} | authorization()]

    request =
      if body, do: {url, headers, ~c"application/json", JSON.encode!(body)}, else: {url, headers}

    # No redirects: they could carry the token to another server.
    options = [timeout: @timeout, connect_timeout: @timeout, autoredirect: false, ssl: tls()]

    case :httpc.request(method, request, options, body_format: :binary) do
      {:ok, {{_, status, _}, _, body}} -> response(status, body)
      {:error, _reason} -> {:error, "Can't reach the lunchbox server."}
    end
  end

  defp response(204, _body), do: :ok
  defp response(status, body) when status in 200..299, do: decode(body)
  defp response(401, _body), do: {:error, :unauthorized}
  defp response(403, _body), do: {:error, :unverified}
  defp response(404, _body), do: {:error, "That food was already removed."}
  defp response(422, body), do: {:error, validation_message(body)}
  defp response(429, _body), do: {:error, "Too many attempts. Try again in 5 minutes."}
  defp response(status, _body), do: {:error, "The lunchbox server answered #{status}."}

  # Post-quantum key exchange or no connection: traffic recorded today must stay
  # unreadable to a future quantum computer.
  defp tls do
    :httpc.ssl_verify_host_options(true) ++
      [versions: [:"tlsv1.3"], supported_groups: [:x25519mlkem768]]
  end

  # Plain http is only for a dev server on this machine or the local network.
  defp safe?(%URI{scheme: "https"}), do: true

  defp safe?(%URI{scheme: "http", host: host}) do
    case :inet.parse_ipv4strict_address(String.to_charlist(host || "")) do
      {:ok, {a, b, _, _}} ->
        a in [10, 127] or {a, b} == {192, 168} or (a == 172 and b in 16..31)

      _ ->
        false
    end
  end

  defp safe?(_uri), do: false

  defp authorization do
    case Lunchquest.Session.get() do
      %{"token" => token} -> [{~c"authorization", String.to_charlist("Bearer " <> token)}]
      nil -> []
    end
  end

  defp decode(body) do
    case JSON.decode(body) do
      {:ok, %{"data" => data}} -> {:ok, data}
      _ -> {:error, "The lunchbox server sent something unexpected."}
    end
  end

  # %{"errors" => %{"password" => ["should be at least 12 character(s)"]}}
  defp validation_message(body) do
    case JSON.decode(body) do
      {:ok, %{"errors" => errors}} when is_map(errors) ->
        Enum.map_join(errors, "\n", fn {field, messages} ->
          "#{String.capitalize(field)} #{messages |> List.wrap() |> Enum.join(", ")}."
        end)

      _ ->
        "The lunchbox server didn't accept that."
    end
  end

  # The Android emulator reaches the dev machine at 10.0.2.2; the iOS simulator shares its loopback.
  defp base_url do
    Application.get_env(:lunchquest, :api_url) ||
      if(:mob_nif.platform() == :android,
        do: "http://10.0.2.2:4000",
        else: "http://127.0.0.1:4000"
      )
  end
end
