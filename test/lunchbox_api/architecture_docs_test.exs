defmodule LunchboxApi.ArchitectureDocsTest do
  @moduledoc "Compares the architecture document and the decision records with the running code."
  use LunchboxApi.DataCase

  @architecture File.read!("arc42-architecture.md")
  @adrs Path.wildcard("docs/adr/0*.md")

  test "the data diagram shows the real tables and columns" do
    [_, diagram] = Regex.run(~r/```mermaid\nerDiagram\n(.*?)```/s, @architecture)

    drawn =
      for [_, table, body] <- Regex.scan(~r/^    (\w+) \{\n(.*?)^    \}/ms, diagram),
          [_, type, column] <- Regex.scan(~r/^\s+(\w+) (\w+)/m, body),
          do: [table, column, type]

    real =
      LunchboxApi.Repo.query!("""
      SELECT table_name, column_name, udt_name FROM information_schema.columns
      WHERE table_schema = 'public' AND table_name <> 'schema_migrations'
      """).rows

    assert Enum.sort(drawn) == Enum.sort(real)
  end

  test "the process diagram shows what the server really starts" do
    [_, diagram] = Regex.run(~r/### 5.3.*?```mermaid\n(.*?)```/s, @architecture)
    drawn = for [_, name] <- Regex.scan(~r/sup --> \w+\[([\w.]+)/, diagram), do: name

    running =
      for {id, pid, _, _} <- Supervisor.which_children(LunchboxApi.Supervisor) do
        case Process.info(pid, :registered_name) do
          {:registered_name, name} -> inspect(name)
          _ -> inspect(id)
        end
      end

    # PubSub's supervisor calls itself LunchboxApi.PubSub.Supervisor.
    running = Enum.map(running, &String.replace_suffix(&1, "PubSub.Supervisor", "PubSub"))
    assert Enum.sort(drawn) == Enum.sort(running)
  end

  test "the app diagram shows every module of the app" do
    [_, diagram] = Regex.run(~r/### 5.4.*?subgraph app[^\n]*\n(.*?)\n    end/s, @architecture)
    drawn = for [_, name] <- Regex.scan(~r/\w+\[(\w+)/, diagram), do: name

    real =
      for file <- Path.wildcard("mobile/lunchquest/lib/**/*.ex"),
          [_, name] <- Regex.scan(~r/^defmodule Lunchquest\.(\S+) do/m, File.read!(file)),
          do: name

    assert Enum.sort(drawn) == Enum.sort(real)
  end

  test "modules named in the architecture document exist" do
    names = Regex.scan(~r/`(LunchboxApi(?:Web)?(?:\.[A-Z]\w+)+)`/, @architecture)
    assert length(names) > 5

    for [_, name] <- names,
        do: assert({name, Code.ensure_loaded?(Module.concat([name]))} == {name, true})
  end

  test "decisions are numbered without gaps, listed with their status, and about existing files" do
    index = File.read!("docs/adr/README.md")

    for {file, number} <- Enum.with_index(@adrs, 1) do
      name = Path.basename(file)
      text = File.read!(file)
      assert {file, String.to_integer(String.slice(name, 0, 4))} == {file, number}
      [_, status] = Regex.run(~r/\A---\nstatus: (.+)\ndate: \d{4}-\d\d-\d\d\n/, text)
      assert status =~ ~r/^(proposed|accepted|deprecated|superseded by ADR-\d{4})$/
      [_, title] = Regex.run(~r/^# (\d+\. .+)$/m, text)
      assert {file, index =~ "| [#{title}](#{name}) | #{status} |"} == {file, true}

      for [_, glob] <- Regex.scan(~r/^  - "(.+)"$/m, text),
          do: assert({file, glob, Path.wildcard(glob) != []} == {file, glob, true})
    end
  end
end
