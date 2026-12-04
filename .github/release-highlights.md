<!-- v1.1.0-beta.1 -->
- The plugin is now called VexMotion, part of the Vex Client ecosystem. Combat behaviour
  (knockback, damage, hit registration, presets) is unchanged.
- Use `/vexmotion`; `/battlemotion`, `/mental` and `/mtl` still work as aliases.
- Settings live in `plugins/VexMotion/`. Your `plugins/BattleMotion/` folder (or
  `plugins/Mental/`) is copied over automatically on first boot and the old folder is left
  untouched as a backup. Remove the old BattleMotion jar when you install this one.
- Permissions are now `vexmotion.command.use`, `.reload`, `.debug` and
  `vexmotion.pots.fill`. Existing `battlemotion.*` and `mental.*` grants keep working.
- Preset and bundle files you never edited pick up the new wording on first boot; files
  you edited are left exactly as they are.
- The jar is now `VexMotion-<version>.jar`, with new Vex artwork across the README and
  release notes.
- No usage statistics are sent: the bStats hook stays off until VexMotion has its own
  bStats id.
- Players on the Vex Client are recognised when they join: their client is told whether
  classic combat is in force, and other plugins can show them notifications and match data.
  `/vexmotion clients` lists who is linked; `client-link` in `config.yml` turns it off. Other
  clients are not affected and combat does not change.
- For plugin developers: the API moved to `lat.vex:vexmotion-api` 4.1.0 (package
  `lat.vex.motion.api`, entry point `VexMotion.get()`), with the new `VexClient` class for
  the Vex Client link. Plugins built against the old `me.vexmc.mental` API need a recompile.
- Paper 26.2 and 26.3 are recognised and supported.
