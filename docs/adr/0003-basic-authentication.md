---
status: superseded by ADR-0004
date: 2025-08-10
applies_to:
  - "lib/lunchbox_api_web/router.ex"
---

# 3. Basic Authentication

Moved here from the architecture document, where it was first written down on this date. The choice itself is older.

> **⚠️ Deprecated, kept for history.** Only the dashboard and mailbox of development still use it.

## Context

Simple API authentication requirement.

## Decision

Use HTTP Basic Auth.

## Consequences

- ✅ Simple implementation and testing
- ✅ Stateless authentication
- ❌ Limited scalability for complex auth scenarios
