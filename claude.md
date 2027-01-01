# LunchboxAPI - Claude Knowledge Base

## Project Overview
LunchboxAPI is a Phoenix-based REST API application for managing food items. It runs on PostgreSQL everywhere, also in production. CockroachDB was the original target; nothing runs on it today (ADR 2).

How it is built, with diagrams: `arc42-architecture.md`. Why: `docs/adr/`. **Before changing something a decision covers, read it; when a decision changes, add a new ADR.**

The iOS and Android app, Lunchquest, is its own Mix project in `mobile/lunchquest` and uses only the public API. Read its `AGENTS.md` and `README.md` before working there.

## Key Technologies
- **Framework**: Phoenix 1.8 (Elixir web framework)
- **Language**: Elixir 1.20.5
- **Database**: PostgreSQL
- **ORM**: Ecto with SQL adapter
- **Authentication**: Passwordless: emailed link or code, then per-user bearer tokens (dev dashboard and mailbox: HTTP Basic Auth)
- **Development Environment**: Devbox with Node.js 26, and Zig, Java 21 and `adb` for the mobile app
- **Deployment**: Gigalixir (cloud platform)

## Project Structure

### Core Application (`lib/lunchbox_api/`)
- `application.ex` - OTP application supervisor
- `repo.ex` - Ecto repository configuration
- `mailer.ex` - Sends mail (Swoosh)
- `release.ex` - Release management utilities

### Business Logic (`lib/lunchbox_api/lunchbox/`)
- `lunchbox.ex` - Context module (business logic layer)
- `food.ex` - Food schema and changeset validation; every food belongs to a user

### Accounts (`lib/lunchbox_api/accounts/`)
- `accounts.ex` - Email a sign-in code, exchange it for a token, check/delete tokens
- `user.ex`, `user_token.ex` - Users by email, and the hashes of their tokens
- `login_code.ex` - Pending sign-ins: email, hash of the phone's secret, hash of the code, guesses
- `code_email.ex` - The email with the sign-in link and code, sent by `LunchboxApi.Mailer` (Swoosh)
- `login_limiter.ex` - Per 5 minutes: 3 codes per email, 100 mails in total; per day: 10 mails per email, 150 to addresses without an account

### Web Layer (`lib/lunchbox_api_web/`)
- `router.ex` - Route definitions with authentication pipelines
- `endpoint.ex` - Phoenix endpoint configuration
- `user_auth.ex` - Turns a bearer token into a user, or answers 401
- `controllers/` - HTTP request handlers; `food_json.ex` formats foods as JSON
- `views/` - Errors as JSON, and the HTML layout
- `live/`, `templates/` - Welcome page and its layout

## Domain Model

### Food Entity
```elixir
schema "foods" do
  field :name, :string      # Required
  field :status, :string    # Required
  belongs_to :user, User    # Set from the token, never from params
  timestamps()              # inserted_at, updated_at
end
```

## API Endpoints
The tested, complete list: `test/lunchbox_api_web/api_contract_test.exs`. `docs/testing.md` says which test answers which question; prefer adding a test over adding docs.

