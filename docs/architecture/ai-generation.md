# AI generation

How a request becomes a checked draft. The provider is replaceable, see [ADR 0013](../adr/0013-replaceable-ai-provider.md).

## Two kinds of work

| | Whole lesson | Small action in the editor |
|---|---|---|
| Examples | Draft from a topic, practice homework | Exercise from a text, easier, harder, simplify, generate again |
| Duration | Up to two minutes | A few seconds |
| Call | `POST /api/v1/ai/generations`, answers 202 with a job id | `POST /api/v1/ai/blocks` or `/ai/rewrite`, answers with the result |
| Runs in | Work queue | The request itself |
| Saved | As a draft lesson | Only if the teacher accepts it |

## Steps of a generation job

1. **Accept.** ai-service checks the input, reserves budget for the first attempt, saves the job and answers.
2. **Collect context.** A worker loads the topic and the teacher's most similar lessons from content-service, and packs as much as fits into a fixed size (A8).
3. **Generate.** The provider returns a structure of modules, not free text.
4. **Check.** The quality gate below decides.
5. **Hand over.** `generation.completed` carries the lesson. content-service saves it as a draft once per job id, even if the event arrives twice.
6. **Settle.** After each attempt, the budget is corrected to the tokens that were really used.

## Quality gate

The checks run in this order and stop at the first failure, cheapest first.

| Check | Rejects |
|---|---|
| Structure | A gap-fill whose blanks and answers differ in number; a quiz without exactly one correct option; repeated options; a correct answer that is not among the options; repeated vocabulary |
| Safety | HTML, links, and text that is not English |
| Level (A3) | Text whose estimated level is more than one level away from the requested one, or that contains too many unknown words |
| Similarity (A2) | A lesson that nearly repeats an existing one |

When a check fails:

1. Safe problems are repaired without the provider, for example a repeated option.
2. Otherwise the provider is asked again with the reason. There are three attempts in total.
3. After the last attempt the job fails, and its report is kept for the teacher.

If content-service does not answer, the job continues without similar lessons, but it waits for the similarity check.

## Provider

```mermaid
flowchart LR
  J[Generation job] --> R[Fallback] --> B[Budget] --> T[Timeout and<br/>circuit breaker] --> L[Cost log] --> M{{LessonModel}}
  M --> F[Fake]
  M --> O[OpenRouter] --> C[Models of Anthropic,<br/>OpenAI, Google and others]
```

| Pattern | Use |
|---|---|
| Ports and adapters | The rest of ai-service knows only the interface `LessonModel` |
| Strategy | The setting `ai.provider` chooses the adapter |
| Decorator | Fallback, budget, timeouts and cost logging wrap any provider without changing it |
| Chain of responsibility | Each check of the quality gate is one link |

- `fake` is the default. It returns fixed lessons, including broken ones on request, so development, tests and demos need neither a key nor a network.
- `openrouter` reaches the models of many providers with one key and one format. The model is a setting.
- The answer has to follow a JSON schema with one part for each requested module. Only routes that support schemas are allowed, and by default only those that do not store the texts.
- A second model can be set as a fallback. It is asked when the first one gives no answer or one that cannot be used. Each call reserves its own part of the budget, and the tokens of an unusable answer count too. A lesson that is readable but fails the quality checks goes back to the first model as the next attempt.
- Provider, model and limits are settings. The weights of input and output tokens in the budget are settings too, because prices differ between models.
- The number of parallel calls is limited by the number of queue workers.
- When a provider refuses or cuts off an answer and no fallback helps, the attempt counts as failed. Its tokens still count for the budget, and the reason is shown to the teacher.
- When no model gives an answer, for example because of a rate limit, missing credit or an outage, the job waits and is tried again. The reason is in the log.

## What is generated

Only the text-based module types: section, text, fill in the blank, inline choice, quiz, true or false, matching and vocabulary. Types with files or links are left to the teacher.

## Budget

Each teacher has a daily budget that refills steadily (A7). Each call to the provider reserves its largest possible cost first, so parallel requests cannot overspend together. If the budget ends between two attempts, the job fails with that reason. When the budget is used up, the answer is 429 with the time of renewal, and the provider is not called. Tokens and cost are stored for each attempt.

## Privacy

A prompt contains the topic, level, exercise types, excerpts of the teacher's own lessons and the note. E-mail addresses and phone numbers are removed from the note and the excerpts. Student names, messages, homework and profiles are never available to ai-service.

## Later extensions

These fit the same design without changing it: practice homework from a lesson, and further providers or module types.
