# FinSnap — Design Contract (`DESIGN.md`)

> Aesthetic Direction: **Calm Editorial Ledger**  
> Inspired by modern financial utilities (Wise, Copilot Money, Apple Wallet) — quiet, trustworthy, crisp typography, tactile surfaces, zero AI-template clutter.

## 1. Visual Identity & Color Palette

### Light Theme ("Warm Paper & Deep Forest")
| Role | Hex | Usage |
|---|---|---|
| Background | `#F6F5F1` | Main warm alabaster canvas |
| Surface Container Low | `#FFFFFF` | Ledger sheets, grouped inputs |
| Surface Container | `#EFEDE7` | Subtle pill chips, secondary tracks |
| Primary | `#134E3A` | Deep forest green — brand actions, active indicators |
| Primary Container | `#D8ECE3` | Soft mint-sage tint for active badges & insights |
| On Primary | `#FFFFFF` | Text/icon on primary |
| On Background / Surface | `#161A18` | Rich charcoal ink (high contrast) |
| On Surface Variant | `#5A635E` | Metadata, dates, secondary labels |
| Outline Variant | `#E1DFD8` | Crisp 1dp hairline dividers |
| Income (semantic) | `#0F7A52` | Positive cashflow |
| Expense (semantic) | `#B8422B` | Terracotta red-clay — spending (never harsh neon `#FF0000`) |
| Warning (semantic) | `#9E6312` | Amber — budget >= 80% warning |

### Dark Theme ("Slate & Sage")
| Role | Hex | Usage |
|---|---|---|
| Background | `#0F1412` | Deep pine-charcoal canvas |
| Surface Container Low | `#161D1A` | Grouped ledger surfaces |
| Surface Container | `#1E2723` | Chips, subtle cards |
| Primary | `#69C9A0` | Calm sage-emerald for legibility on dark |
| Primary Container | `#173B2E` | Deep tinted accent surface |
| On Background / Surface | `#EDF2EF` | Soft crisp off-white |
| On Surface Variant | `#98A69F` | Secondary metadata |
| Outline Variant | `#2A3530` | Hairline dividers |
| Income (semantic) | `#69C9A0` | Positive cashflow |
| Expense (semantic) | `#F08A74` | Soft warm coral-terracotta |
| Warning (semantic) | `#E9B866` | Soft amber |

## 2. Typography
- Font family: Clean sans-serif (`FontFamily.SansSerif` / Inter-ready hooks in `Type.kt`).
- **Tabular numerals (`tnum`)** enabled on all amounts, totals, exchange rates, and chart labels.
- Clear contrast in weight: `SemiBold`/`Bold` for amounts and headings; `Normal`/`Medium` for metadata.

## 3. Shape & Elevation
- **Zero heavy drop shadows** on list items; separate with `1.dp` `outlineVariant` hairlines or `surfaceContainerLow` tonal grouping.
- Corner radii:
  - Hero ledger panel: `24.dp`
  - Grouped list section / dialog: `18.dp`
  - Input field / filter chip: `12.dp`
  - Pill badges / buttons: `999.dp` (`CircleShape`)

## 4. Upstream Reference Skills
To pull the full upstream skill packs into this repo when on an unrestricted network:
- `npx skills add skydashnet/material-design-3-ui-skill`
- `npx skills add https://github.com/wshobson/agents/tree/main/plugins/ui-design/skills/mobile-android-design`
- `npx skills add github/awesome-copilot --skill anti-ui-slop`
