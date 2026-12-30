---
status: accepted
date: 2026-12-30
applies_to:
  - "lib/lunchbox_api/accounts/accounts.ex"
---

# 11. Sessions end after three days

## Context

Sessions lasted 60 days, so a stolen token stayed useful for a long time. The owner asked for 3 days.

## Decision

A session ends 3 days after signing in, however much it is used. The server decides, so no app update is needed to change it.

Counting from the last use instead was possible, and friendlier to daily users. But a stolen token in constant use would then never end.

## Consequences

- ✅ A stolen token works for 3 days at most
- ❌ Even daily users need a new email every 3 days
- ❌ More mails: at 300 a day, about 900 active users is the limit at best

## Checked by

- [`account_controller_test.exs`](../../test/lunchbox_api_web/controllers/account_controller_test.exs): just before and just after 3 days
