# 0013 Replaceable AI provider

**Status:** Accepted

## Situation

AI providers, models and prices change quickly. Tests and demos have to work without a key, a network or costs.

## Decision

ai-service talks to an interface of its own, `LessonModel`. Adapters exist for a fake provider, Claude, OpenAI and local models through Ollama. The setting `ai.provider` selects one, and the default is the fake provider. The adapters are built on Spring AI.

Budget, timeouts, circuit breaker and cost logging wrap the interface, so they apply to every provider.

## Alternatives

- **One provider's own library.** Access to every special feature, but replacing it would affect the whole service.
- **Spring AI without an own interface.** Less code, but its types would spread through the service, and its releases would shape the project's code.

## Consequences

- Changing the provider is a change of settings.
- Automated tests are repeatable and free.
- Features that only one provider offers stay inside its adapter.
- Results differ between providers, so the quality checks do not depend on the provider.
