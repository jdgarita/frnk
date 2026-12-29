# :app-review-api

Pure contract for the store's **in-app review prompt**. No platform code, no SDK, no Compose.

## Contents

- `AppReviewRequester.kt` — `requestReview()` → `AppResult<Unit, AppReviewError>`. Success means only that
  the store received the request, never that the prompt was shown or a review was left.
- `AppReviewError.kt` — `NotInForeground` / `StoreUnavailable` / `Unknown`.

## Rules

- No SDK / platform dependency here; the impl is `:app-review-impl`.
- Not for buttons: a "Rate the App" button opens the store listing instead.
- Deps: `api(projects.sharedUtils)`.
