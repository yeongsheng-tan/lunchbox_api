# Lunchquest

iOS + Android app for the Lunchbox API, built with [Mob](https://hexdocs.pm/mob). Pack foods, eat them, earn XP, keep a streak.

Foods live in the API (`/api/v1/foods`) and are private to the signed-in user. XP, streak, quests and badges live on the phone, per user. The login token is kept in the iOS Keychain or Android Keystore-backed storage.

## Run

Needs Zig 0.17.0, Java 17, Android NDK 27.2.12479018, Xcode 26+ (`mix mob.doctor` checks).

```bash
# repo root: start the API
devbox services up -b && mix ecto.migrate && mix phx.server

# mobile/lunchquest, with a simulator and/or emulator running
mix deps.get && mix mob.install && mix mob.doctor
mix mob.deploy --native --all-devices   # first time
mix mob.deploy --all-devices            # after Elixir changes
mix test
```

Sign-up and password reset codes arrive by email. In dev, read them at <http://localhost:4000/dev/mailbox> (`BASIC_AUTH_USERNAME` / `BASIC_AUTH_PASSWORD`).

In the repo's devbox shell, first run `unset DEVELOPER_DIR SDKROOT` and `export PATH=/usr/bin:$PATH`, or the iOS build picks up Nix's `xcrun`.

## Configuration (read at build time)

| Variable | Default |
|---|---|
| `LUNCHBOX_API_URL` | iOS `http://127.0.0.1:4000`, Android `http://10.0.2.2:4000` |

A physical phone needs `LUNCHBOX_API_URL=http://<Mac LAN IP>:4000`.

This value ships inside the app: never put a secret in `config/runtime.exs`.

Published apps need an `https://` URL. Plain http only works for local addresses. The app insists on post-quantum key exchange (TLS 1.3, X25519MLKEM768) and won't connect without it; `*.gigalixirapp.com` supports it. Check a custom domain first (needs OpenSSL 3.5+, not macOS's `/usr/bin/openssl`):

```bash
openssl s_client -groups X25519MLKEM768 -connect your.domain:443 </dev/null
```
