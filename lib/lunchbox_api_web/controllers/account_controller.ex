defmodule LunchboxApiWeb.AccountController do
  use LunchboxApiWeb, :controller

  alias LunchboxApi.Accounts

  action_fallback LunchboxApiWeb.FallbackController

  def request_code(conn, %{"login" => login}) when is_map(login) do
    with :ok <- Accounts.request_code(login), do: send_resp(conn, :no_content, "")
  end

  def sign_in(conn, %{"login" => login}) when is_map(login) do
    with {:ok, {user, token}} <- Accounts.sign_in(login["code"], login["verifier"]) do
      conn
      |> put_status(:created)
      |> put_resp_header("cache-control", "no-store")
      |> json(%{data: %{id: user.id, email: user.email, token: token}})
    end
  end

  def sign_out(conn, _params) do
    Accounts.delete_token(conn.assigns.token)
    send_resp(conn, :no_content, "")
  end

  def sign_out_everywhere(conn, _params) do
    Accounts.delete_all_tokens(conn.assigns.current_user)
    send_resp(conn, :no_content, "")
  end

  def delete(conn, _params) do
    with {:ok, _user} <- Accounts.delete_user(conn.assigns.current_user) do
      send_resp(conn, :no_content, "")
    end
  end
end
