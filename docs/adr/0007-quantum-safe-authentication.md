---
status: accepted
date: 2026-12-28
applies_to:
  - "lib/lunchbox_api/accounts/*.ex"
  - "mobile/lunchquest/lib/lunchquest/api.ex"
---

# 7. Quantum-safe authentication

## Context

The owner asked for authentication that is safe from quantum computers. Those would break RSA and elliptic curves, but only weaken hashes and symmetric keys, which stay safe at 256 bits. Traffic recorded today could be decrypted later.

## Decision

- Tokens, codes and secrets use only random numbers, SHA-256 and HMAC-SHA-256. No RS256, ES256 or EdDSA tokens, and no passkeys.
- The app connects only over TLS 1.3 with the post-quantum key exchange `X25519MLKEM768`. Without it, it refuses to connect.

```elixir
# mobile/lunchquest/lib/lunchquest/api.ex
[versions: [:"tlsv1.3"], supported_groups: [:x25519mlkem768]]
```

## Consequences

- ✅ Traffic recorded between the app and Gigalixir's load balancer stays unreadable
- ❌ The load balancer ends the encryption. From there to the server it is plain HTTP, inside Gigalixir
- ❌ If the host in front of the server stops offering this key exchange, the app can't connect at all, and says "Can't reach the lunchbox server."
- ❌ Not everything is covered: server certificates are still signed with classical algorithms, as no public authority offers others. Faking one needs a quantum computer at the time of the connection, not later
- ❌ Other clients, such as browsers, negotiate their own key exchange, and so do the connections to the database and the mail server

## Checked by

- [`api_test.exs`](../../mobile/lunchquest/test/lunchquest/api_test.exs): connects to a server with this key exchange, refuses one without
- [`account_controller_test.exs`](../../test/lunchbox_api_web/controllers/account_controller_test.exs): how tokens and codes are stored
