defmodule LunchboxApi.Accounts.User do
  use Ecto.Schema
  import Ecto.Changeset

  # Created when the owner of the address first signs in with an emailed code.
  schema "users" do
    field :email, :string

    timestamps()
  end

  def validate_email(changeset) do
    changeset
    |> validate_required([:email])
    |> update_change(:email, &(&1 |> String.trim() |> String.downcase()))
    |> validate_format(:email, ~r/\A[^\s@[:cntrl:]]+@[^\s@[:cntrl:]]+\z/,
      message: "must be an email address"
    )
    |> validate_length(:email, max: 160, count: :bytes)
  end
end
