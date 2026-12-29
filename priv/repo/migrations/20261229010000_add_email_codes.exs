defmodule LunchboxApi.Repo.Migrations.AddEmailCodes do
  use Ecto.Migration

  def change do
    alter table(:users) do
      add :verified_at, :naive_datetime
    end

    # "session" for login tokens, "verify" and "reset" for emailed codes
    alter table(:user_tokens) do
      add :context, :string, null: false, default: "session"
    end
  end
end
