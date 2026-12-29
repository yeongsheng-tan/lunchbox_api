defmodule Lunchquest.Session do
  @moduledoc "Who is signed in, kept in the iOS Keychain or Android Keystore-backed storage."

  @key "session"

  @doc ~S'Returns `%{"id" => _, "email" => _, "token" => _}`, or nil when nobody is signed in.'
  def get do
    with {:ok, json} <- MobSecureStore.get(@key), {:ok, session} <- JSON.decode(json) do
      session
    else
      _ -> nil
    end
  end

  def put(%{"id" => _, "email" => _, "token" => _} = session),
    do: MobSecureStore.put(@key, JSON.encode!(session))

  def delete, do: MobSecureStore.delete(@key)
end
