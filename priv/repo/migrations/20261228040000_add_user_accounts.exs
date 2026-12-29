defmodule LunchboxApi.Repo.Migrations.AddUserAccounts do
  use Ecto.Migration

  def change do
    create table(:users) do
      add :email, :string, null: false
      add :password_hash, :string, null: false
      timestamps()
    end

    create unique_index(:users, [:email])

    create table(:user_tokens) do
      add :user_id, references(:users, on_delete: :delete_all), null: false
      add :token_hash, :binary, null: false
      timestamps(updated_at: false)
    end

    create unique_index(:user_tokens, [:token_hash])
    create index(:user_tokens, [:user_id])

    # Nullable: foods from before accounts existed have no owner, so the API no longer shows them.
    alter table(:foods) do
      add :user_id, references(:users, on_delete: :delete_all)
    end

    create index(:foods, [:user_id])
  end
end
