# LunchboxAPI and Lunchquest: Architecture (arc42)

How the system is built. **Why** it is built this way is in the [decision records](docs/adr/README.md). Exact rules and numbers are in the tests: [which test answers what](docs/testing.md#where-to-look-things-up).

`mix test` compares this document with the code: database columns, processes, the app's modules, module names, endpoints and links. The arrows and the text are only as good as their last review, on 2027-01-01.

## 1. Introduction and Goals

### 1.1 Requirements Overview

- A REST API to manage foods: create, list, change, delete
- Every user has their own foods, and signs in without a password
- An app for iOS and Android, Lunchquest, that turns packing and eating them into a game

### 1.2 Quality Goals

| Priority | Quality Goal | Scenario |
|---|---|---|
| 1 | **Security** | Users only reach their own foods. A forwarded sign-in email or a stolen database signs nobody in |
| 2 | **Reliability** | While open, the app keeps showing the last foods, and says what's wrong, when the server can't be reached |
| 3 | **Maintainability** | A wrong statement about the system fails a test, instead of misleading somebody |
| 4 | **Testability** | Every rule can be tested without a phone, mail service or production |
| 5 | **Portability** | The mail provider changes by configuration, the app's server address by a rebuild |

### 1.3 Stakeholders

| Role | Expectations |
|---|---|
| Developer | Clear code, tests that tell the truth |
| Operator | Simple deployment, a runbook for problems |
| App user | Quick sign-in, private data, a game that doesn't nag |
| API client | A stable, tested interface |

## 2. Architecture Constraints

| Constraint | Consequence |
|---|---|
| Elixir on server and phone | [ADR 1](docs/adr/0001-phoenix-framework.md), [ADR 5](docs/adr/0005-mob-for-the-mobile-app.md) |
| Authentication must be quantum-safe | No JWTs with RSA or elliptic curves, no passkeys: [ADR 7](docs/adr/0007-quantum-safe-authentication.md) |
| Gigalixir, smallest size | One replica, 2 database connections |
| Brevo, free plan | 300 mails a day: [ADR 9](docs/adr/0009-mail-limits-in-memory.md) |
| Devbox | Same tools on every development machine |

## 3. System Scope and Context

```mermaid
flowchart LR
    user([User])
    subgraph phone [Phone]
        mail[Mail app and browser]
        app[Lunchquest app]
    end
    other[Other API clients<br/>such as HTTPie]
    api[LunchboxAPI<br/>on Gigalixir]
    db[(PostgreSQL<br/>on Gigalixir)]
    brevo[Brevo<br/>mail service]

    user --> app
    user --> mail
    app -->|"HTTPS, JSON<br/>TLS 1.3, post-quantum"| api
    other -->|HTTPS, JSON| api
    api -->|"TLS, pinned authority"| db
    api -->|"SMTP with STARTTLS"| brevo
    brevo -->|sign-in link and code| mail
    mail -->|"opens /sign-in"| api
    mail -->|"lunchquest://sign-in#CODE"| app
```

## 4. Solution Strategy

| Goal | Approach | Decision |
|---|---|---|
| Nobody else gets in | Emailed codes that only work with a secret on the phone | [ADR 6](docs/adr/0006-passwordless-sign-in-bound-to-the-phone.md) |
| Sessions can be ended | Random tokens, looked up in the database, for 3 days | [ADR 4](docs/adr/0004-per-user-accounts-with-opaque-tokens.md), [ADR 11](docs/adr/0011-sessions-end-after-three-days.md) |
| One code base for both phones | Mob: Elixir on the phone, native views | [ADR 5](docs/adr/0005-mob-for-the-mobile-app.md) |
| Fun without pressure | Game rules on the phone that never punish | [ADR 10](docs/adr/0010-progress-stays-on-the-phone.md) |
| Knowledge that doesn't go stale | Tests as the reference | [ADR 12](docs/adr/0012-tests-as-the-reference.md) |

## 5. Building Block View

### 5.1 Server

```mermaid
flowchart TB
    subgraph web [Web layer]
        router[Router]
        auth[UserAuth<br/>token to user]
        account[AccountController]
        food[FoodController]
        time[TimeController]
        page[SignInController<br/>page behind the link]
        fallback[FallbackController<br/>errors to JSON]
    end
    subgraph core [Business layer]
        accounts[Accounts]
        limiter[LoginLimiter]
        email[CodeEmail]
        lunchbox[Lunchbox]
    end
    mailer[Mailer] --> smtp[/SMTP/]
    repo[Repo] --> db[(PostgreSQL)]

    router --> page
    router -->|/| welcome[PageLive<br/>welcome page]
    router -->|"signing in: no token"| account
    router -->|"every other /api/v1 request"| auth
    auth --> account
    auth --> food
    auth --> time
    auth --> accounts
    account --> accounts
    food --> lunchbox
    account -.-> fallback
    food -.-> fallback
    auth -.-> fallback
    accounts --> limiter
    accounts --> email
    accounts --> mailer
    accounts --> repo
    lunchbox --> repo
```

| Module | Job |
|---|---|
| `LunchboxApi.Accounts` | Codes, sessions, deleting accounts |
| `LunchboxApi.Accounts.LoginLimiter` | Counts mails, in memory |
| `LunchboxApi.Accounts.CodeEmail` | Text of the sign-in email |
| `LunchboxApi.Lunchbox` | Foods. Finding, listing and creating take the user. Changing and deleting take a food, so always find it with `get_food(user, id)` first |
| `LunchboxApiWeb.UserAuth` | Turns a token into a user, or answers 401 |
| `LunchboxApiWeb.SignInController` | Passes the code from the link on to the app, without using it |
| `LunchboxApiWeb.FallbackController` | One place for error answers |
| `LunchboxApi.Release` | Migrations in production |

### 5.2 Data

```mermaid
erDiagram
    users ||--o{ user_tokens : "signed in with"
    users |o--o{ foods : owns
    users {
        int8 id PK
        varchar email UK "lower case"
        timestamp inserted_at
        timestamp updated_at
    }
    user_tokens {
        int8 id PK
        int8 user_id FK
        bytea token_hash UK "SHA-256"
        timestamp inserted_at "counts the 3 days"
    }
    foods {
        int8 id PK
        varchar name
        varchar status "free text, the app uses packed and eaten"
        timestamp inserted_at
        timestamp updated_at
        int8 user_id FK "empty for foods older than accounts"
    }
    login_codes {
        int8 id PK
        varchar email "may not have an account yet"
        varchar challenge "SHA-256 of the phone's secret"
        bytea code_hash "HMAC, keyed with the server's secret"
        int4 attempts
        timestamp inserted_at "counts the 5 minutes"
    }
```

Deleting a user deletes their tokens and foods. `login_codes` has no link to a user, because a new address has no account yet. Expired codes are removed when the next code is requested by anybody.

### 5.3 Processes on the server

```mermaid
flowchart TB
    sup[LunchboxApi.Supervisor<br/>one_for_one]
    sup --> repo[LunchboxApi.Repo]
    sup --> telemetry[LunchboxApiWeb.Telemetry]
    sup --> pubsub[LunchboxApi.PubSub]
    sup --> limiter[LunchboxApi.Accounts.LoginLimiter<br/>owns the counts]
    sup --> tasks[LunchboxApi.TaskSupervisor]
    sup --> endpoint[LunchboxApiWeb.Endpoint]
    tasks -.->|one per mail| mail[sending a mail]
```

Mails are sent in the background, so the answer takes equally long with and without an account. The SMTP client retries briefly at most. After that a failed mail is only logged, and mails under way are lost in a restart: the user asks again.

### 5.4 App

```mermaid
flowchart TB
    subgraph app [Lunchquest]
        start[App<br/>picks the first screen]
        signin[SignInScreen]
        home[HomeScreen<br/>foods and quests]
        progress[Progress<br/>game rules]
        client[Api<br/>HTTP client]
        session[Session]
        repo[Repo]
    end
    keychain[(Keychain or<br/>Android Keystore)]
    state[(Mob.State<br/>plain file)]
    sqlite[(SQLite<br/>holds no data yet)]
    notify[Notifications]
    server[LunchboxAPI]

    start -->|signed in?| session
    start --> signin
    start --> home
    start -->|after the first screen| repo
    repo --> sqlite
    signin --> client
    signin --> session
    home --> client
    home --> progress
    home --> session
    home -->|XP, streak, badges,<br/>reminder on or off| state
    home -->|noon reminder| notify
    client -->|reads the token| session
    session -->|token, phone's secret| keychain
    client --> server
```

## 6. Runtime View

### 6.1 Signing in

```mermaid
sequenceDiagram
    actor U as User
    participant A as App
    participant S as Server
    participant D as Database
    participant M as Mail service

    U->>A: enters email
    A->>A: makes up a verifier and stores it
    A->>S: POST /api/v1/login (email, SHA-256 of the verifier)
    S-->>A: 204, with or without an account
    A->>U: "We emailed ..."
    S->>D: stores a hash of the code
    S->>M: link and code
    M->>U: email
    alt opens the link on this phone
        U->>S: GET /sign-in (the code stays in the browser)
        S-->>U: page with "Open Lunchquest"
        U->>A: lunchquest://sign-in#CODE
    else reads the email elsewhere
        U->>A: types the code
    end
    A->>S: POST /api/v1/session (code, verifier)
    S->>D: counts the try, then compares
    S->>D: deletes the codes, creates the user if new, stores the token's hash
    S-->>A: 201, token
    A->>A: stores the token, forgets the verifier
```

### 6.2 Life of a code

```mermaid
stateDiagram-v2
    [*] --> Valid: emailed
    Valid --> Valid: wrong guess, up to 4
    Valid --> Used: right code and verifier
    Valid --> Blocked: 5th wrong guess
    Valid --> Expired: 5 minutes
    Used --> [*]: deleted, with the phone's other codes
    Blocked --> Expired
    Expired --> [*]: deleted with the next request
```

### 6.3 A request with a token

```mermaid
sequenceDiagram
    participant C as Client
    participant A as UserAuth
    participant F as FoodController
    participant L as Lunchbox
    participant D as Database

    C->>A: GET /api/v1/foods/7 with a bearer token
    A->>D: user with this token's hash, younger than 3 days?
    alt no
        A-->>C: 401. The app forgets the session and asks to sign in
    else yes
        A->>F: the request, with its user
        F->>L: get_food(user, 7)
        L->>D: food 7 of this user
        alt not found, or someone else's
            F-->>C: 404, the same for both
        else found
            F-->>C: 200
        end
    end
```

## 7. Deployment View

### 7.1 Production

```mermaid
flowchart LR
    app[Lunchquest] -->|HTTPS| proxy
    subgraph gigalixir [Gigalixir, Google Cloud us-central1]
        proxy[Load balancer<br/>ends HTTPS]
        release[One replica<br/>Elixir release]
        db[(PostgreSQL 'free tier')]
        proxy -->|plain HTTP| release
        release -->|"TLS, 2 connections"| db
    end
    release -->|"port 587, STARTTLS"| brevo[Brevo]
    dev[Developer] -->|git push gigalixir main| gigalixir
    dev -->|ps:migrate, over SSH| release
```

- **Exactly one replica**, because the mail limits are counted in memory: [ADR 9](docs/adr/0009-mail-limits-in-memory.md).
- Migrations are a separate step after deploying: [runbook](docs/production.md#4-deploy-and-migrate).
- There is no CI, and no server for trying things out: tests run on the developer's machine, then straight to production.

### 7.2 Development

```mermaid
flowchart LR
    subgraph mac [Developer's machine]
        devbox[Devbox] --> pg[(PostgreSQL :5432)]
        devbox --> phoenix[Phoenix :4000]
        phoenix --> pg
        phoenix --> mailbox["/dev/mailbox<br/>instead of real mail"]
        ios[iOS simulator] -->|127.0.0.1:4000| phoenix
        android[Android emulator] -->|10.0.2.2:4000| phoenix
        e2e[End-to-end test] --> ios
        e2e --> android
        e2e -->|reads codes| mailbox
    end
```

### 7.3 CockroachDB cluster

> **⚠️ Unproven, kept for history.** Nothing runs on CockroachDB today, see [ADR 2](docs/adr/0002-multi-database-support.md). The [README](README.md) still describes how to start the cluster.

```mermaid
flowchart TB
    phoenix[Phoenix application] --> n1[(Node 1 :26257)]
    n2[(Node 2 :26258)]
    n3[(Node 3 :26259)]
    n1 -.- n2
    n2 -.- n3
    n3 -.- n1
    admin[Admin UI :8080] --> n1
```

## 8. Cross-cutting Concepts

### 8.1 Security

- **Closed by default**: every API endpoint needs a token, except the two that sign in.
- **Ownership**: the owner comes from the token, never from the request. Someone else's food looks like one that doesn't exist.
- **No readable secrets are stored**: tokens and codes only as hashes. Emails and foods are plain text.
- **Transport**: HTTPS only, up to Gigalixir's load balancer. From there to the server it is plain HTTP, inside Gigalixir. The certificates of the database and the mail server are checked.
- **On the phone**: token and secret are in the Keychain or behind the Android Keystore, and left out of Android's backups.
- **Development tools**: dashboard and mailbox only exist in development and tests, behind Basic Auth.

### 8.2 Error Handling

- The server answers with fitting status codes, and `errors` in JSON.
- The app turns each into a sentence the user can act on, and keeps the foods it already shows.
- A crashed request in the app is reported, and the screen lives on.

### 8.3 Testing

Which test answers which question: [Testing and linting](docs/testing.md).

### 8.4 Configuration

- Production settings are environment variables, listed in the [runbook](docs/production.md#1-settings). The server refuses to start without the ones for mail and the database's name. `DATABASE_URL` and `SECRET_KEY_BASE` are not checked at the start.
- Links in emails use the configured host, never the request's: its Host header can be forged.
- Development builds of the app can be controlled from the developer's machine (Erlang distribution), which the end-to-end test needs. Store builds can't.
- The app's server address is built in. Never put a secret in the app: anyone can extract it.

## 9. Architecture Decisions

All in [docs/adr](docs/adr/README.md).

## 10. Quality Requirements

Checked with every test run: the rules behind [Security](docs/adr/0006-passwordless-sign-in-bound-to-the-phone.md), and with `mix test --cover`, test coverage of at least 95%.

**Targets nobody has measured yet:** answers within 200 ms, and more than 1000 requests at once. With one small replica and 2 database connections, don't rely on the second.

## 11. Risks and Technical Debt

| Risk | What happens | What helps |
|---|---|---|
| Mail fails or its limit is reached | Nobody can sign in. Sessions go on, for 3 days at most | Watch the logs, change the provider by configuration |
| One replica | Down while it restarts or crashes | Move the mail limits to the database, then add replicas |
| The host stops offering post-quantum key exchange | The app can't connect | Test after changes at Gigalixir. [ADR 7](docs/adr/0007-quantum-safe-authentication.md) |
| Gigalixir changes its database authority | The server can't reach its database | [Runbook](docs/production.md#2-postgres-certificate-and-tls) |
| Somebody keeps requesting codes for an address | Its owner can't sign in, for up to a day: 10 mails a day per address. Sessions they have go on | Open. The limit protects everyone else: [ADR 9](docs/adr/0009-mail-limits-in-memory.md) |
| Mob is young | Updates may break the app | Versions are fixed in `mix.lock`. [After an update](docs/testing.md#after-updating-mob): native build and end-to-end test on both platforms |
| Google Play raises its minimum every year | It refuses updates below its minimum `targetSdk`: 36 now, 37 from 2027-08-31. The app has 37 | `mix mob.doctor` warns. A raise also turns on new Android rules: since 37, reaching a local API on Android 17 needs the `ACCESS_LOCAL_NETWORK` permission |

**Debt**

- Emails in expired `login_codes` stay until anybody asks for a new code, also after deleting an account.
- After a refused request for another email address, the link for the first one no longer works.
- The app opens and migrates a SQLite database at every start, but stores nothing in it. It is left over from the project template, like its table `rounds`. Nothing depends on it: when it is damaged, the app logs that and goes on without it. Before storing anything in it, decide how to repair it.
- The app's list of certificate authorities (`cacerts.pem`, for Android) is a copy that ages. Refresh it now and then.
- Metrics can be seen in development only. In production there are just logs.
- `/api/v1` is the only version, and there is no plan yet for a second.

## 12. Glossary

| Term | Meaning |
|---|---|
| **Food** | Something in a user's lunchbox. The app calls it packed or eaten |
| **Code** | 8 characters from the email, as `ABCD-2345`. Also part of the link |
| **Verifier** | The secret the app makes up for one sign-in |
| **Challenge** | SHA-256 of the verifier. All the server knows until the code is used |
| **Token** | What the app sends with every request once signed in |
| **Session** | The time a token works |
| **Quest, streak, badge** | Parts of the game, on the phone only |
| **Context** | Phoenix's name for a module with business logic, such as `LunchboxApi.Lunchbox` |
| **Changeset** | Ecto's check of incoming data before it is stored |
| **Mob** | The framework that runs Elixir on the phone |
