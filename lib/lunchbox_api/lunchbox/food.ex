defmodule LunchboxApi.Lunchbox.Food do
  use Ecto.Schema
  import Ecto.Changeset

  schema "foods" do
    field :name, :string
    field :status, :string
    belongs_to :user, LunchboxApi.Accounts.User

    timestamps()
  end

  @doc false
  def changeset(food, attrs) do
    food
    |> cast(attrs, [:name, :status])
    |> validate_required([:name, :status])
    |> validate_length(:name, max: 255)
    |> validate_length(:status, max: 255)
  end
end
