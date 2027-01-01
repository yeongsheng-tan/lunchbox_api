# LunchboxAPI: a Phoenix REST API on PostgreSQL

How it is built, with diagrams: [architecture](arc42-architecture.md). Why: [decisions](docs/adr/README.md). What is true today: [the tests](docs/testing.md#where-to-look-things-up).

The iOS and Android app, Lunchquest, is in [`mobile/lunchquest`](mobile/lunchquest/README.md).

##### Running it locally, on PostgreSQL
With [devbox](https://www.jetify.com/devbox):
```
devbox services up -b                     # PostgreSQL, in the background
devbox run test
devbox run -- mix ecto.setup              # first time only
devbox run dev                            # http://localhost:4000
devbox services stop
```
To call the API by hand, use the [HTTPie examples](#running-and-interacting-with-local-instance-of-lunchbox_api-phoenix-app-with-local-clustered-cockroachdb) below: they work on PostgreSQL too.

---

> **⚠️ Kept for history:** everything runs on PostgreSQL now. The CockroachDB steps below haven't been tried since accounts were added.

##### Setting up local dev env with 3x nodes of CockroachDB clustered.
  * Spin up 3 nodes of cockroachdb 2.1 and link them up as a singular cluster:
  ```
  > cockroach start --insecure --listen-addr=localhost --background
  
  > cockroach start \
            --insecure \
            --store=node2 \
            --listen-addr=localhost:26258 \
            --http-addr=localhost:8081 \
            --join=localhost:26257 \
            --background
            
  > cockroach start \
            --insecure \
            --store=node3 \
            --listen-addr=localhost:26259 \
            --http-addr=localhost:8082 \
            --join=localhost:26257 \
            --background
  ```
  * Test you can connect to either one of the cockroachdb node:
  ```
  > cockroach sql --insecure --host=localhost:26257
  ```
  * Verify [CockroachDB Admin UI](https://www.cockroachlabs.com/docs/stable/admin-ui-overview-dashboard.html) is reachable and check monitoring status of your cockroachdb cluster at `http://localhost:8080`.
 ---
##### Setting up local dev/test elixir-phoenix env with postgrex-cdb and ecto_replay_sandbox (used in testing) connecting to local clustered CockroachDB.
  * Update local hex with `mix local.hex --force`.
  * Install dependencies with `mix deps.get`.
  * Change `config/dev.exs` and `config/test.exs` to have `Repo` `username` as `root` and no `password` and include `port` pointing to 1 instance of running CockroachDB node:
  ```
  config :lunchbox_api, LunchboxApi.Repo,
    username: "root",
    password: "",
    database: "lunchbox_api_dev",
    hostname: "localhost",
    port:      26257,
    pool_size: 10
  ```
  * All tests, linting and end-to-end checks: see [Testing and linting](docs/testing.md).
  * Create and migrate your database with `mix ecto.setup`.
  * Run `mix ecto.migrate`.
  * Run tests.
  ```
  BASIC_AUTH_USERNAME=specialUserName BASIC_AUTH_PASSWORD=superSecretPassword mix test
  ```
---
##### Running and interacting with local instance of lunchbox_api phoenix app with local clustered CockroachDB.
  * Start lunchbox_api phoenix app with:
  ```
  BASIC_AUTH_USERNAME=specialUserName BASIC_AUTH_PASSWORD=superSecretPassword mix phx.server
  ```
  * Test the API with [HTTPie](https://httpie.io/cli) (`brew install httpie`). There are no passwords: you sign in with a code sent by email. It only works together with a secret that stays on the device asking for it, so make one up first and send its hash:
  ```
  VERIFIER=$(openssl rand -hex 32)
  CHALLENGE=$(printf %s "$VERIFIER" | openssl dgst -sha256 -binary | openssl base64 | tr '+/' '-_' | tr -d '=')
  http POST :4000/api/v1/login 'login[email]=you@example.com' "login[challenge]=$CHALLENGE"
  ```
  * Nothing is really sent in dev: read the code at [`http://localhost:4000/dev/mailbox`](http://localhost:4000/dev/mailbox) (log in with `BASIC_AUTH_USERNAME` and `BASIC_AUTH_PASSWORD`). Within 5 minutes, trade it for a token. A new email address gets its account here:
  ```
  http POST :4000/api/v1/session 'login[code]=ABCD-2345' "login[verifier]=$VERIFIER"
  ```
  * `GET` your foods and expect `{"data":[]}`:
  ```
  http -A bearer -a <token> :4000/api/v1/foods
  ```
  * `POST` to create a food record:
  ```
  http -A bearer -a <token> POST :4000/api/v1/foods 'food[name]=coffee' 'food[status]=roasted'
  ```
  * Sign out here, or on all devices:
  ```
  http -A bearer -a <token> DELETE :4000/api/v1/session
  http -A bearer -a <token> DELETE :4000/api/v1/sessions
  ```

  > **⚠️ Deprecated, kept for history.** The API no longer accepts `BASIC_AUTH`; it only protects the dev dashboard and mailbox.
  >
  >   * ~~Hit lunchbox_api REST endpoint at `http://localhost:4000/api/v1/foods` from your browser. You will be prompted for `BASIC_AUTH`.~~
  >   * ~~Login using `BASIC_AUTH_USERNAME` and `BASIC_AUTH_PASSWORD` used to start phoenix server.~~
  >   * ~~Use [Insomnia](https://insomnia.rest/) to test above `GET` query supplying `BASIC_AUTH` details as above.~~

  * [`http://localhost:4000`](http://localhost:4000) shows a welcome page. Which endpoints exist, and which need a token, is in [`api_contract_test.exs`](test/lunchbox_api_web/api_contract_test.exs).

  > **⚠️ Deprecated, kept for history.** The home page no longer shows foods.
  >
  >   * Visit [`http://localhost:4000`](http://localhost:4000) from your browser. Route for root of web app is connected to same api `GET` route of `/api/v1/foods` and you should thus see response of JSON payload as (given above `POST` succeeded):
  >   ```
  >   {
  >     "data": [
  >         {
  >           "id": 430696076795871233,
  >           "name": "coffee",
  >           "status": "roasted"
  >         }
  >     ]
  >   }
  >   ```

---  
##### Setup and configure Gigalixir account-app and deploy elixir releases OTP release to Gigalixir and run lunchbox_api against PostgreSQL.
  * Gigalixir builds the OTP release itself when you push. To check first that it builds:
  ```
  MIX_ENV=prod mix release
  ```
  * Create gigalixir app `APP_NAME=$(gigalixir create)`
  * Verify app created in gigalixir `gigalixir apps` and expect something similar as:
  ```
  [
    {
      "cloud": "gcp",
      "region": "v2018-us-central1",
      "replicas": 1,
      "size": 0.3,
      "stack": "gigalixir-14",
      "unique_name": "blue-glistening-xenopus"
    }
  ]
  ```
  * Check config `gigalixir config`
  ```
  {}
  ```
  * Create free-tier PostgreSQL DB in gigalixir `gigalixir pg:create --free`
  * Gigalixir sets `DATABASE_URL` by itself; `config/runtime.exs` reads it
  ```
  {
    "DATABASE_URL": "ecto://<user>:<password>@<host>:5432/<database>"
  }
  ```
  * The app only connects to a database whose certificate is signed by Gigalixir's CA (`priv/cert/gigalixir_ca.pem`) and carries the name in `DATABASE_SSL_HOST`. That is the `host` shown by `gigalixir pg`:
  ```
  gigalixir config:set --no-restart DATABASE_SSL_HOST=us-central1-free-tier-<name>.db.gigalixir.net
  ```
  Leave `?ssl=...` out of `DATABASE_URL`: it overrides these checks.
  * Set up mail for sign-in links and codes. Gigalixir has no mail service, but any provider with SMTP on port 587 (STARTTLS) works. [Brevo](https://www.brevo.com/free-smtp-server/) is free for 300 mails a day and needs no domain of your own. **The app won't start without these**:
  ```
  gigalixir config:set --no-restart SMTP_HOST=smtp-relay.brevo.com SMTP_USERNAME='<SMTP login>' SMTP_PASSWORD='<SMTP key>' MAIL_FROM='<verified sender>'
  ```

  > **⚠️ Deprecated, kept for history.** Production no longer uses `BASIC_AUTH`; every user has their own account.
  >
  > ~~Add gigalixir env config to store BASIC AUTH credentials:~~
  > ```
  > gigalixir config:set BASIC_AUTH_USERNAME=”specialPowerUserName”
  > gigalixir config:set BASIC_AUTH_PASSWORD=”<password>”
  > gigalixir config
  > {
  >   "BASIC_AUTH_PASSWORD": "<password>",
  >   "BASIC_AUTH_USERNAME": "specialPowerUserName",
  >   "DATABASE_URL": "ecto://<user>:<password>@<host>:5432/<database>"
  > }
  > ```

  * Add your ssh key to gigalixir for ssh command access (needed by `ps:migrate`). Only possible in the [console](https://console.gigalixir.com): paste the contents of `~/.ssh/id_ed25519.pub`
  * Git commit and deploy to Gigalixir (assuming you've signed up to gigalixir and created an app instance along with your PostgreSQL free-tier DB):
  ```
  git push gigalixir main
  ```
  * Run ecto migrations in Gigalixir (ensure you've a valid account and used the Gigalixir-CLI to perform login):
  ```
  gigalixir ps:migrate
  ```
  * Problems with the database certificate, mail, SSH keys or the CLI, signing in by hand, and smoke tests: see the [production runbook](docs/production.md).
  * Test your app using [HTTPie](https://httpie.io/cli):
    * `GET`
    ```
    > https -b -A bearer -a <token> blue-glistening-xenopus.gigalixirapp.com/api/v1/foods
    {"data":[]}
    ```
    * `POST`
    ```
    > https -A bearer -a <token> POST blue-glistening-xenopus.gigalixirapp.com/api/v1/foods 'food[name]=cheese' 'food[status]=really old and getting stinky'
    HTTP/2 201
    server: nginx/1.15.8
    date: Sat, 02 Mar 2019 12:50:25 GMT
    content-type: application/json; charset=utf-8
    content-length: 74
    cache-control: max-age=0, private, must-revalidate
    location: /api/v1/foods/1
    x-request-id: 8f39541ccb761c422d1c19ee51f492f1
    via: 1.1 google
    alt-svc: clear
    
    {"data":{"id":1,"name":"cheese","status":"really old and getting stinky"}}
    ```
    * `GET`
    ```
    > https -b -A bearer -a <token> blue-glistening-xenopus.gigalixirapp.com/api/v1/foods
    {"data":[{"id":1,"name":"cheese","status":"really old and getting stinky"}]}
    ```

Ready to run in production? Please [check our deployment guides](https://hexdocs.pm/phoenix/deployment.html).

### Learn more
  * CockroachDB: https://www.cockroachlabs.com/
  * Postgrex-CDB hex package: https://hexdocs.pm/postgrex_cdb/readme.html
  * EctoReplaySandbox hex package (used in testing): https://hexdocs.pm/ecto_replay_sandbox/readme.html
  * Gigalixir: https://gigalixir.com/
  * Gigalixir with elixir releases: https://www.gigalixir.com/docs/getting-started-guide/phoenix-releases-deploy
  * Migrate Gigalixir app from distillery to elixir releases: https://www.gigalixir.com/docs/modify-app/releases#specify-buildpacks-optional
  * Official Phoenix: http://www.phoenixframework.org/
  * Guides: https://hexdocs.pm/phoenix/overview.html
  * Docs: https://hexdocs.pm/phoenix
  * Mailing list: http://groups.google.com/group/phoenix-talk
  * Source: https://github.com/phoenixframework/phoenix
