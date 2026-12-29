defmodule LunchboxApiWeb.FallbackController do
  @moduledoc """
  Translates controller action results into valid `Plug.Conn` responses.

  See `Phoenix.Controller.action_fallback/1` for more details.
  """
  use LunchboxApiWeb, :controller

  def call(conn, {:error, %Ecto.Changeset{} = changeset}) do
    conn
    |> put_status(:unprocessable_entity)
    |> put_view(LunchboxApiWeb.ChangesetView)
    |> render("error.json", changeset: changeset)
  end

  def call(conn, {:error, :not_found}) do
    conn
    |> put_status(:not_found)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("404.json")
  end

  def call(conn, {:error, :unauthorized}) do
    conn
    |> put_status(:unauthorized)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("401.json")
  end

  # Right password, but the email address still has to be verified.
  def call(conn, {:error, :unverified}) do
    conn
    |> put_status(:forbidden)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("403.json")
  end

  def call(conn, {:error, :invalid_code}) do
    conn
    |> put_status(:unprocessable_entity)
    |> json(%{errors: %{code: ["is wrong or has expired"]}})
  end

  def call(conn, {:error, :busy}) do
    conn
    |> put_status(:service_unavailable)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("503.json")
  end

  def call(conn, {:error, :too_many_requests}) do
    conn
    |> put_status(:too_many_requests)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("429.json")
  end

  def call(conn, {:error, %Ecto.NoResultsError{}}) do
    conn
    |> put_status(:not_found)
    |> put_view(LunchboxApiWeb.ErrorView)
    |> render("404.json")
  end
end
