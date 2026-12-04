<p align="center">
  <img src="project/assets/hero.svg" width="860" alt="VexMotion — classic combat, engineered">
</p>

<p align="center">
  <a href="../../releases/latest"><img src="project/assets/buttons/download.svg" height="46" alt="Download latest"></a>
  &nbsp;&nbsp;
  <a href="../../releases"><img src="project/assets/buttons/releases.svg" height="46" alt="All releases"></a>
</p>

<p align="center">
  <b>Classic 1.7.10 combat for modern Paper and Folia.</b><br>
  Golden-era hits, knockback and combos, fair at any ping and friendly to anticheats.<br>
  <sub>Paper 1.9.4 → 26.x · Folia · Java 8+ · no dependencies</sub>
</p>

<br>

<table>
<tr>
<td width="33%" valign="top">
<img src="project/assets/icons/knockback.svg" width="36" alt=""><br>
<b>Precision-tuned knockback</b><br>
The real 1.7.10 formula or the modern one, with presets for both.
</td>
<td width="33%" valign="top">
<img src="project/assets/icons/hitreg.svg" width="36" alt=""><br>
<b>Hits land sooner</b><br>
Attacks register the moment they arrive, without waiting for the next tick.
<a href="#faster-than-vanilla">How?</a>
</td>
<td width="33%" valign="top">
<img src="project/assets/icons/latency.svg" width="36" alt=""><br>
<b>Fair at any ping</b><br>
The same knockback and combos at 5&nbsp;ms or 150&nbsp;ms, all server-authoritative.
</td>
</tr>
<tr>
<td width="33%" valign="top">
<img src="project/assets/icons/jar.svg" width="36" alt=""><br>
<b>One jar, every server</b><br>
Every Paper build from 1.9.4 to 26.x plus Folia, with no startup flags.
</td>
<td width="33%" valign="top">
<img src="project/assets/icons/ruleset.svg" width="36" alt=""><br>
<b>The 1.8 ruleset, if you want it</b><br>
Old armour, no attack cooldown, 1.8 crits, sword blocking and more. All off by default.
</td>
<td width="33%" valign="top">
<img src="project/assets/icons/gui.svg" width="36" alt=""><br>
<b>Run it from in-game</b><br>
<code>/vexmotion</code> opens a menu to flip modules and switch presets live.
</td>
</tr>
</table>

## Quick start

1. Download `VexMotion-<version>.jar` from [the latest release](../../releases/latest).
2. Put it in your server's `plugins/` folder.
3. Restart. The defaults are the classic combat, so there is nothing to set up.

Settings are created in `plugins/VexMotion/`, one documented file per topic. Coming from
Battle Motion or Mental? Your old folder is copied over on first boot and left untouched as a
backup. An old single-file config is migrated too: your values become `profiles/custom.yml`
and the original is kept as `config-v1-backup.yml`.

## Knockback

VexMotion ships two complete knockback formulas, both fully tunable:

- **Legacy** is the true 1.7.10 formula: sprint resets, residual stacking, era verticals.
- **Modern** is the current vanilla formula, with the same set of knobs.

The profile is one server-wide setting, picked in-game or in `knockback.yml`.

| Preset | The feel |
|---|---|
| `signature` | VexMotion's own tuning, close to `mmc`. The recommended default for 1.8-style PvP. |
| `lunar` | The archived Lunar Network values: a lighter, floatier trade. |
| `badlion` | The classic Badlion feel, with firm horizontals and honest verticals. |
| `velt` | A modern practice-server tuning, snappy and consistent. |

Also in `profiles/legacy/`: `kohi`, `minehq`, `mmc`, `legacy-1.7`, `legacy-1.8` and `custom`
(yours to edit). In `profiles/modern/`: `modern-vanilla`, `modern-uplift`, `modern-combo` and
`ct8c`. Every knob is explained in [knockback profiles](project/docs/knockback-profiles.md).

<a id="faster-than-vanilla"></a>
## Faster than vanilla

Vanilla waits twice: the attack queues for the next tick, then the knockback waits for the next
entity-tracker pulse. That is 10 to 50 ms before the victim feels anything, on top of ping.
VexMotion removes both waits:

- Attacks are read on the network thread the moment they arrive and checked against per-tick
  snapshots, so hits keep registering at full speed even when TPS drops.
- The knockback and hurt animations are sent straight away, one leg earlier than vanilla. On
  1.19.4+ they travel in one packet bundle, so the knock and the flinch never split.
- Damage still runs on the main thread through the full vanilla event chain, with the same
  math, so the early knockback and the real result always agree.

The full pipeline is in [fast path](project/docs/fast-path.md).

## In-game menu

`/vexmotion` (also `/battlemotion`, `/mental`, `/mtl`) opens the management menu, for
operators by default.

- **Dashboard:** one tile per area (Combat Engine, Era Rules, Sustain & Potions, Effects &
  Loot, Server & Diagnostics), each two clicks from any setting.
- **Modules:** flip any module live; right-click one to tune its values.
- **Preset Gallery:** browse and apply knockback profiles and combat-effects tunes.
- **Combat Presets:** apply a whole ruleset at once: Combat Test 8c, classic 1.7, or vanilla.

Changes apply immediately, and `/vexmotion reload` re-reads the files. Your hand-edited YAML
is never rewritten: in-game changes are kept in a separate overlay.

## Configuration

