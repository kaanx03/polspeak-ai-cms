# 0013 Replaceable AI provider

**Status:** Accepted

## Situation

AI providers, models and prices change quickly. Tests and demos have to work without a key, a network or costs.

## Decision

ai-service talks to an interface of its own, `LessonModel`. One adapter is a fake provider, the other reaches real models through [OpenRouter](https://openrouter.ai). The setting `ai.provider` selects one, and the default is the fake provider.

OpenRouter offers the models of many providers with one key and one format, that of OpenAI. The adapter therefore uses the OpenAI support of Spring AI with another address. The model is a setting.

A second model can be set as a fallback for the first one. The service chooses it itself, because the fallback of OpenRouter reacts only to errors and not to answers that are no lesson.

Fallback, budget, timeouts, circuit breaker and cost logging wrap the interface, so they apply to every provider.

## Alternatives

- **One adapter for each provider** (Claude, OpenAI, local models through Ollama). No company in between, but several adapters with their own keys, formats and tests for the same result.
- **One provider's own library.** Access to every special feature, but replacing it would affect the whole service.
- **Spring AI without an own interface.** Less code, but its types would spread through the service, and its releases would shape the project's code.

## Consequences

- Changing the model or the provider is a change of settings.
- OpenRouter is one more party that sees the prompts and can fail. Prompts contain no student data, and by default only routes that do not store the texts are used. A setting allows the others, which most free models need.
- The chosen model has to support JSON schemas.
- Automated tests are repeatable and free.
- Features that only one provider offers stay inside its adapter.
- Results differ between providers, so the quality checks do not depend on the provider.
