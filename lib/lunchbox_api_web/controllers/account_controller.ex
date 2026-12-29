defmodule LunchboxApiWeb.AccountController do
  use LunchboxApiWeb, :controller

  alias LunchboxApi.Accounts

  action_fallback LunchboxApiWeb.FallbackController

  def register(conn, %{"user" => user_params}) when is_map(user_params) do
    with {:ok, user} <- Accounts.register_user(user_params) do
      conn |> put_status(:created) |> json(%{data: %{id: user.id, email: user.email}})
    end
  end

  def verify(conn, %{"user" => user_params}) when is_map(user_params) do
    with {:ok, user} <-
           Accounts.verify_email(
             user_params["email"],
             user_params["code"],
             user_params["password"]
           ) do
      send_token(conn, user)
    end
  end

  def forgot_password(conn, %{"user" => user_params}) when is_map(user_params) do
    with :ok <- Accounts.send_code(user_params["email"], "reset") do
      send_resp(conn, :no_content, "")
    end
  end

  def reset_password(conn, %{"user" => %{"password" => password} = user_params}) do
    with {:ok, user} <-
           Accounts.reset_password(user_params["email"], user_params["code"], password) do
      send_token(conn, user)
    end
  end

  def login(conn, %{"user" => user_params}) when is_map(user_params) do
    with {:ok, user} <- Accounts.authenticate(user_params["email"], user_params["password"]) do
      send_token(conn, user)
    end
  end

  def logout(conn, _params) do
    Accounts.delete_token(conn.assigns.token)
    send_resp(conn, :no_content, "")
  end

  def delete(conn, _params) do
    with {:ok, _user} <- Accounts.delete_user(conn.assigns.current_user) do
      send_resp(conn, :no_content, "")
    end
  end

  defp send_token(conn, user) do
    with {:ok, token} <- Accounts.create_token(user) do
      conn
      |> put_status(:created)
      |> put_resp_header("cache-control", "no-store")
      |> json(%{data: %{id: user.id, email: user.email, token: token}})
    end
  end
end