| File | What it controls |
|---|---|
| `config.yml` | Module toggles (including the 1.8 and Combat Test 8c rules), the Vex Client link, debug, anticheat. |
| `knockback.yml` | The selected knockback profile. |
| `profiles/` | The preset library (`legacy/` and `modern/`); add your own here. |
| `bundles/` | Rules bundles that apply a whole ruleset (`ct8c`, `signature`, `vanilla`). |
| `hit-registration.yml` | Hit registration, the fast path and reach validation. |
| `latency-compensation.yml` | Ping measurement and latency correction. |
| `combo.yml` | The combo solver. |
| `loadout.yml` | Off-hand and crafting restrictions, era hitboxes and reach. |
| `effects.yml` + `effects/presets/` | Combat effects and their presets. |
| `pots.yml` | Splash-potion utilities. |
| `drop-protection.yml` | Loot protection. |

## The 1.8 ruleset

VexMotion always handles hit delivery and knockback. Everything below is opt-in and off by
default:

| Family | What turning it on does |
|---|---|
| **Damage** | 1.8 armour strength and durability, old critical hits, old tool durability, sword blocking. |
| **Combat Cadence** | Removes the 1.9 attack cooldown, sweep attacks and swing sounds. |
| **Sustain** | 1.8 golden apples, potion values and durations, old regen, no ender-pearl cooldown. |
| **Loadout** | Off-hand and crafting restrictions, era hitboxes and reach. |
| **Combo Solver** | Holds the sweet-spot combo distance on a fresh knock; optional reach handicap. |
| **Potions** | `/potfill` and steep-throw instant pots. |
| **Combat Effects** | Hit sounds and particles, damage indicators, death effects. |
| **Loot Protection** | A slain player's drops are reserved for the killer until they expire. |

A port of Mojang's *Combat Test 8c* snapshot ships as more opt-in modules (reworked shields,
charged attacks, per-weapon attack speeds and more), with a matching `ct8c` knockback profile.

> Running another combat-rules plugin? Turn each rule on in only one of them, or it applies twice.

## FAQ

<details>
<summary><b>Does it work with anticheats?</b></summary>

Yes. Combat is server-authoritative, so movement-prediction anticheats verify it cleanly. When
one is detected, VexMotion turns off its packet-level fast path and stays correct.
</details>

<details>
<summary><b>Do players need a mod or a specific client?</b></summary>

No. Everything is server-side; vanilla clients, Lunar, Badlion and 1.7-animation mods all work.
Players on the Vex Client also get a few extras on their HUD, such as notifications and match
data from your other plugins; `/vexmotion clients` lists who is on it.
</details>

<details>
<summary><b>Can I keep modern 1.9+ combat and only fix knockback?</b></summary>

Yes, that is the default install. Out of the box VexMotion only changes knockback, hit
registration and latency fairness.
</details>

<details>
<summary><b>Does it replace OldCombatMechanics?</b></summary>

It can. The optional ruleset covers the same rules, plus hit delivery and knockback, which OCM
does not touch.
</details>

<details>
<summary><b>Something feels off. How do I debug it?</b></summary>

`/vexmotion debug subscribe` streams what VexMotion sees (hits, knocks, sprint reads) to your
chat. The **Debug** screen in `/vexmotion` has the same thing under *Stream to my chat*.
</details>

## Compatibility

- **Server:** Paper 1.9.4 → 26.x, and Folia
- **Java:** 8 or newer, whatever your server already runs; no flags
- **Dependencies:** none (PlaceholderAPI optional)

One jar covers the whole range: newer JVMs load the Java 17 build and older ones a Java 8 build
packed into the same file. On 1.9.4 to 1.10.2 a few trajectory self-tests are skipped, because
those servers do not simulate offline players' motion; gameplay is unaffected.

## For developers

The public API is `lat.vex:vexmotion-api` (package `lat.vex.motion.api`), attached to every
release. It covers combo events, a combat-state query service, capability discovery, knockback
outcome control and per-attacker hit-timing overrides. See the
[integration surface](project/docs/api-gen3-integration-surface.md),
[rulings](project/docs/api-gen3-rulings.md) and
[timing overrides](project/docs/api-timing-overrides.md).

The `VexClient` class (package `lat.vex.motion.api.client`) tells which players joined with the
Vex Client and sends notifications and match data to their HUD. The protocol, its limits and
what it never does are in [Vex Client link](project/docs/VEX-CLIENT-LINK.md).

```bash
./gradlew build                  # unit tests and compatibility gates
./gradlew integrationTestMatrix  # every supported server, live
```

Modules: `api` · `kernel` (pure-JDK combat model) · `platform` · `core` (the plugin) ·
`compat-folia` · `tester` (live-server harness). More in [fast path](project/docs/fast-path.md),
[combo hold](project/docs/combo-hold.md), [legacy tier](project/docs/legacy-combat.md) and
[research](project/docs/research/).

## Credits and license

VexMotion is a fork of **[Mental](https://github.com/owengregson/Mental)** by **Owen Gregson**
(MIT), adapted for the Vex Client ecosystem. The combat model, knockback engine and
hit-registration work are his; his copyright is kept in [`LICENSE`](LICENSE), the fork notice
in [`NOTICE`](NOTICE) and third-party components in
[`THIRD-PARTY-NOTICES.md`](project/THIRD-PARTY-NOTICES.md).

Licensed under [MIT](LICENSE). No usage statistics are sent.

<br>

<p align="center">
  <img src="project/assets/divider.svg" height="22" alt="">
</p>

<p align="center"><sub><b>VexMotion</b> by <a href="https://github.com/Vex-Studios">Vex Studios</a></sub></p>
