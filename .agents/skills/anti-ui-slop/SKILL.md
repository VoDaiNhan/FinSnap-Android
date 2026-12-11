---
name: anti-ui-slop
description: Quality gate and craft rules preventing generic AI-generated UI patterns ("UI slop") in FinSnap's Jetpack Compose screens.
---

# Anti-UI-Slop Rules (FinSnap)

This skill is adapted from open-source anti-slop UI principles (`github/awesome-copilot` `anti-ui-slop`, `skydashnet/material-design-3-ui-skill`). Apply it to **every** Compose screen and component before finalizing UI code.

## 1. Banned AI-Generated Tropes
- **No purple/indigo/violet SaaS gradients** on hero cards, buttons, or backgrounds.
- **No floating blurred gradient blobs** or decorative glassmorphism noise behind data.
- **No cookie-cutter uniform card grids** where every row is an identical shadowed white rectangle with a random pastel icon circle.
- **No hardcoded raw hex colors inside composables** — always read from `MaterialTheme.colorScheme` or `FinSnapTheme.colors`.
- **No fake placeholder fluff** or lorem ipsum strings; use realistic VND/USD/EUR transaction examples in `@Preview` and seed data.
- **No low-contrast gray-on-gray text** — body and secondary text must maintain readable contrast (WCAG AA >= 4.5:1 for normal text).

## 2. Structural Craft Rules
- **Prefer typography, alignment, and 1dp hairline dividers** over stacking heavy drop shadows (`elevation > 2.dp`) inside lists.
- **Distinct visual hierarchy**: hero balance uses display typography with `fontFeatureSettings = "tnum"` (tabular numerals); section labels are quiet uppercase/medium metadata; list rows align currency values right with fixed tabular digits.
- **One clear primary action per screen** (e.g., `+ Add` / `Scan` on Home). Do not overcrowd top app bars with 4+ competing icons.
- **Consistent 4dp spacing grid**: `4.dp`, `8.dp`, `12.dp`, `16.dp`, `20.dp`, `24.dp`, `32.dp`. Screen horizontal padding is always `20.dp` (or `16.dp` for compact dense lists).
- **Respect system bars and insets** (`statusBarsPadding()`, `navigationBarsPadding()`, `imePadding()` on forms).

## 3. Mandatory Edge States
Every data-driven screen **must** explicitly handle:
1. **Loading** (clean shimmer or subtle linear progress — never a jarring blank white screen).
2. **Empty** (clear one-line explanation + direct action button, e.g., "Scan your first receipt").
3. **Error** (human-readable message + retry action; offline cache fallback messaging when exchange rates are stale).
4. **Overflow / long text** (`maxLines = 1, overflow = TextOverflow.Ellipsis` on merchant names so amounts are never pushed off screen).

## 4. Pre-Ship Self-Audit Checklist
- [ ] Does every money value use tabular numerals (`tnum`) and proper currency formatting?
- [ ] Are touch targets at least `48.dp × 48.dp`?
- [ ] Do both **Light** and **Dark** themes have legible contrast and intentional surfaces (no inverted blinding white cards in dark mode)?
- [ ] Are all interactive controls wired with `contentDescription` for TalkBack accessibility?
- [ ] Is there zero unmotivated gradient or nested box-inside-box-inside-card clutter?
