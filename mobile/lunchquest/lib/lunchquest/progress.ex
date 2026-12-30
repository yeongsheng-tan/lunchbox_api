defmodule Lunchquest.Progress do
  @moduledoc """
  Game rules: XP, levels, streaks, daily quests, badges. Pure; the screen persists the map.

  Built to bring people back without punishing them: one missed day never breaks
  a streak, XP and badges are never taken away, and XP stops after 10 packs/eats a day.
  """

  @xp %{pack: 10, eat: 20}
  @quest_xp 30
  @daily_cap 10

  def new do
    %{
      xp: 0,
      streak: 0,
      best_streak: 0,
      last_day: nil,
      today: %{},
      claimed: [],
      eaten: 0,
      foods: MapSet.new()
    }
  end

  @doc "Records a `:pack` or `:eat` of `name`. Returns the new progress and what to celebrate."
  def record(progress, action, name, today) do
    today = latest_day(progress, today)
    before = roll_day(progress, today)
    key = name |> String.trim() |> String.downcase()

    updated =
      before
      |> bump(action)
      |> bump_if(action == :pack and key not in before.foods, :new)
      |> Map.update!(:foods, &MapSet.put(&1, key))
      |> Map.update!(:eaten, &if(action == :eat, do: &1 + 1, else: &1))
      |> touch_streak(today)
      |> add_action_xp(action)

    won =
      Enum.filter(quests(updated, today), &(&1.done >= &1.goal and &1.id not in updated.claimed))

    updated = %{
      updated
      | claimed: Enum.map(won, & &1.id) ++ updated.claimed,
        xp: updated.xp + @quest_xp * length(won)
    }

    {updated, celebrations(before, updated, won)}
  end

  @doc "Today's three quests. Goals rotate by date, so everyone can predict them: no random rewards."
  def quests(progress, today) do
    today = latest_day(progress, today)
    counts = roll_day(progress, today).today
    goal = rem(Date.day_of_year(today), 3) + 1

    for {id, title, goal} <- [
          {:pack, "Pack #{goal} #{plural(goal)}", goal},
          {:eat, "Eat #{4 - goal} #{plural(4 - goal)}", 4 - goal},
          {:new, "Pack something new", 1}
        ] do
      %{id: id, title: title, goal: goal, done: min(Map.get(counts, id, 0), goal), xp: @quest_xp}
    end
  end

  @doc "Streak as of `today`: 0 once more than one full day was missed."
  def streak(%{last_day: nil}, _today), do: 0

  def streak(progress, today),
    do: if(Date.diff(today, progress.last_day) <= 2, do: progress.streak, else: 0)

  @doc "Level number, plus XP earned inside it and XP it needs. Level n takes n * 100 XP."
  def level(%{xp: xp}), do: level(xp, 1)
  defp level(xp, n) when xp >= n * 100, do: level(xp - n * 100, n + 1)
  defp level(xp, n), do: %{number: n, xp: xp, needed: n * 100}

  def badges(progress) do
    [
      %{icon: "🥄", title: "First bite", earned: progress.eaten >= 1},
      %{icon: "🔥", title: "3-day streak", earned: progress.best_streak >= 3},
      %{icon: "🏆", title: "7-day streak", earned: progress.best_streak >= 7},
      %{icon: "🧭", title: "10 different foods", earned: MapSet.size(progress.foods) >= 10},
      %{icon: "🍽️", title: "25 foods eaten", earned: progress.eaten >= 25}
    ]
  end

  # Flying west or fixing the clock can move the date back; that must not replay a day's rewards.
  defp latest_day(%{last_day: nil}, today), do: today
  defp latest_day(%{last_day: last_day}, today), do: Enum.max([last_day, today], Date)

  defp roll_day(%{last_day: today} = progress, today), do: progress
  defp roll_day(progress, _today), do: %{progress | today: %{}, claimed: []}

  defp bump(progress, key), do: %{progress | today: Map.update(progress.today, key, 1, &(&1 + 1))}
  defp bump_if(progress, true, key), do: bump(progress, key)
  defp bump_if(progress, false, _key), do: progress

  defp touch_streak(%{last_day: today} = progress, today), do: progress

  defp touch_streak(progress, today) do
    streak = streak(progress, today) + 1
    %{progress | streak: streak, best_streak: max(streak, progress.best_streak), last_day: today}
  end

  defp add_action_xp(progress, action) do
    if progress.today[action] <= @daily_cap,
      do: %{progress | xp: progress.xp + @xp[action]},
      else: progress
  end

  defp celebrations(before, updated, won) do
    level = level(updated).number

    new_badges =
      for {old, %{earned: true} = new} <- Enum.zip(badges(before), badges(updated)),
          !old.earned,
          do: new

    Enum.map(won, &"✅ Quest done: #{&1.title}  +#{&1.xp} XP") ++
      Enum.map(new_badges, &"#{&1.icon} New badge: #{&1.title}") ++
      if(level > level(before).number, do: ["⭐ You reached level #{level}!"], else: [])
  end

  defp plural(1), do: "food"
  defp plural(_), do: "foods"
end
