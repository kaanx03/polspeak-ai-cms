# common-web

Technical code that every service with a REST API needs. It is active as soon as it is on the class path.

| Part | Does |
|---|---|
| `RequestIdFilter` | Reads or creates `X-Request-Id`, adds it to the logs and to the answer |
| `InstanceIdFilter` | Adds `X-Instance-Id`, which shows the copy that answered |
| `CommonSecurityAutoConfiguration` | Checks the bearer token of every request, with the key from `polspeak.security.jwks-uri`. Paths in `polspeak.security.public-paths` stay open. |
| `CurrentUser` | The id and role of the caller |
| `ProblemException`, `ProblemHandler` | Errors as problem details (RFC 9457), without technical information |
| `ServiceTokens` | The token for calls to other services, if `polspeak.service-account` is set |
