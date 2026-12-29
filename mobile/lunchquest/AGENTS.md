# AGENTS.md: lunchquest

Lunchquest is a [Mob](https://hexdocs.pm/mob) app: Elixir on the BEAM,
running on the phone, rendering native SwiftUI / Jetpack Compose views. Screens
live in `lib/lunchquest/`; `lib/lunchquest/app.ex` starts the app.

## Where Mob's docs are

Read the docs for the mob version this app actually uses, in this order:

1. **`deps/mob/guides/*.md` and `deps/mob/usage-rules.md`**, after `mix deps.get`.
   These match the installed version exactly. (With a `path:` dependency on
   mob, read that checkout's `guides/` instead.)
2. **https://hexdocs.pm/mob/llms.txt**, the index of every page. Each page is
   also served as Markdown at `https://hexdocs.pm/mob/<page>.md`, e.g.
   https://hexdocs.pm/mob/screen_lifecycle.md. Hexdocs shows the latest
   release; check `mix.lock` if behaviour differs.
3. **`mix hex.docs fetch mob`** for offline docs, written to
   `~/.hex/docs/hexpm/mob/<version>/`.
4. **IEx**: `iex -S mix`, then `h Mob.Socket.start_async` (any module or
   function).

Guides to start with: `getting_started`, `screen_lifecycle` (including async
loading with `start_async/3` / `handle_async/3`), `components`, `events`,
`navigation`, `testing` (`Mob.ScreenCase`), `coming_from_liveview`.

## Rules for this app

- Load data asynchronously with `Mob.Socket.start_async/3` and handle the result
  in `handle_async/3` (LiveView's `start_async`; `assign_async` is a `:loading`
  assign plus `start_async`). Never a bare `Task.async` in a screen.
- Long or paginated lists use `<LazyList>` with `on_end_reached`. Mob has no
  `stream`.
- Write UI with the `~MOB` sigil.
- Test screens with `Mob.ScreenCase` (`mount_screen`, `render_event`,
  `render_info`, `render_async`).

If you use [usage_rules](https://hexdocs.pm/usage_rules), `mix usage_rules.sync`
picks up `deps/mob/usage-rules.md`.

## Insider (runtime observation)

[Insider](https://hexdocs.pm/insider) lets you observe this app while it runs
on an iOS simulator, Android emulator, or Android phone: Logger events
(warnings and errors by default), crash and supervisor reports, telemetry, and
VM and process samples (mailbox lengths and shapes, never message values).
Physical iPhones aren't supported (their node isn't on loopback). Use it to
troubleshoot and to check that a change behaves as intended.

- Install the CLI once: `mix escript.install hex insider_lab`, then put Mix's
  escripts directory (`~/.mix/escripts`) on `PATH`.
- Deploy a dev build (`mix mob.deploy`). On Android, run
  `mix mob.connect --no-iex` so the node is reachable (plain `mix mob.connect`
  opens IEx and blocks your shell). Then `mix mob.insider` prints the node,
  the cookie file and the commands to use; `mix mob.insider <operation> [args]`
  runs `insider-lab live <operation>` against the app's node.
- Loop: `start`, `mark`, act (tap through the app, call code),
  `digest --since-mark`, `stop`. Read the digest before guessing.
- The app needs no dependency or config: mob_dev marks dev builds as
  development and release builds as production. Dev builds only: builds
  deployed with `mix mob.deploy` can be observed; `mix mob.release` builds are
  refused. Dev builds disclose rich data and assume no real personal data;
  otherwise add `{:insider, "~> 0.1", only: :dev}` (so Mix knows the app) and,
  in `config/config.exs`,
  `if config_env() == :dev, do: config(:insider, :live_disclosure, :strict)`
  (dev-only, or Mix warns in test and prod, where the dependency is absent).
- Report Insider bugs with `insider-lab live report`.
