defmodule LunchboxApiWeb.UserAuth do
  @moduledoc "Requires an `Authorization: Bearer <token>` header and assigns its user."
  import Plug.Conn

  alias LunchboxApi.Accounts

  def require_user(conn, _opts) do
    with ["Bearer " <> token] <- get_req_header(conn, "authorization"),
         %Accounts.User{} = user <- Accounts.get_user_by_token(token) do
      assign(conn, :current_user, user) |> assign(:token, token)
    else
      _ ->
        conn
        |> put_resp_header("www-authenticate", "Bearer")
        |> LunchboxApiWeb.FallbackController.call({:error, :unauthorized})
        |> halt()
    end
  end
end
