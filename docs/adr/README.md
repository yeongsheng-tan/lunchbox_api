# Architecture decisions

Why things are the way they are. How they are is in the [architecture document](../../arc42-architecture.md), and in the tests each decision links to.

| Decision | Status |
|---|---|
| [1. Phoenix Framework](0001-phoenix-framework.md) | accepted |
| [2. PostgreSQL and CockroachDB](0002-multi-database-support.md) | accepted |
| [3. Basic Authentication](0003-basic-authentication.md) | superseded by ADR-0004 |
| [4. Per-user accounts with opaque tokens](0004-per-user-accounts-with-opaque-tokens.md) | accepted |
| [5. Mob for the mobile app](0005-mob-for-the-mobile-app.md) | accepted |
| [6. Passwordless sign-in, bound to the phone](0006-passwordless-sign-in-bound-to-the-phone.md) | accepted |
| [7. Quantum-safe authentication](0007-quantum-safe-authentication.md) | accepted |
| [8. Pin the database's certificate authority](0008-pin-the-database-certificate-authority.md) | accepted |
| [9. Mail over SMTP, with limits kept in memory](0009-mail-limits-in-memory.md) | accepted |
| [10. Game progress stays on the phone, and never punishes](0010-progress-stays-on-the-phone.md) | accepted |
| [11. Sessions end after three days](0011-sessions-end-after-three-days.md) | accepted |
| [12. Tests are the reference, docs point to them](0012-tests-as-the-reference.md) | accepted |

## Adding one

Copy the latest file and use the next number. Keep it to a page: context, decision, consequences (the bad ones too), and the tests that check it. `applies_to` lists the files it is about.

When a decision changes, write a new one and set the old one's status to `superseded by ADR-NNNN`. Don't rewrite history.

`mix test` checks that this list is complete, and that the statuses, links and `applies_to` patterns are valid.
