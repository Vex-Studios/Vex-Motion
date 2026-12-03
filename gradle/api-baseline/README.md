# API binary-compatibility baseline

`api-4.0.0.jar` is the built output of the `:api` module at API **4.0.0**, the
surface after the move from upstream Mental's `me.vexmc.mental.api` to
`lat.vex.motion.api` (a deliberate clean break: no server used the old package).
It is the frozen reference the `apiCompat` gate (`modules/api/build.gradle.kts`)
compares every build's `:api` jar against.

## Policy

The public API surface (`lat.vex.motion.api.*`) may only **grow**. `apiCompat`
runs japicmp with `--error-on-binary-incompatibility`, so the build **fails**
on any binary-incompatible change — a removed class, a removed or re-signed
method. Additive changes are binary compatible and pass. `apiCompat` is wired
into `check`, so `./gradlew build` enforces it.

## Provenance / how it was produced

```bash
./gradlew :api:jar
cp modules/api/build/libs/api-<plugin-version>.jar gradle/api-baseline/api-4.0.0.jar
```

- Baseline sha256: `91074036b8b8b5be47c4f5cb933f1e097e56b5b3e825edb572cf7a7601afb06f`
- Tool: japicmp (version in `gradle/libs.versions.toml`), run via JavaExec.

## When to bump the baseline

When a release intentionally ships an additive API surface and you want that
surface to become the new floor, rebuild this jar from that release tag and
update the file name referenced in `modules/api/build.gradle.kts` and this
README. Never rebuild it to "make the gate pass" for a removal — that would
defeat the gate (a removal needs a new major API version, as 4.0.0 was).
