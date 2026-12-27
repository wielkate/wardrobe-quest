# Working rules

## Delivery
- Every change goes through a pull request. Never commit directly to `main`.
- Keep commits small.
- Work on one pull request only. Never open a second one; add new commits to the open one.
- For UI work, propose options first and wait for a choice.
- Always show UI as screens (images), not as text descriptions.
- Build for desktop web first. The game is 2D.

## Java style
- Single responsibility: one reason to change per class and per method.
- Use `final var` for local variables.
- Put `final` everywhere it is possible: locals, parameters, fields, classes.
- Make every method that can be static `static`.
- Use constructor injection, so injected fields are `final`.

Framework limits: Spring configuration classes that need proxying cannot be `final`,
and JUnit test methods cannot be `static`.

## Services
- AI models: OpenRouter. Voice: ElevenLabs.
- Keys come from environment variables. This repository is public: never commit them.
