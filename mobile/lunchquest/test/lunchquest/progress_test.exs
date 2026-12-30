defmodule Lunchquest.ProgressTest do
  use ExUnit.Case, async: true

  alias Lunchquest.Progress

  # Day 1 of the year: pack 2, eat 2, pack something new.
  @day ~D[2026-01-01]

  defp play(progress \\ Progress.new(), actions, day) do
    Enum.reduce(actions, progress, fn {action, name}, p ->
      p |> Progress.record(action, name, day) |> elem(0)
    end)
  end

  test "a quest pays out once" do
    {progress, won} = Progress.record(Progress.new(), :pack, "Apple", @day)
    assert ["✅ Quest done: Pack something new" <> _] = won
    assert progress.xp == 10 + 30

    assert {%{xp: 50}, []} =
             Progress.record(%{progress | today: %{new: 1}}, :pack, "apple ", @day)
  end

  test "streak grows daily, survives one missed day, then resets without losing the best" do
    progress =
      play([pack: "a"], @day)
      |> play([pack: "a"], Date.add(@day, 1))
      |> play([pack: "a"], Date.add(@day, 3))

    assert progress.streak == 3
    assert Progress.streak(progress, Date.add(@day, 5)) == 3
    assert Progress.streak(progress, Date.add(@day, 6)) == 0

    later = play(progress, [pack: "a"], Date.add(@day, 6))
    assert {later.streak, later.best_streak} == {1, 3}
  end

  test "action XP stops at the daily cap and returns the next day" do
    capped = play(List.duplicate({:pack, "a"}, 10), @day)
    assert play(capped, [pack: "a"], @day).xp == capped.xp
    assert play(capped, [pack: "a"], Date.add(@day, 1)).xp > capped.xp
  end

  test "a date that moves back doesn't replay the day" do
    progress = play([pack: "a", pack: "b"], @day)
    back = Date.add(@day, -1)
    assert Progress.quests(progress, back) == Progress.quests(progress, @day)
    assert {%{streak: 1, last_day: @day}, []} = Progress.record(progress, :pack, "a", back)
  end

  test "quests reset on a new day" do
    progress = play([pack: "a", pack: "b"], @day)
    assert Enum.all?(Progress.quests(progress, Date.add(@day, 1)), &(&1.done == 0))
  end

  test "eating pays twice as much as packing, each quest pays 30" do
    # 2 packs, 2 meals and something new: all three quests of this day.
    progress = play([pack: "a", pack: "b", eat: "a", eat: "b"], @day)
    assert progress.xp == 2 * 10 + 2 * 20 + 3 * 30
  end

  test "quests are the same for everyone and change with the date" do
    titles = fn progress, day -> for quest <- Progress.quests(progress, day), do: quest.title end
    veteran = play([pack: "a", eat: "a"], Date.add(@day, -1))

    for day <- Date.range(@day, Date.add(@day, 2)),
        do: assert(titles.(veteran, day) == titles.(Progress.new(), day))

    assert titles.(Progress.new(), @day) == ["Pack 2 foods", "Eat 2 foods", "Pack something new"]

    assert titles.(Progress.new(), Date.add(@day, 1)) ==
             ["Pack 3 foods", "Eat 1 food", "Pack something new"]
  end

  test "badges: what each takes, and that a broken streak doesn't take them back" do
    earned = fn progress -> for b <- Progress.badges(progress), b.earned, do: b.title end
    assert earned.(Progress.new()) == []
    assert earned.(play([eat: "a"], @day)) == ["First bite"]

    assert earned.(play(for(n <- 1..10, do: {:pack, "food #{n}"}), @day)) == [
             "10 different foods"
           ]

    assert "25 foods eaten" in earned.(play(List.duplicate({:eat, "a"}, 25), @day))

    week = Enum.reduce(0..6, Progress.new(), &play(&2, [pack: "a"], Date.add(@day, &1)))
    assert earned.(week) == ["3-day streak", "7-day streak"]
    later = play(week, [pack: "a"], Date.add(@day, 30))
    assert later.streak == 1
    assert earned.(later) == ["3-day streak", "7-day streak"]
  end

  test "level boundaries" do
    assert Progress.level(%{xp: 99}) == %{number: 1, xp: 99, needed: 100}
    assert Progress.level(%{xp: 100}) == %{number: 2, xp: 0, needed: 200}
    assert Progress.level(%{xp: 300}).number == 3
  end
end
