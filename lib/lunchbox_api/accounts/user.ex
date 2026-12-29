defmodule LunchboxApi.Accounts.User do
  use Ecto.Schema
  import Ecto.Changeset

  schema "users" do
    field :email, :string
    field :password, :string, virtual: true, redact: true
    field :password_hash, :string, redact: true
    field :verified_at, :naive_datetime

    timestamps()
  end

  @doc false
  def registration_changeset(user, attrs) do
    user
    |> cast(attrs, [:email, :password])
    |> validate_required([:email, :password])
    |> update_change(:email, &normalize_email/1)
    |> validate_format(:email, ~r/\A[^\s@[:cntrl:]]+@[^\s@[:cntrl:]]+\z/,
      message: "must be an email address"
    )
    |> validate_length(:email, max: 160, count: :bytes)
    |> unique_constraint(:email)
    |> validate_password()
  end

  @doc false
  def password_changeset(user, attrs) do
    user
    |> cast(attrs, [:password])
    |> validate_required([:password])
    |> validate_password()
  end

  def normalize_email(email), do: email |> String.trim() |> String.downcase()

  defp validate_password(changeset) do
    changeset
    |> validate_length(:password, min: 12, max: 128)
    |> hash_password()
  end

  defp hash_password(%{valid?: true, changes: %{password: password}} = changeset) do
    changeset
    |> put_change(:password_hash, Argon2.hash_pwd_salt(password))
    |> delete_change(:password)
  end

  defp hash_password(changeset), do: changeset
end
