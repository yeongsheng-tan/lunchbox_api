---
status: accepted
date: 2026-12-29
applies_to:
  - "lib/lunchbox_api/accounts/login_limiter.ex"
  - "lib/lunchbox_api/accounts/accounts.ex"
  - "config/runtime.exs"
---

# 9. Mail over SMTP, with limits kept in memory

## Context

Gigalixir has no mail service. Brevo is free for 300 mails a day and needs no domain. Anyone can make the server send mail by asking for codes, which could flood someone's inbox or use up the day's mails.

## Decision

- Send through any provider with SMTP on port 587, chosen by configuration. The connection must be encrypted, and its certificate valid.
- Limit mails per address (5 minutes and day), in total, and per day for all addresses without an account. The daily limits keep one address, or many made-up ones, from using up the mails everyone needs.
- Count per address, not per IP: clients can forge the header our IP comes from.
- Count in the memory of the one running server.

## Consequences

- ✅ Changing the provider takes four settings, no code
- ✅ No extra service or table for counting
- ❌ **The server must stay at one replica.** With several, each would count for itself, and the limits would multiply. Move the counts to the database first
- ❌ Restarting or deploying resets the counts
- ❌ Somebody can use up the 10 daily mails of an address, and keep its owner from signing in until midnight UTC. Without that limit it would take about 8 hours to do that to everybody
- ❌ Somebody who knows 30 addresses with an account can still use up the day's mails
- ❌ On a busy day, new sign-ups pause until midnight UTC

## Checked by

- [`account_controller_test.exs`](../../test/lunchbox_api_web/controllers/account_controller_test.exs): all limits, and that the 5-minute one ends. Not tested: that the daily ones start again the next day
- [`prod_config_test.exs`](../../test/lunchbox_api/prod_config_test.exs): encrypted, checked connection to the mail server
