defmodule LunchboxApiWeb.FoodController do
  use LunchboxApiWeb, :controller

  alias LunchboxApi.Lunchbox
  alias LunchboxApi.Lunchbox.Food

  action_fallback LunchboxApiWeb.FallbackController

  def index(conn, _params) do
    foods = Lunchbox.list_foods(conn.assigns.current_user)
    render(conn, "index.json", foods: foods)
  end

  def create(conn, %{"food" => food_params}) do
    with {:ok, %Food{} = food} <- Lunchbox.create_food(conn.assigns.current_user, food_params) do
      conn
      |> put_status(:created)
      |> put_resp_header("location", Routes.food_path(conn, :show, food))
      |> render("show.json", food: food)
    end
  end

  def show(conn, %{"id" => id}) do
    case Lunchbox.get_food(conn.assigns.current_user, id) do
      nil -> {:error, :not_found}
      food -> render(conn, "show.json", food: food)
    end
  end

  def update(conn, %{"id" => id, "food" => food_params}) do
    case Lunchbox.get_food(conn.assigns.current_user, id) do
      nil ->
        {:error, :not_found}

      food ->
        with {:ok, %Food{} = food} <- Lunchbox.update_food(food, food_params) do
          render(conn, "show.json", food: food)
        end
    end
  end

  def delete(conn, %{"id" => id}) do
    case Lunchbox.get_food(conn.assigns.current_user, id) do
      nil ->
        {:error, :not_found}

      food ->
        with {:ok, %Food{}} <- Lunchbox.delete_food(food) do
          send_resp(conn, :no_content, "")
        end
    end
  end
end
