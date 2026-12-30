---
status: accepted
date: 2026-12-30
applies_to:
  - "lib/lunchbox_api/accounts/*.ex"
  - "lib/lunchbox_api_web/controllers/sign_in_controller.ex"
  - "mobile/lunchquest/lib/lunchquest/sign_in_screen.ex"
  - "mobile/lunchquest/lib/lunchquest/session.ex"
---

# 6. Passwordless sign-in, bound to the phone

Supersedes the passwords of [ADR 4](0004-per-user-accounts-with-opaque-tokens.md).

## Context

Passwords get reused, guessed and phished, and resetting one already relied on an emailed code. The owner asked for a sign-in that is more modern and more secure.

| Option | Why not |
|---|---|
| Passkeys | Mob has no support for them, and they use elliptic curves ([ADR 7](0007-quantum-safe-authentication.md)) |
| A plain magic link | Whoever opens the email first is in: a link scanner, or someone reading over a shoulder |
| Universal links, which open the app directly | Need a registered Apple team and files on the server's domain. Possible later |

## Decision

We email a link and a code, which only work together with a secret that never left the phone until then (as PKCE does):

1. The app makes up a random *verifier*, stores it, and sends its SHA-256, the *challenge*.
2. The server emails a code tied to that challenge.
3. The app sends code and verifier, and gets a session. A new address gets its account here, not earlier.

The email links to a web page, because mail apps don't make `lunchquest://` links tappable. Another app could claim `lunchquest://` and catch the code, but not the verifier. The code is in the part after `#`, which browsers don't send, and the page itself never uses it.

## Consequences

- ✅ An email you asked for signs nobody else in, even if it is forwarded, scanned or stolen
- ✅ No password to forget, leak or store
- ✅ Asking for a code answers the same with and without an account
- ❌ Whoever can read your mailbox can ask for a code themselves, and so owns the account
- ❌ A code can still be phished: someone asks for one with your address, and talks you into telling them. The email warns about it
- ❌ Without mail nobody can sign in
- ❌ Addresses with special characters before the @, such as 小明@example.com, are refused: Brevo can't send there (no SMTPUTF8). Domains like 例子.公司 work, and are stored in their ASCII spelling
- ❌ The app can only say that the request was accepted, not that the mail went out
- ❌ The link must be opened on the phone that asked. Elsewhere, the code has to be typed
- ❌ Someone who knows your address can use up its codes, and so keep you from signing in for as long as they go on

## Checked by

- [`account_controller_test.exs`](../../test/lunchbox_api_web/controllers/account_controller_test.exs): every rule about codes, with its numbers
- [`sign_in_screen_test.exs`](../../mobile/lunchquest/test/lunchquest/sign_in_screen_test.exs): lost answers, closed apps, useless links
- [`account_flow.exs`](../../mobile/lunchquest/e2e/account_flow.exs): the link on a real device
