---
status: accepted
date: 2026-12-29
applies_to:
  - "config/runtime.exs"
  - "priv/cert/gigalixir_ca.pem"
---

# 8. Pin the database's certificate authority

## Context

The connection to the database was encrypted but accepted any certificate (`verify_none`), so somebody on the network could pose as the database. Checking against the usual public authorities can't work: Gigalixir signs its database certificates itself.

## Decision

We trust Gigalixir's own authority, kept in `priv/cert/gigalixir_ca.pem`, and no other. The certificate must carry the name in `DATABASE_SSL_HOST`. That is a setting of its own, because `DATABASE_URL` may use an older name for the same server, and can't be read back.

Never go back to `verify_none`: if the check fails, find out why.

## Consequences

- ✅ A server that poses as the database is refused
- ❌ When Gigalixir changes its authority, or the database moves, this file or setting must change too, or the server can't reach its database. It still starts, so look at the logs
- ❌ The file was taken from Gigalixir's servers, as they don't publish it. Their support has yet to confirm the fingerprint ([runbook](../production.md))

## Checked by

- [`prod_config_test.exs`](../../test/lunchbox_api/prod_config_test.exs): fingerprint, name, and that the app won't start without the setting
