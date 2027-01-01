# Lunchquest

iOS + Android app for the Lunchbox API, built with [Mob](https://hexdocs.pm/mob). Pack foods, eat them, earn XP, keep a streak.

Foods live in the API (`/api/v1/foods`) and are private to the signed-in user. XP, streak, quests and badges live on the phone, per user. The login token is kept in the iOS Keychain or Android Keystore-backed storage.

## Signing in

No passwords, and no separate sign-up:

1. You enter your email. The app makes up a secret, stores it on the phone and sends only its hash.
2. The API emails a link and a code. Both work once, for 5 minutes, and only together with that secret, so only on this phone.
3. The link opens a web page whose button opens the app (`lunchquest://sign-in#CODE`). Reading the email on another device? Type the code instead.

"Send another email" keeps the secret, so the first email still works too. "Sign out on all devices", under Quests, is for a lost phone. The server signs you out after 3 days.

The `lunchquest://` scheme is set in `mob.exs`. After changing it, build with `--native`.

## Run

`devbox shell`, in the repo root, brings Elixir 1.20.5, Zig 0.17.0, Java 21 and `adb`. Install yourself: Xcode 26+, and the Android SDK with platform 37.1, NDK 27.2.12479018 and the emulator. `mix mob.doctor` checks.

In that shell, before building for iOS, or it picks up Nix's `xcrun`:

```bash
unset DEVELOPER_DIR SDKROOT
export PATH=/usr/bin:$PATH
```

### Test against the local API

1. Start the API, in the repo root:
   ```bash
   devbox services up -b && mix ecto.migrate && mix phx.server
   ```
2. Start a simulator, an emulator or both:
   ```bash
   xcrun simctl list devices available            # pick an iPhone
   xcrun simctl boot "iPhone 17"
   open /Applications/Xcode.app/Contents/Applications/DeviceHub.app     # its window, from Xcode 27. Before that: open -a Simulator

   $ANDROID_HOME/emulator/emulator -list-avds
   $ANDROID_HOME/emulator/emulator -avd Pixel_9_Pro_API_35 &
   ```
   An Android 17 emulator that never finishes booting: older `avdmanager`s write `target=android-0` to `~/.android/avd/<name>.ini`, which turns hardware acceleration off. Change it to `target=android-37`.
3. Build and start the app, in `mobile/lunchquest`:
   ```bash
   mix deps.get && mix mob.install && mix mob.doctor   # first time
   mix mob.deploy --native --all-devices               # first time, and after changing plugins, native code or the Mob version
   mix mob.deploy --all-devices                        # after Elixir changes
   ```
4. Android 17 or later only: let the app reach the local API, or every request times out. Once per device; uninstalling the app undoes it.
   ```bash
   adb shell pm grant com.lunchquest.app android.permission.ACCESS_LOCAL_NETWORK   # several devices: adb -s <id> shell …
   ```
5. Enter any email in the app. No mail is sent in dev: type the code from <http://localhost:4000/dev/mailbox> (`BASIC_AUTH_USERNAME` / `BASIC_AUTH_PASSWORD`).

`mix test` runs the app's tests without a device. End-to-end test and linting: see [Testing and linting](../../docs/testing.md).

### Test against production

Same as above without step 1, but build with the production address:

```bash
LUNCHBOX_API_URL=https://yellow-grubby-xenopus.gigalixirapp.com mix mob.deploy --native --all-devices
```

Then check, in the app:

1. Enter your email. "Can't reach the lunchbox server." means no connection.
2. A wrong code shows "Code is wrong or has expired." The one from the email signs you in. On a simulator, type it: the link only works on the device that asked.
3. Pack a food and eat it.
4. Close and reopen the app: you are still signed in.
5. Sign out on all devices, then sign in again.

To be sure the app used production, look for its requests there:

```bash
/opt/homebrew/bin/gigalixir logs -a yellow-grubby-xenopus -t -n 100 | grep -E 'POST|GET|DELETE'
```

- **These are real accounts.** "Delete account" deletes yours in production.
- The address is fixed when you build. The next `mix mob.deploy` without `LUNCHBOX_API_URL` points the app back at your local API, and you have to sign in again.
- This is a development build for simulators, not one for the App Store or Play Store.

Stop everything:

```bash
xcrun simctl shutdown "iPhone 17"
$ANDROID_HOME/platform-tools/adb emu kill
```

## App ID

`com.lunchquest.app` on iOS and Android. It can't change once the app is published. On Android it is also the Kotlin package and part of the function names in `beam_jni.c`: change them together, or the app crashes at start.

Publishing steps: `deps/mob/guides/publishing.md`.

## Configuration (read at build time)

| Variable | Default |
|---|---|
| `LUNCHBOX_API_URL` | iOS `http://127.0.0.1:4000`, Android `http://10.0.2.2:4000` |

A physical phone needs `LUNCHBOX_API_URL=http://<Mac LAN IP>:4000`, and on Android 17 or later the permission from step 4 above.

Only debug builds declare `ACCESS_LOCAL_NETWORK` (`android/app/src/debug/AndroidManifest.xml`). Production is a public address and doesn't need it.

This value ships inside the app: never put a secret in `config/runtime.exs`.

Published apps need an `https://` URL. Plain http only works for local addresses. The app insists on post-quantum key exchange (TLS 1.3, X25519MLKEM768) and won't connect without it; `*.gigalixirapp.com` supports it. Check a custom domain first (needs OpenSSL 3.5+, not macOS's `/usr/bin/openssl`):

```bash
openssl s_client -groups X25519MLKEM768 -connect your.domain:443 </dev/null
```
