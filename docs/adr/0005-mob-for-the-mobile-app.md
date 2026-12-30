---
status: accepted
date: 2026-12-29
applies_to:
  - "mobile/lunchquest/**/*.ex"
  - "mobile/lunchquest/mob.exs"
---

# 5. Mob for the mobile app

## Context

The API needed an app for iOS and Android. The project's owner asked for it to be built with [Mob](https://hexdocs.pm/mob), which runs Elixir on the phone and draws with SwiftUI and Jetpack Compose.

## Decision

One Elixir code base for both platforms, in `mobile/lunchquest`. It is its own Mix project, and only talks to the server through the public API.

The app ID is `com.lunchquest.app`. Apple refuses the generated `com.example.*`, and once an app is published its ID can never change.

## Consequences

- ✅ One language for server and app, and screens can be tested without a device
- ✅ The app uses no private back door: whatever it can do, any API client can
- ❌ Mob is young and changes weekly. Look things up in the installed version (`deps/mob/guides`)
- ❌ What Mob lacks, such as passkeys, needs a native plugin of our own
- ❌ The server's address is fixed when building

## Checked by

- [`build_settings_test.exs`](../../mobile/lunchquest/test/lunchquest/build_settings_test.exs): app ID, link scheme and server address
- [`account_flow.exs`](../../mobile/lunchquest/e2e/account_flow.exs): the app on a real iOS or Android system
