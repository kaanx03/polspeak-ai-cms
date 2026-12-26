# Security

How PolSpeak knows who is calling, what they may do, and how it limits misuse and protects personal data.

## Sign-in

See [ADR 0012](../adr/0012-jwt-in-a-secure-cookie.md).

1. user-service checks the password and issues a signed token (JWT, RS256).
2. The browser stores it in an `HttpOnly`, `SameSite=Strict` cookie that page scripts cannot read.
3. The gateway checks the token on each request and passes it to the service as a bearer token.
4. Each service checks the token again with the public key and takes the identity only from it, never from other headers.

- **Sign out** ends the session on this device. **Sign out on all devices** and a password change end every earlier session.
- Requests that change data also need a CSRF token (`XSRF-TOKEN` cookie and `X-XSRF-TOKEN` header).
- Passwords are stored as salted hashes.
- Services and background workers use their own service account. It exchanges a secret for a token with the role `SERVICE`, valid for 10 minutes. Only this role can call internal addresses.
- Ended sessions are listed in Redis until their tokens expire. If Redis is down, tokens are still checked, but a session that was ended early works until its token expires.

## Who may do what

| | Teacher | Student | Administrator |
|---|---|---|---|
| Lessons, curriculum, files | Own | Read assigned, published lessons | – |
| AI generation | Own requests | – | – |
| Students, groups, schedule | Own | Own profile and schedule | – |
| Homework | Own: assign, grade | Own: read, hand in, withdraw | – |
| Messages, notifications | Own | Own | – |
| Accounts | Own profile, logins of own students | Own password | All |

- A wrong role gets 403. An object of another teacher gets 404, so its existence is not revealed.
- Ownership is checked in the service that owns the data, not in the gateway.

## Limits

| Where | Limit | Method |
|---|---|---|
| Gateway | 20 requests per second per user or address, bursts of 60 | Token bucket in Redis |
| Sign-in, per account | 5 failures in 10 minutes, then a 15-minute pause | Sliding window |
| Sign-in, per address | Failures on 10 accounts in 10 minutes, then a 15-minute pause | Sliding window |
| AI jobs, per teacher | 10 in 5 minutes | Sliding window |
| AI cost, per teacher | Daily budget | Token bucket weighted by cost (A7) |

A refused request gets 429 and a `Retry-After` header. The numbers are defaults and can be configured.

## Files and embedded content

- An upload has a maximum size (413), and its real type is detected from the content, not from its name (415).
- Files are private. The owner can open them, and a student can open files of lessons assigned to them.
- A file attached to homework or a message also records the one student it is for. content-service can therefore decide alone who may download it.
- Embedded pages of a tool such as YouTube or Miro are limited to the site of that tool. A plain link may lead to any https address. Both run in a sandboxed frame.
- Text is stored as simple markup, never as HTML.

## Personal data

- A student record needs only a name. Everything else is optional.
- Deleting a student removes the profile, login, homework, messages, notifications and files.
- No student data is sent to the AI provider, see [AI generation](ai-generation.md#privacy).
- Seed data, tests and screenshots contain only invented people.
- Logs contain ids, not names, e-mail addresses, message texts or tokens.

## Secrets

Passwords, the signing key and the AI key come from environment variables. `.env` is not committed, and CI scans for secrets. Each service has its own database user that can reach only its own schema.
