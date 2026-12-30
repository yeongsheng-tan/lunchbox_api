---
status: accepted
date: 2026-12-29
applies_to:
  - "mobile/lunchquest/lib/lunchquest/progress.ex"
  - "mobile/lunchquest/lib/lunchquest/home_screen.ex"
---

# 10. Game progress stays on the phone, and never punishes

## Context

The app should be engaging: XP, levels, streaks, quests and badges. Such things can also be used to pressure people.

## Decision

Rules that bring people back without punishing them:

- A single missed day doesn't break a streak, two do. XP, badges and the best streak are never taken away.
- Quests change by date and are the same for everyone. No random rewards.
- XP stops after 10 packs and 10 meals a day.
- The reminder is off until asked for, and there is one at most: noon the next day. Someone who stops opening the app hears from it once.

Progress is stored on the phone, per user. The server only knows foods.

## Consequences

- ✅ The server needs no game rules, and stores nothing but the foods
- ✅ The rules are plain functions without a clock, network or storage
- ❌ Progress is lost with the phone or when the app is deleted, unless an iOS backup is restored, and differs between two phones
- ❌ People can cheat, which only matters if progress is ever compared

## Checked by

- [`progress_test.exs`](../../mobile/lunchquest/test/lunchquest/progress_test.exs): the rules, with their numbers
- [`home_screen_test.exs`](../../mobile/lunchquest/test/lunchquest/home_screen_test.exs): the reminder, and progress per user
