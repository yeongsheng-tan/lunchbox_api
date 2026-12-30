defmodule LunchboxApi.Accounts.LoginCode do
  use Ecto.Schema
  import Ecto.Changeset

  schema "login_codes" do
    field :email, :string
    # SHA-256 of the secret kept on the phone that asked, as unpadded URL-safe Base64
    field :challenge, :string
    field :code_hash, :binary, redact: true
    field :attempts, :integer, default: 0

    timestamps(updated_at: false)
  end

  @doc false
  def changeset(attrs) do
    %__MODULE__{}
    |> cast(attrs, [:email, :challenge])
    |> validate_required([:challenge])
    |> validate_format(:challenge, ~r/\A[A-Za-z0-9_-]{43}\z/)
    |> LunchboxApi.Accounts.User.validate_email()
  end
end
