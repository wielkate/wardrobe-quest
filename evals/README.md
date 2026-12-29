# Evals

Model evaluations (accuracy, cost, speed) that run separately from CI. They start in Phase 2.
Do not commit personal photos here: this repository is public.

## Outfits

`OutfitEvaluationTests` asks for outfits for a sample wardrobe on a rainy, hot, snowy and mild day, and checks the
first outfit of each. CI runs it with a fake model. To evaluate a real one (needs Docker and costs money):

```sh
cd backend
OUTFIT_EVAL=live OPENROUTER_API_KEY=... OUTFIT_MODEL=google/gemini-3.5-flash-lite \
  mvn test -Dtest=OutfitEvaluationTests
```

The output shows pass or fail, the time and the chosen items for each day, and the cost of each call.
The stylist is only told the weather, so occasions such as office or weekend are not evaluated yet.

## Chat

`ChatEvaluationTests` sends typical requests, an off-topic one and a request to delete to the stylist, and checks
the tools it calls and whether it dresses the doll. Run it on a real model the same way, with
`-Dtest=ChatEvaluationTests`. Read the printed replies to judge whether refusals are polite.
