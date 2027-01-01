# Production runbook: Gigalixir, Postgres TLS, Brevo mail, smoke tests

How `yellow-grubby-xenopus` was set up on 2026-12-29, the problems on the way, and how to test it. Commands are for zsh, from the repo root.

```bash
export GIGALIXIR_APP=yellow-grubby-xenopus             # default app for every gigalixir command
URL=https://$GIGALIXIR_APP.gigalixirapp.com
alias gigalixir=/opt/homebrew/bin/gigalixir            # see "Old CLI" below
```

Never put passwords, SMTP keys, codes or tokens in this repo, a chat or your shell history. `read -rs` below keeps them out.

## 1. Settings

| Variable | Value |
|---|---|
| `DATABASE_URL` | Set by Gigalixir. Must not contain `?ssl=...`, which overrides the checks in section 2 |
| `SECRET_KEY_BASE` | Long random secret (`mix phx.gen.secret`). Changing it only breaks codes that were just emailed, not sessions |
| `PORT` | The port to listen on. Default: 4000 |
| `DATABASE_SSL_HOST` | The database's `*.db.gigalixir.net` name (section 2) |
| `SMTP_HOST` | `smtp-relay.brevo.com` |
| `SMTP_USERNAME` | Brevo's SMTP login, `...@smtp-brevo.com` |
| `SMTP_PASSWORD` | Brevo SMTP key, `xsmtpsib-...` |
| `MAIL_FROM` | A sender verified in Brevo |
| `PUBLIC_HOST` | Optional. The host emailed sign-in links point to. Default: `yellow-grubby-xenopus.gigalixirapp.com` |

Without `DATABASE_SSL_HOST`, the `SMTP_*` settings and `MAIL_FROM`, the app refuses to start. `DATABASE_URL` and `SECRET_KEY_BASE` are not checked: without them the app starts, but signing in fails. `config:set` restarts the app unless you add `--no-restart`. Values can't be read back.

## 2. Postgres certificate and TLS

**Before:** `ssl_opts: [verify: :verify_none]` encrypted the connection but accepted any server, so somebody on the network could pose as the database.

**Now:** the certificate must be signed by Gigalixir's own CA and carry the expected name. A normal public-CA check can't work, because Gigalixir signs these certificates itself and sends its CA along:

```
O=Gigalixir, CN=us-central1-free-tier-<name>.db.gigalixir.net
└─ signed by O=Gigalixir, CN=Gigalixir CA   (valid until 2057-11-16)
```

### Set it up

1. Find the database's name. It needs no authenticator code:
   ```bash
   gigalixir pg          # "host"
   gigalixir config:set --no-restart DATABASE_SSL_HOST=<host>
   ```
