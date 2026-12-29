defmodule LunchboxApi.Accounts.UserToken do
  use Ecto.Schema

  schema "user_tokens" do
    field :token_hash, :binary, redact: true
    # "session" for login tokens, "verify" and "reset" for emailed codes
    field :context, :string, default: "session"
    belongs_to :user, LunchboxApi.Accounts.User

    timestamps(updated_at: false)
  end
end
