# 0006 Spring Cloud Gateway and Eureka

**Status:** Accepted

## Situation

The browser needs one address, and copies of a service come and go. Sessions, rate limits and error messages should be handled the same way for every service.

## Decision

**Spring Cloud Gateway** is the only public entry point. It routes requests, checks the session, limits request rates and answers when a service is down.

**Eureka** keeps the list of running services. The gateway and the services call each other by name, and requests are spread across the copies.

## Alternatives

- **Nginx as the entry point.** Very fast, but it does not know Eureka, and session checks and limits would need extra modules or scripts.
- **Fixed addresses or Docker's own names.** Enough for one copy, but there is no health status and little control over how requests are spread.
- **Consul.** Also stores configuration, but is one more product to run beside Spring.

## Consequences

- No service except the gateway publishes a port.
- The gateway is a single point of failure while only one copy runs.
- A service that stops is still listed for a short time. Timeouts and retries cover that gap.
- On a platform that provides discovery itself, Eureka can be turned off by configuration, because services use only names.