2. The CA is in `priv/cert/gigalixir_ca.pem`. This is how it was fetched (needs OpenSSL 3+, not macOS's own):
   ```bash
   OPENSSL="$(brew --prefix openssl)/bin/openssl"; H=<host>
   $OPENSSL s_client -starttls postgres -connect $H:5432 -showcerts </dev/null 2>/dev/null |
     awk '/BEGIN CERT/{n++} n==2{print} n==2&&/END CERT/{exit}' > priv/cert/gigalixir_ca.pem
   ```
3. Check the server against it. Expect `Verification: OK` and `Verified peername`:
   ```bash
   $OPENSSL s_client -starttls postgres -connect $H:5432 -verify_hostname $H \
     -CAfile priv/cert/gigalixir_ca.pem -verify_return_error </dev/null 2>/dev/null | grep Verif
   $OPENSSL x509 -in priv/cert/gigalixir_ca.pem -noout -fingerprint -sha256
   ```

### ⚠️ Still open: is the CA genuine?

Gigalixir doesn't publish it, so it was taken from their servers. It was the same on all four hostnames tried, but all from one network. Ask support@gigalixir.com to confirm this SHA-256 fingerprint:

```
F7:69:FF:91:7C:BA:80:50:34:20:BE:49:49:C4:2D:85:C5:8B:70:27:BA:F4:D5:AA:B0:D7:C4:8B:5C:C3:CE:11
```

### What was tested

| Test | Result |
|---|---|
| Free-tier server, pinned CA, name from its certificate | connects |
| Same server, older name `postgres-free-tier-v2020.gigalixir.com` | refused, name mismatch |
| Same server, public CAs only | refused, unknown CA |
| Production database, pinned CA, its own name | connects |
| `test/lunchbox_api/prod_config_test.exs` | fails if the check is turned off or the CA file changes |

### Workarounds

- **`DATABASE_URL` can't be read.** It is masked, and `gigalixir pg --reveal` needs an authenticator code. `DATABASE_SSL_HOST` avoids having to: `DATABASE_URL` may use an older name for the same server, since only the certificate's name is checked.
- **After moving to another database**, update `DATABASE_SSL_HOST` too.

## 3. Brevo mail

Gigalixir has no mail service. [Brevo](https://www.brevo.com/free-smtp-server/) is free for 300 mails a day and doesn't need a domain. The app uses port 587 with STARTTLS and checks the certificate (`config/runtime.exs`).

1. Sign up at Brevo and verify a sender address. That address is `MAIL_FROM`.
2. On the SMTP settings page, note the **Login** and generate a key: variant *Standard*. It is shown only once.
3. **Settings > Security > [Authorized IPs](https://app.brevo.com/security/authorised_ips): deactivate blocking for SMTP keys.** Otherwise Brevo refuses the server. Gigalixir's outgoing address isn't fixed, so allowing single addresses isn't reliable. The key is then the only protection: keep it secret.
4. Test the login, which sends no mail:
   ```bash
   read -r "LOGIN?SMTP login: "; read -rs "KEY?SMTP key: "; echo
   curl -sv --max-time 20 --ssl-reqd smtp://smtp-relay.brevo.com:587 --user "$LOGIN:$KEY" 2>&1 | grep -E '^< (235|5)'
   ```
   | Answer | Meaning |
   |---|---|
   | `235` | Accepted (ignore a `502` after it, that is curl's `HELP`) |
   | `525 Unauthorized IP address` | Step 3 is missing |
   | `535` | Wrong login or key |
5. Save it:
   ```bash
   gigalixir config:set SMTP_HOST=smtp-relay.brevo.com SMTP_USERNAME="$LOGIN" SMTP_PASSWORD="$KEY" MAIL_FROM='<verified sender>'
   ```

Good to know:

- The key expires after 90 days without use. No sign-ins for that long means no mail.
- **To replace a key:** generate a new one, repeat steps 4 and 5, check that a sign-in mail arrives (section 5), then delete the old one.
- **Turn off click tracking** if links in the mail don't start with `https://yellow-grubby-xenopus.gigalixirapp.com/sign-in#`: Brevo then sends people through its own address.
- To save the 300 mails a day for existing users, the app sends at most 150 a day to addresses without an account.
- Without your own domain, Brevo changes the sender to `...@<number>.brevosend.com`. Mail may land in spam. Verify a domain in Brevo before real users sign up.

## 4. Deploy and migrate

```bash
git push origin main
git push gigalixir main
gigalixir ps                 # wait for "Healthy" and the new "sha"
gigalixir ps:migrate
```

Migrate as soon as the new version is healthy: until then, anything that needs a new table or column fails (`does not exist` in the logs).

**The release that shortens sessions from 60 to 3 days** needs no migration. As soon as it runs, everybody who signed in more than 3 days ago has to sign in again. More sign-ins also mean more mails: each costs one of the 300 a day.

**The release that removes passwords** (migration `20261230010000`):

- Until it has migrated, asking for a sign-in link answers 204 but sends nothing. Users who are signed in don't notice.
- It deletes all password hashes for good. Users, foods and sessions stay.
- Apps built before it can't sign in any more. Rebuild them with `--native`, which also teaches them to open the emailed link.
- To go back to the old version, roll back this migration too. Everybody then has to reset their password by email.

`ps:migrate` uses SSH. Add `~/.ssh/id_ed25519.pub` in the [console](https://console.gigalixir.com): the CLI can't add keys any more. Remove keys of computers you no longer have, since each one can open a shell in production.

**`Permission denied (publickey)` with the key in the console**, or `ssh-add` says `agent refused operation`: another program acts as your SSH agent. Go around it once:

```bash
gigalixir ps:migrate -o "-i $HOME/.ssh/id_ed25519 -o IdentitiesOnly=yes -o IdentityAgent=none"
```

or for good, in `~/.ssh/config`:

```
Host us-central1.gcp.ssh.gigalixir.com
  IdentityFile ~/.ssh/id_ed25519
  IdentitiesOnly yes
  IdentityAgent none
```

**Old CLI:** devbox ships 1.15.0, which comes first on the PATH and answers `Please upgrade the gigalixir CLI to 1.42.0 or later` for database commands. Use Homebrew's (`brew install gigalixir/brew/gigalixir`), as in the alias at the top.

## 5. Smoke test production

Needs [HTTPie](https://httpie.io/cli). `test_server.sh` is only for a local server: it reads the code from the dev mailbox.

1. **App, database and migrations.** 401 = all fine, 500 = database or migration problem:
   ```bash
   https --print=h -A bearer -a x $URL/api/v1/foods | head -1
   http --print=h http://$GIGALIXIR_APP.gigalixirapp.com/api/v1/foods | head -1     # 301 to https
   ```
2. **Mail and sign-in.** There are no passwords; a new address gets its account on the first sign-in. The code only works with the `VERIFIER` that was made up before asking:
   ```bash
   read -r "EMAIL?Email: "
   VERIFIER=$(openssl rand -hex 32)
   CHALLENGE=$(printf %s "$VERIFIER" | openssl dgst -sha256 -binary | openssl base64 | tr '+/' '-_' | tr -d '=')
   https --print=h POST $URL/api/v1/login "login[email]=$EMAIL" "login[challenge]=$CHALLENGE" | head -1     # 204
   read -r "CODE?Code from the email: "
   TOKEN=$(https -b POST $URL/api/v1/session "login[code]=$CODE" "login[verifier]=$VERIFIER" | jq -r .data.token)
   ```
   Also open the link in the email. The page should show the same code and an **Open Lunchquest** button.
3. **Foods:**
   ```bash
   https -A bearer -a "$TOKEN" POST $URL/api/v1/foods 'food[name]=coffee' 'food[status]=roasted'      # 201
   https -A bearer -a "$TOKEN" $URL/api/v1/foods                                                      # 200
   ```
4. **Sign out.** `/session` ends only this session, `/sessions` all of them, on every device:
   ```bash
   https -A bearer -a "$TOKEN" DELETE $URL/api/v1/session                                             # 204
   https --print=h -A bearer -a "$TOKEN" $URL/api/v1/foods | head -1                                  # 401
   ```
5. **The app against production:** see [Test against production](../mobile/lunchquest/README.md#test-against-production).

**No email?** 204 only means the request was accepted. Look for the send error, then ask for another code (at most 3 per 5 minutes; each lasts 5 minutes and allows 5 wrong tries):

```bash
gigalixir logs -t -n 200 | grep -E 'code failed|Mail limit'
```

`:auth_failed` = Brevo refused the login, for any of the reasons in section 3, step 4. No error = Brevo took the mail: check spam, then Brevo's own log.

### First run, 2026-12-29

Before passwords were removed.

| Step | Result |
|---|---|
| Deploy | Healthy, but 500 until migrated |
| Migrate | Refused over SSH; worked with the key in the console and the agent skipped |
| Register the first user (`id` 1) | 201, no email: `:auth_failed` |
| Brevo login test from a Mac | 525, IP blocking was on. 235 after turning it off |
| Reset code with the first SMTP settings | Still `:auth_failed`: the saved login or key was wrong |
| Reset code with the right login and key | Email arrived within a minute |
| Reset | 201 with a token |
| App on the iOS simulator against production | Connects, a wrong login is refused, foods can be added |

### Passwordless release, 2026-12-30

From the app on the iOS simulator: the email arrives, its link is unchanged and its code signs in. Foods can be added, eaten and removed, the app stays signed in after a restart, and signing out everywhere makes production refuse the old token.

### The app against production, 2027-01-01

Development builds on the iOS 27.3 simulator and the Android 17 emulator. On both: a bad email address is refused, a typed code signs in, a food can be added, eaten and removed, the app stays signed in after a restart, and signing out works. Android needed no `ACCESS_LOCAL_NETWORK`.

Not tested: tapping the emailed link, physical phones, App Store or Play Store builds.
