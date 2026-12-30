defmodule Lunchquest.Session do
  @moduledoc "Who is signed in, kept in the iOS Keychain or Android Keystore-backed storage."

  @key "session"
  @pending "pending_sign_in"

  @doc ~S'Returns `%{"id" => _, "email" => _, "token" => _}`, or nil when nobody is signed in.'
  def get, do: read(@key)

  def put(%{"id" => _, "email" => _, "token" => _} = session) do
    with :ok <- write(@key, session), do: MobSecureStore.delete(@pending)
  end

  def delete, do: MobSecureStore.delete(@key)

  @doc """
  The sign-in waiting for its emailed code, `%{"email" => _, "verifier" => _}`, or nil.

  Stored because the phone may close the app while its user is reading the email. Has
  `"sent" => true` once the server accepted the request.
  """
  def pending, do: read(@pending)

  def put_pending(%{"email" => _, "verifier" => _} = pending), do: write(@pending, pending)

  defp write(key, value), do: MobSecureStore.put(key, JSON.encode!(value))

  defp read(key) do
    with {:ok, json} <- MobSecureStore.get(key), {:ok, value} <- JSON.decode(json) do
      value
    else
      _ -> nil
    end
  end
end
