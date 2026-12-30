---
status: accepted
date: 2025-08-10
applies_to:
  - "lib/lunchbox_api/repo.ex"
  - "config/*.exs"
  - "priv/repo/migrations/*.exs"
---

# 2. PostgreSQL and CockroachDB

Moved here from the architecture document, where it was first written down on this date. The choice itself is older.

## Context

Different database requirements for dev and prod.

## Decision

Support both PostgreSQL and CockroachDB via Ecto.

## Consequences

- ✅ Flexibility in deployment environments
- ✅ Easy local development with PostgreSQL
- ❌ Additional complexity in configuration

## Where this stands, 2026-12-30

Development, tests and production all run on PostgreSQL. No test runs on CockroachDB, and nobody has tried it since accounts were added, so treat it as unproven. [ADR 8](0008-pin-the-database-certificate-authority.md) also ties production to Gigalixir's PostgreSQL.
