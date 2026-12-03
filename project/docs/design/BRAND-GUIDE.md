# VexMotion brand guide (README + release assets)

Everything user-facing in this repo is drawn from one visual system: the Vex brand. This file is
the contract; `project/scripts/generate-brand-assets.mjs` is its executable form. **Never
hand-tweak a generated SVG — change the generator (or use its CLI) and regenerate**, so the system
stays deterministic.

## Direction
Vex cobalt on black. Sharp, technical, flat — no gradients on brand surfaces, no emoji, no
shields.io badges, no AI-generated imagery. The Vex V mark is the only recurring ornament.

## The V mark
The V is the Vex logo, copied verbatim from the website repository
(`public/assets/brand/vex-v-cobalto.svg`, also kept in `project/assets/brand/`). The generator
embeds that exact path and only scales it — never redraw or re-proportion it. The website's
horizontal logo reads "vex Client" and is not used for the plugin; the plugin lockup is the V mark
followed by VEXMOTION in the stroke font.

## Palette
| Token | Value | Notes |
|---|---|---|
| accent | `#494FDF` | Vex cobalt. The V mark, headers, filled button. |
| accent dark | `#2B2F9E` | Panel border, hairlines next to the tagline |
| accent light | `#A9ADF5` | Taglines and labels on black |
| bg | `#000000` | Panel fill (hero, release banner) |
| ink | `#FFFFFF` | Wordmark on black |
| rule | `#1E2160` | Ruler ticks |
| static gray | `#828994` | Secondary strokes on assets shown on BOTH GitHub themes (icons, divider, outline button) |

The hero and the release banner are black panels on both GitHub themes (one file each, no
`<picture>` swap). Headers, icons, buttons and the divider sit directly on the page, so they use
only cobalt + static gray.

## Type
All text in committed SVGs is **drawn as paths** — no font files, no `<text>`.
- **Stroke font** (`F` in the generator, inherited from upstream Mental): single-stroke engineered
  glyphs, square caps. Wordmark: cap 54, stroke 17u, tracking 9. Headers: cap 20, tracking 6.2.
  Release headers: cap 16/5. Buttons: cap 13.5/4, stroke 19u. Taglines: cap 13/6.

## Surfaces
- Panels: cut corners (opposite TL/BR, 12–16px), 2px border, ruler ticks at 1/12ths top+bottom.
- Hero 860×240, release banner 860×120, buttons h46 (BR corner cut 9), section headers h54 (V mark
  as tall as the cap), release headers h42, divider 260×22, card icons 40×40.
- Icons: hand-authored 40×40, stroke 2.2–2.6, square caps; cobalt for the subject, static gray for
  ground/secondary strokes. To add one, copy an existing icon file and edit — keep it to two colors
  and one idea.

## Regeneration
```bash
node project/scripts/generate-brand-assets.mjs all                          # hero, banner, buttons, divider, every header
node project/scripts/generate-brand-assets.mjs header faq "FAQ"             # one new/changed section header
node project/scripts/generate-brand-assets.mjs release-header fixes "FIXES"
node project/scripts/generate-brand-assets.mjs button download "DOWNLOAD LATEST" filled
```
New headers belong in the generator's `HEADERS` / `RELEASE_HEADERS` maps so `all` keeps them.
