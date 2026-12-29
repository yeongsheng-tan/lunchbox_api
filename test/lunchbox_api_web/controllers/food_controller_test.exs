defmodule LunchboxApiWeb.FoodControllerTest do
  import Plug.Conn
  import Phoenix.ConnTest
  use LunchboxApiWeb.ConnCase

  alias LunchboxApi.Lunchbox
  alias LunchboxApi.Lunchbox.Food

  @create_attrs %{
    name: "some name",
    status: "some status"
  }
  @update_attrs %{
    name: "some updated name",
    status: "some updated status"
  }
  @invalid_attrs %{name: nil, status: nil}

  # setup auth on conn
  setup %{conn: _conn} do
    user = user_fixture()

    conn =
      build_conn()
      |> log_in(user)
      |> put_req_header("accept", "application/json")

    {:ok, conn: conn, user: user}
  end

  def fixture(:food, user) do
    {:ok, food} = Lunchbox.create_food(user, @create_attrs)
    food
  end

  describe "index" do
    test "lists all foods", %{conn: conn} do
      conn = get(conn, Routes.food_path(conn, :index))
      assert json_response(conn, 200)["data"] == []
    end
  end

  describe "create food" do
    test "renders food when data is valid", %{conn: conn} do
      conn = post(conn, Routes.food_path(conn, :create), food: @create_attrs)
      assert %{"id" => id} = json_response(conn, 201)["data"]

      conn = get(conn, Routes.food_path(conn, :show, id))

      assert %{
               "id" => _id,
               "name" => "some name",
               "status" => "some status"
             } = json_response(conn, 200)["data"]
    end

    test "renders errors when data is invalid", %{conn: conn} do
      conn = post(conn, Routes.food_path(conn, :create), food: @invalid_attrs)
      assert json_response(conn, 422)["errors"] != %{}
    end
  end

  describe "someone else's food" do
    setup [:create_food]

    test "can't be listed, read, changed or deleted", %{food: food, user: owner} do
      other = build_conn() |> log_in(user_fixture())

      assert json_response(get(other, Routes.food_path(other, :index)), 200)["data"] == []
      assert json_response(get(other, Routes.food_path(other, :show, food)), 404)

      assert json_response(
               put(other, Routes.food_path(other, :update, food), food: @update_attrs),
               404
             )

      assert json_response(delete(other, Routes.food_path(other, :delete, food)), 404)
      assert Lunchbox.get_food!(owner, food.id) == food
    end

    test "can't be created by naming another owner", %{conn: conn, user: user} do
      other = user_fixture()
      attrs = Map.put(@create_attrs, :user_id, other.id)

      id =
        json_response(post(conn, Routes.food_path(conn, :create), food: attrs), 201)["data"]["id"]

      assert Lunchbox.get_food(user, id)
      refute Lunchbox.get_food(other, id)
    end
  end

  describe "update food" do
    setup [:create_food]

    test "renders food when data is valid", %{conn: conn, food: %Food{id: id} = food} do
      conn = put(conn, Routes.food_path(conn, :update, food), food: @update_attrs)
      assert %{"id" => ^id} = json_response(conn, 200)["data"]

      conn = get(conn, Routes.food_path(conn, :show, id))

      assert %{
               "id" => _id,
               "name" => "some updated name",
               "status" => "some updated status"
             } = json_response(conn, 200)["data"]
    end

    test "renders errors when data is invalid", %{conn: conn, food: food} do
      conn = put(conn, Routes.food_path(conn, :update, food), food: @invalid_attrs)
      assert json_response(conn, 422)["errors"] != %{}
    end
  end

  describe "delete food" do
    setup [:create_food]

    test "deletes chosen food", %{conn: conn, food: food} do
      conn = delete(conn, Routes.food_path(conn, :delete, food))
      assert response(conn, 204)

      conn = get(conn, Routes.food_path(conn, :show, food))
      assert json_response(conn, 404) == %{"errors" => %{"detail" => "Not Found"}}
    end
  end

  defp create_food(%{user: user}) do
    food = fixture(:food, user)
    {:ok, food: food}
  end
end
