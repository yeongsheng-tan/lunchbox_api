defmodule LunchboxApi.Lunchbox do
  @moduledoc """
  The Lunchbox context.
  """

  import Ecto.Query, warn: false
  alias LunchboxApi.Repo

  alias LunchboxApi.Accounts.User
  alias LunchboxApi.Lunchbox.Food

  @doc """
  Returns the foods `user` owns.

  ## Examples

      iex> list_foods(user)
      [%Food{}, ...]

  """
  def list_foods(%User{} = user) do
    Repo.all(owned_by(user))
  end

  @doc """
  Gets a single food that `user` owns.

  Returns `nil` if the Food does not exist or belongs to someone else.

  ## Examples

      iex> get_food(user, 123)
      %Food{}

      iex> get_food(user, 456)
      nil

  """
  def get_food(%User{} = user, id), do: Repo.get(owned_by(user), id)

  @doc """
  Gets a single food that `user` owns.

  Raises `Ecto.NoResultsError` if the Food does not exist or belongs to someone else.

  ## Examples

      iex> get_food!(user, 123)
      %Food{}

      iex> get_food!(user, 456)
      ** (Ecto.NoResultsError)

  """
  def get_food!(%User{} = user, id), do: Repo.get!(owned_by(user), id)

  defp owned_by(user), do: where(Food, user_id: ^user.id)

  @doc """
  Creates a food owned by `user`.

  ## Examples

      iex> create_food(user, %{field: value})
      {:ok, %Food{}}

      iex> create_food(user, %{field: bad_value})
      {:error, %Ecto.Changeset{}}

  """
  def create_food(%User{} = user, attrs) do
    %Food{user_id: user.id}
    |> Food.changeset(attrs)
    |> Repo.insert()
  end

  @doc """
  Updates a food.

  ## Examples

      iex> update_food(food, %{field: new_value})
      {:ok, %Food{}}

      iex> update_food(food, %{field: bad_value})
      {:error, %Ecto.Changeset{}}

  """
  def update_food(%Food{} = food, attrs) do
    food
    |> Food.changeset(attrs)
    |> Repo.update()
  end

  @doc """
  Deletes a Food.

  ## Examples

      iex> delete_food(food)
      {:ok, %Food{}}

      iex> delete_food(food)
      {:error, %Ecto.Changeset{}}

  """
  def delete_food(%Food{} = food) do
    Repo.delete(food)
  end

  @doc """
  Returns an `%Ecto.Changeset{}` for tracking food changes.

  ## Examples

      iex> change_food(food)
      %Ecto.Changeset{source: %Food{}}

  """
  def change_food(%Food{} = food) do
    Food.changeset(food, %{})
  end
end
