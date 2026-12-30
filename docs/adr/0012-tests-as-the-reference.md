---
status: accepted
date: 2026-12-30
applies_to:
  - "test/**/*.exs"
  - "mobile/lunchquest/test/**/*.exs"
  - "mobile/lunchquest/e2e/*.exs"
  - "docs/**/*.md"
---

# 12. Tests are the reference, docs point to them

## Context

Documents went stale without anybody noticing: they still described a home page, a database and a sign-in that were long gone.

## Decision

- Facts about how the system behaves go into a test named after the fact. It fails when the fact stops being true.
- Docs hold what tests can't: reasons, pictures, and steps for people.
- What docs do claim is checked where possible: endpoints, settings, links, database columns, module names and processes.
- Coverage stays at 95% or more, enforced by `mix test --cover` in both projects. A new test must be able to fail: break the code on purpose and look.
- Outdated docs are marked as deprecated, not deleted.

## Consequences

- ✅ Reading the tests tells how things are now
- ❌ Changing a rule means changing its test too, which is the point
- ❌ Reasons can still go stale. Supersede the ADR when a decision changes

## Checked by

- [`api_contract_test.exs`](../../test/lunchbox_api_web/api_contract_test.exs) and [`architecture_docs_test.exs`](../../test/lunchbox_api/architecture_docs_test.exs): the docs themselves
