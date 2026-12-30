defmodule LunchboxApi.LunchboxTest do
  use LunchboxApi.DataCase

  alias LunchboxApi.Lunchbox

  setup do
    {:ok, user: LunchboxApiWeb.ConnCase.user_fixture()}
  end

  describe "foods" do
    alias LunchboxApi.Lunchbox.Food

    @valid_attrs %{name: "some name", status: "some status"}
    @update_attrs %{name: "some updated name", status: "some updated status"}
    @invalid_attrs %{name: nil, status: nil}

    def food_fixture(user) do
      {:ok, food} = Lunchbox.create_food(user, @valid_attrs)
      food
    end

    test "list_foods/1 returns the foods of the user", %{user: user} do
      food = food_fixture(user)
      assert Lunchbox.list_foods(user) == [food]
    end

    test "get_food!/2 returns the food with given id", %{user: user} do
      food = food_fixture(user)
      assert Lunchbox.get_food!(user, food.id) == food
    end

    test "create_food/2 with valid data creates a food", %{user: user} do
      assert {:ok, %Food{} = food} = Lunchbox.create_food(user, @valid_attrs)
      assert food.name == "some name"
      assert food.status == "some status"
    end

    test "create_food/2 with invalid data returns error changeset", %{user: user} do
      assert {:error, %Ecto.Changeset{}} = Lunchbox.create_food(user, @invalid_attrs)
    end

    test "update_food/2 with valid data updates the food", %{user: user} do
      food = food_fixture(user)
      assert {:ok, %Food{} = food} = Lunchbox.update_food(food, @update_attrs)
      assert food.name == "some updated name"
      assert food.status == "some updated status"
    end

    test "update_food/2 with invalid data returns error changeset", %{user: user} do
      food = food_fixture(user)
      assert {:error, %Ecto.Changeset{}} = Lunchbox.update_food(food, @invalid_attrs)
      assert food == Lunchbox.get_food!(user, food.id)
    end

    test "delete_food/1 deletes the food", %{user: user} do
      food = food_fixture(user)
      assert {:ok, %Food{}} = Lunchbox.delete_food(food)
      assert_raise Ecto.NoResultsError, fn -> Lunchbox.get_food!(user, food.id) end
    end

    test "names keep their case and any script, without spaces around them", %{user: user} do
      for {typed, stored} <- [
            {"  apple Pie ", "apple Pie"},
            {"\u3000午餐 便當\n", "午餐 便當"},
            {"🍱 crème brûlée", "🍱 crème brûlée"}
          ] do
        assert {:ok, food} = Lunchbox.create_food(user, %{name: typed, status: " packed "})
        assert {food.name, food.status} == {stored, "packed"}
        assert Lunchbox.get_food(user, food.id).name == stored
      end

      assert {:error, _} = Lunchbox.create_food(user, %{name: " \u3000 ", status: "packed"})
      assert {:error, _} = Lunchbox.create_food(user, %{name: nil, status: nil})
    end

    test "a status is free text; name and status are at most 255 characters", %{user: user} do
      fits = String.duplicate("a", 255)
      assert {:ok, %Food{}} = Lunchbox.create_food(user, %{name: fits, status: fits})

      assert {:error, changeset} =
               Lunchbox.create_food(user, %{name: fits <> "a", status: fits <> "a"})

      assert Keyword.keys(changeset.errors) |> Enum.sort() == [:name, :status]
    end

    test "foods from before accounts existed have no owner and stay hidden", %{user: user} do
      LunchboxApi.Repo.insert!(%Food{name: "old", status: "packed"})
      assert Lunchbox.list_foods(user) == []
    end

    test "change_food/1 returns a food changeset", %{user: user} do
      food = food_fixture(user)
      assert %Ecto.Changeset{} = Lunchbox.change_food(food)
    end
  end
end
