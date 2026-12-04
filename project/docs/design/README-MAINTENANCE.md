# README maintenance guide

How to change `README.md` without breaking the system. Read `docs/design/BRAND-GUIDE.md` first.

## Structure (in order)
1. Hero (one black panel, both themes) + download/releases buttons
2. Positioning lines ("Classic 1.7.10 combat…") + one small line of version facts
3. Feature cards — 3×2 table with icons (no bStats chart: it stays off until VexMotion has its own id)
4. `## Quick start` — 3 steps + one paragraph on settings and migration
5. `## Knockback` — the two formulas + 4-row preset table + one line for the rest
6. `## Faster than vanilla` (`<a id="faster-than-vanilla">`, linked from the hit-registration card)
7. `## In-game menu` · `## Configuration` · `## The 1.8 ruleset`
8. `## FAQ` — one `<details>` per question, so the page stays short
9. `## Compatibility` · `## For developers` · `## Credits and license`
10. Divider + footer (`VexMotion by Vex Studios`)

Section headings are plain Markdown `##` text so they follow the reader's GitHub theme. Keep
the page short: say each fact once and link to `project/docs/` for depth.

## Voice rules (hold these on every edit)
1. Benefit first, mechanism second. 2. Player/owner language above the fold; developer language
only in the developer section. 3. One idea per sentence; feature cards are 1–2 short sentences.
4. No hype words, no exclamation marks, no emoji; ⌖ is the only ornament. 5. **No hard-pinned
counts** (preset counts, module counts, matrix sizes) — they rot; say "presets for both", "a
library of switchable modules", "every supported server". Version FACTS are fine (Paper 1.9.4 →
26.x, Java 8+). 6. Honesty beats polish — keep caveats.

## Verified facts (do not contradict; do not invent beyond)
Paper 1.9.4 → 26.x one jar no flags · Folia supported, release-gated · Java 8+ (Multi-Release jar)
· zero dependencies (PlaceholderAPI optional) · knockback profile is server-wide · `/vexmotion`
(aliases `/battlemotion`, `/mental`, `/mtl`; op by default), `/vexmotion reload` from console · `/vexmotion clients` lists Vex Client players (`project/docs/VEX-CLIENT-LINK.md`) · legacy presets in `profiles/legacy/`
(signature, lunar, badlion, velt, kohi, minehq, mmc, legacy-1.7, legacy-1.8, custom), modern in
`profiles/modern/` (modern-vanilla, modern-uplift, modern-combo) · era modules all default OFF ·
modules: api/kernel/platform/core/compat-folia/tester · public API `lat.vex:vexmotion-api` (4.x),
jar attached to every release · MIT · bStats off until VexMotion registers its own id · fast-path claims
per `project/docs/fast-path.md` (netty-thread read, sub-tick, pre-send, 1.19.4+ bundle, 10–50 ms vanilla
dead time, TPS-independent registration). **No fabricated screenshots — all art is vector.**

## Common edits
- **Add a section**: a `## Title` heading + content, placed per the structure above. Release-notes
  headers are SVGs: `node project/scripts/generate-brand-assets.mjs release-header <slug> "TITLE"`.
- **Feature card**: `<img icons/x.svg width="36"><br><b>Bold noun-phrase title</b><br>` + 1–2
  sentences. New icon → author per BRAND-GUIDE icon rules.
- **Wordmark/hero/banner/buttons/divider change**: edit `project/scripts/generate-brand-assets.mjs`
  (tokens or geometry), run `all`, re-rasterize the social PNG, and remind the owner to re-upload
  the social preview in repo settings.
- **Links**: relative to repo root; before committing, verify each target exists
  (`docs/*.md`, `LICENSE`, `THIRD-PARTY-NOTICES.md`, `../../releases{,/latest}`, `#faster-than-vanilla`).

## Release notes
Release notes are generated automatically by `.github/workflows/release.yml`, which reads
`.github/RELEASE-TEMPLATE.md` (the styling: banner, ⌖ badges, section header, footer) and
fills three per-release tokens — `{{VERSION}}`, `{{HIGHLIGHTS}}` (from
`.github/release-highlights.md`, whose first line must be `<!-- vX.Y.Z -->` to match the
tag), and `{{CHANGELOG}}` (every commit since the last release).
- **Per-release copy** → edit `.github/release-highlights.md` on the release branch.
- **Format / styling** → edit `.github/RELEASE-TEMPLATE.md`; keep the three tokens and the
  absolute raw.githubusercontent image URLs (release pages don't resolve relative paths).

