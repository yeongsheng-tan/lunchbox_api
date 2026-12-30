defmodule LunchboxApi.Repo.Migrations.GoPasswordless do
  use Ecto.Migration

  # Matches no password: whoever rolls back has to reset theirs by email.
  @unusable "$argon2id$v=19$m=256,t=1,p=1$" <>
              "AAAAAAAAAAAAAAAAAAAAAA$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"

  def up do
    create table(:login_codes) do
      add :email, :string, null: false
      add :challenge, :string, null: false
      add :code_hash, :binary, null: false
      add :attempts, :integer, null: false, default: 0
      timestamps(updated_at: false)
    end

    create index(:login_codes, [:challenge])

    # Codes mailed by the old version, which would look like sessions without their context.
    execute "DELETE FROM user_tokens WHERE context <> 'session'"

    alter table(:user_tokens) do
      remove :context
    end

    alter table(:users) do
      remove :password_hash
      remove :verified_at
    end
  end

  def down do
    alter table(:users) do
      add :password_hash, :string, null: false, default: @unusable
      add :verified_at, :naive_datetime, default: fragment("now()")
    end

    # The defaults only fill existing rows; new users must bring their own values.
    alter table(:users) do
      modify :password_hash, :string, null: false, default: nil
      modify :verified_at, :naive_datetime, default: nil
    end

    alter table(:user_tokens) do
      add :context, :string, null: false, default: "session"
    end

    drop table(:login_codes)
  end
end
