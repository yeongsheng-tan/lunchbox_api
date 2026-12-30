---
status: accepted
date: 2026-12-28
applies_to:
  - "lib/lunchbox_api/accounts/*.ex"
  - "lib/lunchbox_api_web/user_auth.ex"
---

# 4. Per-user accounts with opaque tokens

The part about passwords is superseded by [ADR 6](0006-passwordless-sign-in-bound-to-the-phone.md). Accounts and tokens still work this way.

## Context

The mobile app shipped the shared Basic Auth login, which anyone could extract, and all users shared one food list.

## Decision

- Every food belongs to a user, taken from the token and never from the request.
- A session is a random 256-bit bearer token. The database only has its SHA-256.
- ~~Argon2id passwords, with emailed verification and reset codes.~~

JWTs were considered. Those signed with RSA or elliptic curves are out ([ADR 7](0007-quantum-safe-authentication.md)). HS256 would be quantum-safe, but no JWT can be revoked without a list in the database, which is what they are meant to avoid.

## Consequences

- ✅ Signing out works at once, here or on all devices
- ✅ A stolen database contains no usable tokens
- ❌ Every request reads the token from the database
- ❌ Foods from before accounts existed have no owner. They are kept, but no user can see them

## Checked by

- [`account_controller_test.exs`](../../test/lunchbox_api_web/controllers/account_controller_test.exs): what is stored, signing out
- [`food_controller_test.exs`](../../test/lunchbox_api_web/controllers/food_controller_test.exs): other people's foods
- [`api_contract_test.exs`](../../test/lunchbox_api_web/api_contract_test.exs): which endpoints need a token
