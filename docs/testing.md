# Testing and linting

| What | Where | Needs |
|---|---|---|
| Web API tests | `test/` | Postgres |
| Mobile app tests | `mobile/lunchquest/test/` | Nothing: no device, API or database |
| Android's own Kotlin tests | `mobile/lunchquest/android/app/src/` | A first `--native` build; an emulator for the UI tests |
| API smoke test | `test_server.sh` | Postgres, running local API, HTTPie |
| Mobile end-to-end test | `mobile/lunchquest/e2e/` | Postgres, running local API, a simulator or emulator |
| Lint, format, dependency audit | both projects | Nothing |

There is no CI: run these before you push. For production, see the [smoke test in the runbook](production.md#5-smoke-test-production).

## Where to look things up

The tests are the reference: unlike these docs, they fail when they are wrong.

| Question | Test |
|---|---|
| Which endpoints exist, and which need a token? | [`api_contract_test.exs`](../test/lunchbox_api_web/api_contract_test.exs) |
| Sign-in rules: how long, how often, what is stored? | [`account_controller_test.exs`](../test/lunchbox_api_web/controllers/account_controller_test.exs) |
| What does production need to start, and how is it secured? | [`prod_config_test.exs`](../test/lunchbox_api/prod_config_test.exs) |
| Are the migrations safe to undo? | [`release_test.exs`](../test/lunchbox_api/release_test.exs) |
| Which app settings must match across iOS, Android and the server? | [`build_settings_test.exs`](../mobile/lunchquest/test/lunchquest/build_settings_test.exs) |
| What does the app say when something goes wrong? | [`api_test.exs`](../mobile/lunchquest/test/lunchquest/api_test.exs) |
| How do XP, quests, streaks and badges work? | [`progress_test.exs`](../mobile/lunchquest/test/lunchquest/progress_test.exs) |
| Do the architecture document and decisions match the code? | [`architecture_docs_test.exs`](../test/lunchbox_api/architecture_docs_test.exs) |
| What happens when the app's own SQLite database is damaged? | [`repo_test.exs`](../mobile/lunchquest/test/lunchquest/repo_test.exs) |
| What works on a real device? | [`account_flow.exs`](../mobile/lunchquest/e2e/account_flow.exs) |

`api_contract_test.exs` also checks the docs: endpoints and linked files must exist, and the runbook must list every production setting.

How it is all built: [architecture](../arc42-architecture.md). Why: [decisions](adr/README.md).

## 1. Start Postgres

```bash
devbox services up -b        # start in the background
devbox services ls           # wait for "Running" and "Ready"
devbox services stop         # when you're done
```

It is `up -b`: `devbox services start` starts the services too, but has no `-b`.

First time only: `mix deps.get`, in the repo root and in `mobile/lunchquest`.

## 2. Web API tests

In the repo root:

```bash
devbox run test                                                         # everything
mix test                                                                # same, inside `devbox shell`
mix test test/lunchbox_api_web/controllers/account_controller_test.exs  # one file, add :LINE for one test
mix test --failed                                                       # only what failed last time
mix test --cover                                                        # with coverage
```

- `mix test` creates and migrates the `lunchbox_api_test` database by itself. Your dev data isn't touched.
- No mail is sent: tests catch it in memory.
- Changed `BASIC_AUTH_*`? Run `MIX_ENV=test mix compile --force` first: they are read when compiling.
- `prod_config_test.exs` checks the production database certificate and mail settings, without connecting.
- `release_test.exs` really rolls back and reruns the account migrations, inside a transaction, so nothing stays changed.
- `--cover` fails below the threshold in `mix.exs` (95%), in the app too. `ignore_modules` there says what isn't measured, and why.

## 3. Mobile app tests

```bash
cd mobile/lunchquest
mix test            # add --cover for coverage
```

Warnings that `mob_nif` can't be loaded are normal: that part only exists on a device.

After changing `android/`, such as `targetSdk` or a library, also run its Kotlin tests:

```bash
cd mobile/lunchquest/android
./gradlew testDebugUnitTest            # no device
./gradlew connectedDebugAndroidTest    # on a running emulator. Best with the Android version of `targetSdk`
```

### After updating Mob

Host tests don't run Mob's native code. After a new `mob` or `mob_dev`:

1. Read what changed in `deps/mob/CHANGELOG.md` and `deps/mob_dev/CHANGELOG.md`. Changes to the Android template don't reach this app by themselves.
2. Build with `--native` and run the [end-to-end test](#7-mobile-end-to-end-test) on both platforms, and the Kotlin tests above.
3. Commit the files the build regenerates in `android/app/src/main/java/io/mob/`. Not `android/build/reports/`.

## 4. Lint, format and audit

| Check | Web API (repo root) | Mobile app (`mobile/lunchquest`) |
|---|---|---|
| Formatting | `mix format --check-formatted` | `mix format --check-formatted` |
| Fix formatting | `mix format` | `mix format` |
| Compiler warnings | `MIX_ENV=test mix compile --force --warnings-as-errors` | `MIX_ENV=test mix compile --force --warnings-as-errors` |
| Credo | see below | `mix credo --strict` |
| Vulnerable or retired packages | `mix hex.audit` | `mix hex.audit` |

Credo is only installed in the mobile app. Run from there, it can check the API too:

```bash
cd mobile/lunchquest
mix credo --strict                          # the app
mix credo suggest --working-dir ../..       # the API
mix credo explain lib/lunchquest/api.ex:42  # why is this line reported?
```

- Exit code 0 means nothing found.
- The app also uses the ExSlop checks and must stay at "found no issues". Its rules are in `.credo.exs`.
- The API must stay at "found no issues" too.

## 5. Everything without a device

From the repo root, with Postgres running. It stops at the first failure:

```bash
(
  set -e
  mix format --check-formatted
  MIX_ENV=test mix compile --warnings-as-errors
  mix test --cover
  mix hex.audit
  cd mobile/lunchquest
  mix format --check-formatted
  mix test --cover
  mix credo --strict
  mix credo suggest --working-dir ../..
  mix hex.audit
) && echo "ALL GOOD"
```

## 6. API smoke test

Checks a running server from the outside: home page, sign-in with an emailed code, foods and time. It deletes its test account at the end. It uses the newest code in the dev mailbox, so don't run it during the end-to-end test. Read its output: a ⚠️ doesn't change the exit code.

```bash
mix ecto.migrate && mix phx.server     # terminal 1
bash test_server.sh                    # terminal 2, from the repo root. Needs `brew install httpie`
```

## 7. Mobile end-to-end test

`e2e/account_flow.exs` drives the real app on a device against the local API: signing in by link and by code, foods, reopening the app, signing out and deleting the account. It also damages and deletes the app's own SQLite file, to see that the app goes on. Its steps read as a list of what users can rely on.

On a simulator, it answers iOS's "Open in Lunchquest?" in advance. It reads the codes from the dev mailbox and removes its account again, unless it fails halfway.

```bash
# repo root, terminal 1
mix ecto.migrate && mix phx.server

# mobile/lunchquest, terminal 2, with a simulator or emulator running
mix mob.deploy --android && mix run --no-start e2e/account_flow.exs android
mix mob.deploy --ios     && mix run --no-start e2e/account_flow.exs ios
```

Is a simulator already holding a production build you want to keep? Test on a second one, so yours keeps its build and sign-in:

```bash
xcrun simctl create "Lunchquest E2E" "iPhone 17" && xcrun simctl boot "Lunchquest E2E"
mix mob.devices                                         # shows its id
mix mob.deploy --native --device <id>
mix run --no-start e2e/account_flow.exs ios <id>
xcrun simctl shutdown "Lunchquest E2E" && xcrun simctl delete "Lunchquest E2E"
```

All simulators share one folder for the app's Elixir code (`~/.mob/runtime/ios-sim`), so your own simulator would run the local build at its next start. Before the commands above, give the test its own folder:

```bash
export MOB_SIM_RUNTIME_DIR=$(mktemp -d)
export SIMCTL_CHILD_MOB_SIM_RUNTIME_DIR=$MOB_SIM_RUNTIME_DIR     # for when the test reopens the app
```

Starting devices, and the first `--native` build, are in the [app's README](../mobile/lunchquest/README.md#test-against-the-local-api).

Each step prints `ok`. On a failure it prints `FAIL` with the step and what the app was showing, and exits with 1.

| Message | Do this |
|---|---|
| `the app points at https://...` | That build uses production, where the test refuses to run. Deploy again without `LUNCHBOX_API_URL` |
| `sign out in the app first` | Sign out under Quests, or your own session would be used |
| `Startup Error`, `port ... is already in use`, in the app | Another copy of the app is running on that simulator, such as one with an old app ID. Close it |
| `no running app found` | Start the device and deploy |
| `can't read .../dev/mailbox` | Start the local API. Changed `BASIC_AUTH_*`? Set the same values here |
| `The lunchbox server answered 500` | Open <http://localhost:4000> for the reason. Often "You must restart your server", after `mix.lock` or config changed |

To add a check, add a `step` in `run/2`. `tap` presses a button by its `on_tap` tag, `type` fills a field, and `until` waits up to 8 seconds for something to become true.

### Not covered automatically

- Typing on the real keyboard, layout and looks: the script sends events straight to the app. Look at the screens yourself after changing them.
- Sessions revoked from elsewhere: only in the unit tests.
- The web page behind the emailed link, and a link that starts a closed app. Try both by hand:
  ```bash
  xcrun simctl openurl booted 'http://localhost:4000/sign-in#ABCD-2345'     # the page, with a made-up code
  xcrun simctl openurl booted 'lunchquest://sign-in#ABCD-2345'              # straight into the app
  adb shell am start -a android.intent.action.VIEW -d "'lunchquest://sign-in#ABCD-2345'"
  ```
- Physical phones, store builds, and the app against production. That includes https on Android, which needs the bundled certificates to load at startup.
