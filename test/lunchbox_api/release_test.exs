defmodule LunchboxApi.ReleaseTest do
  # Runs real migrations, but inside the sandbox's transaction, so the test database keeps its tables.
  use LunchboxApi.DataCase

  alias LunchboxApi.{Release, Repo}

  @add_user_accounts 20_261_228_040_000

  defp table?(name),
    do: Repo.query!("SELECT to_regclass($1) IS NOT NULL", [name]).rows == [[true]]

  setup do
    # `mix test` has just loaded the same migrations.
    Code.put_compiler_option(:ignore_module_conflict, true)
    on_exit(fn -> Code.put_compiler_option(:ignore_module_conflict, false) end)
  end

  test "production migrations can be rolled back and run again without losing foods" do
    Repo.query!("INSERT INTO foods (name, status, inserted_at, updated_at)
                 VALUES ('old', 'packed', now(), now())")

    Release.rollback(Repo, @add_user_accounts)
    refute table?("users")
    refute table?("user_tokens")

    Release.migrate()
    assert table?("users")
    assert table?("user_tokens")
    assert Repo.query!("SELECT name, user_id FROM foods").rows == [["old", nil]]
  end
end
