---
name: material-design-3-ui
description: Native Android Material Design 3 and Jetpack Compose design rules for semantic tokens, typography, navigation, and adaptive layouts.
---

# Material Design 3 & Jetpack Compose Rules (FinSnap)

This skill reflects core guidelines from Google Material Design 3 (`skydashnet/material-design-3-ui-skill` and `wshobson/agents` `mobile-android-design`).

## 1. Semantic Color Roles
Use Material 3 roles strictly by **meaning**, not appearance:
- `background` / `surface`: app canvas.
- `surfaceContainerLow` / `surfaceContainer`: subtle surface separation without shadows.
- `primary` / `onPrimary`: primary brand action (buttons, active tab indicator, selected chip).
- `primaryContainer` / `onPrimaryContainer`: soft emphasized hero or summary surfaces.
- `outlineVariant`: `1.dp` hairline dividers between ledger rows.
- `error` / `onError`: destructive actions and validation errors.
- Custom semantic extension (`FinSnapExtendedColors`) for domain states that M3 doesn't name: `income`, `incomeContainer`, `expense`, `expenseContainer`, `warning`, `warningContainer`.

## 2. Typography & Readability
- Use `MaterialTheme.typography` scale (`displayMedium`, `headlineSmall`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelMedium`).
- Enable `fontFeatureSettings = "tnum"` on numeric displays and currency columns so digits align vertically.
- Never hardcode `sp` sizes directly in feature screens unless adding a reusable semantic token in `Type.kt`.

## 3. Navigation & State
- Use `Scaffold` with a single cohesive `NavigationBar` for the 4 top-level destinations: **Overview**, **Activity**, **Budget**, **Settings**.
- Keep screens stateless where possible: pass `UiState` down, emit `UiEvent`/callbacks up.
- Collect flows lifecycle-safely using `collectAsStateWithLifecycle()`.
- Use `ModalBottomSheet` for focused secondary pickers (currency picker, quick filter, category picker).

## 4. Layout & Performance
- Use `LazyColumn` with stable `key = { it.id }` and `contentType` for lists.
- Avoid nested scrollable containers in the same orientation.
- Keep `Composable` functions focused (extract row items, charts, empty states into reusable private/component composables).
- Use `Modifier.testTag(...)` only where needed for UI tests; use `semantics { contentDescription = ... }` for accessibility.