### Authentication
No passwords. The app makes a random `verifier`, keeps it, and sends only its SHA-256 (PKCE's S256: unpadded URL-safe Base64) as `challenge`.
- `POST /api/v1/login` - Body `{"login": {"email", "challenge"}}`; emails a link and code. 204 whether or not the account exists, 429 after 3 in 5 minutes
- `POST /api/v1/session` - Body `{"login": {"code", "verifier"}}`; creates the account on first use, returns a token. Codes work once, for 5 minutes, for 5 guesses, only with their verifier
- `DELETE /api/v1/session` - Sign out (revokes this token)
- `DELETE /api/v1/sessions` - Sign out on all devices
- `DELETE /api/v1/users/me` - Delete the account with its foods and tokens
- `GET /sign-in#CODE` - The page the emailed link opens; hands over to the app with `lunchquest://sign-in#CODE`. Never uses the code itself, since link scanners open it too
- Everything else under `/api/v1` needs `Authorization: Bearer <token>`; tokens last 3 days from signing in, however much they are used
- Tokens are 256 random bits stored as SHA-256, emailed codes as HMAC-SHA-256 keyed with `secret_key_base`. No RSA/ECC signatures (RS256/ES256/EdDSA JWTs, passkeys), which quantum computers break
- `BASIC_AUTH_USERNAME` / `BASIC_AUTH_PASSWORD` only protect the dev/test LiveDashboard and `/dev/mailbox`, which shows mail "sent" in dev (JSON: `/dev/mailbox/json`)
- Test by hand with HTTPie: `http -A bearer -a <token> :4000/api/v1/foods`

### Food Management (`/api/v1/foods`)
- `GET /api/v1/foods` - List your foods (other users' foods answer 404)
- `POST /api/v1/foods` - Create new food
- `GET /api/v1/foods/:id` - Get specific food
- `PUT /api/v1/foods/:id` - Update food
- `DELETE /api/v1/foods/:id` - Delete food

### Utility Endpoints
- `GET /api/v1/time_now` - Returns the current time in Singapore

## Development Workflow

### Environment Setup
```bash
# Using devbox (preferred): sets BASIC_AUTH_* via devbox.jsonc `env`,
# runs set-env.sh (corepack pnpm shim, mix deps.get if missing, assets pnpm install)
devbox shell
devbox services up -b   # postgres must be up before `devbox run test` / `devbox run dev`
devbox run test
devbox run dev

# Manual setup (no devbox)
export BASIC_AUTH_USERNAME=specialUserName
export BASIC_AUTH_PASSWORD=superSecretPassword
# start postgres yourself, then: mix test / mix phx.server
```

Note: if direnv already loaded the devbox env, `devbox run` skips init_hook; open a fresh `devbox shell` to re-run set-env.sh.

### Testing
Full guide, including mobile, end-to-end and linting: `docs/testing.md`.
```bash
# Start postgresql DB process before attempt to run full test suite
devbox services up -b
# Run all tests
devbox run test
# OR
BASIC_AUTH_USERNAME=specialUserName BASIC_AUTH_PASSWORD=superSecretPassword mix test

# Run specific test file
mix test test/path/to/test_file.exs
```

### Development Server
```bash
# Start postgresql DB process before attempt to start dev server
devbox services up -b
# Using devbox
devbox run dev
# OR
mix phx.server
```

### Database Operations
```bash
# Start postgresql DB process before attempt to create/migrate/seed DB
devbox services up -b
mix ecto.setup    # Create, migrate, seed
mix ecto.migrate  # Run migrations
mix ecto.reset    # Drop and recreate
```

## Configuration Patterns

### Environment-Specific Config
- `config/config.exs` - Base configuration
- `config/dev.exs` - Development (PostgreSQL)
- `config/test.exs` - Testing (PostgreSQL with sandbox)
- `config/prod.exs` - Production: HTTPS only, log level
- `config/runtime.exs` - Production: database, mail and hosts, from environment variables

### Production Settings (`config/runtime.exs`)
All of them: `docs/production.md`.
- `DATABASE_URL`, `SECRET_KEY_BASE` - Needed, but not checked at the start
- `DATABASE_SSL_HOST` - Required; the `*.db.gigalixir.net` name (`gigalixir pg`) the database certificate must carry. It is checked against `priv/cert/gigalixir_ca.pem`
- `PUBLIC_HOST` - Optional; the host emailed sign-in links point to
- `SMTP_HOST`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` - Required; port 587 with STARTTLS

### Database Configuration
Development uses PostgreSQL with standard credentials:
```elixir
config :lunchbox_api, LunchboxApi.Repo,
  username: "postgres",
  password: "postgres",
  database: "lunchbox_api_dev",
  hostname: "localhost"
```

## Testing Patterns

### Controller Tests
- Use `LunchboxApiWeb.ConnCase` for integration tests
- `log_in(conn, user_fixture())` from `ConnCase` authenticates a test connection
- JSON response assertions with `json_response/2`
- HTTP status code verification

### Test Structure Example
```elixir
setup %{conn: _conn} do
  conn = build_conn()
    |> log_in(user_fixture())
    |> put_req_header("accept", "application/json")
  {:ok, conn: conn}
end
```

## Deployment Architecture

### Local Development
- PostgreSQL database
- Phoenix server on port 4000
- Per-user bearer tokens for API access

### Production (Gigalixir)
- Elixir releases (OTP)
- PostgreSQL managed database
- Environment-based configuration
- Git-based deployment

### CockroachDB Cluster (unproven, kept for history)
- 3-node cluster setup for high availability
- Insecure mode for development
- Admin UI on port 8080
- Multiple connection ports (26257, 26258, 26259)

## Code Quality & Conventions

### Phoenix Context Pattern
- Business logic in context modules (`LunchboxApi.Lunchbox`)
- Controllers delegate to contexts
- Schemas define data structure and validation
- Repositories handle data persistence

### Error Handling
- Fallback controller for consistent error responses
- Changeset validation for data integrity
- Pattern matching for control flow

### Security
- Per-user bearer token on all API endpoints except the two that sign in; HTTPS only in production
- Environment variable configuration
- No production secrets in version control; the ones in `config/` are for development and tests

## Development Tools

### Devbox Configuration
- Isolated development environment
- Automatic dependency management
- Pre-configured scripts for common tasks
- Environment variable setup

### Asset Pipeline
- ESBuild for JavaScript bundling
- Tailwind CSS for styling
- Live reload in development
- Asset optimization for production

## Key Learning Points

1. **Database**: PostgreSQL. CockroachDB is untested
2. **Environment-Driven Configuration**: Heavy use of environment variables
3. **Phoenix Context Pattern**: Clear separation of concerns
4. **Test-Driven Development**: Comprehensive test coverage
5. **Cloud-Ready**: Designed for easy deployment to Gigalixir
6. **Development Experience**: Devbox provides consistent environment

## Common Commands Reference

```bash
# Development
devbox services up -b   # Startup postgresql DB process via process-compose in background
devbox services down    # Shutdown any running processes started by 'devbox service up -b'
devbox run dev          # Start development server
devbox run test         # Run test suite
mix deps.get           # Install dependencies
mix ecto.migrate       # Run database migrations

# Testing
mix test --cover       # Run tests with coverage
mix test path/to/test  # Run specific test

# Database
mix ecto.create        # Create database
mix ecto.drop          # Drop database
mix ecto.reset         # Reset database

# Production
MIX_ENV=prod mix release  # Build production release
gigalixir ps:migrate      # Run migrations on Gigalixir
```

This knowledge base captures the essential patterns and practices for working effectively with the LunchboxAPI codebase.
