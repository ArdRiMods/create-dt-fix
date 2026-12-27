# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A server-side-only NeoForge 1.21.1 mod (`create_dt_fix`) that makes Create 6.0.10 machines (saw, drill, deployer, add-on breakers) work with Dynamic Trees 1.7+. It is pure mixins: `CreateDtFix.java` is an empty `@Mod` entry point. Create and Dynamic Trees are `compileOnly` dependencies and are never bundled.

The project owner is a pack maker, not a Java programmer; the code is written by Claude and tested in game by the owner. There are no automated tests. Verification means building, then the owner tests in their pack.

## Build

- `./gradlew build`: the jar goes to `build/libs/`. Needs internet (ModDevGradle plus the Modrinth Maven for Create and Dynamic Trees). CI (`.github/workflows/build.yml`) runs exactly this on every push and PR.
- `./build.sh <jar-folder>`: offline javac build to `out/create_dt_fix-<ver>.jar`. The folder must hold the Create, Dynamic Trees, NeoForge client/universal, SRG client, FML loader and sponge-mixin jars (README "Building" lists them). The NeoForge client jar is put first on the classpath on purpose: its patched classes must shadow vanilla.

Versions live in `gradle.properties` (`mod_version`, `neo_version`, `create_version`, `dynamic_trees_version`). Java 21.

## Architecture

All behaviour is in `src/main/java/dev/createdtfix/mixin/`, registered in `src/main/resources/create_dt_fix.mixins.json` (`defaultRequire: 1`, so a missing injection target crashes at launch instead of silently doing nothing). Every mixin uses `remap = false`. A new mixin class must be added to that JSON list.

How the pieces fit:
- **`MixinPlugin`** (set as `plugin` in the mixins JSON) is the Create-update safety. Before each mixin is applied, it reads the original Create and Dynamic Trees class files (`getClassNode(name, false)`, no transformers) and checks every method, field and call that mixin needs. If one is missing, only that mixin is skipped, with a warning in the log. It also skips `DynamicTreeMixin` when Create's `isDynamicBranch` is no longer just `return false` (Create fixed it upstream). A new mixin, or a changed target, needs its entry in `MixinPlugin.FIXES`.
- **`Config`** is `config/create_dt_fix-common.toml` (COMMON, so pack makers ship it in `config/`). There is one switch per fix, all on by default, and each mixin reads its switch when it runs (`Config.on(...)`, which counts as "on" before the file loads). The saw fix and the `TreeCutterMixin` guard have no switch on purpose: turning them off only brings back trees vanishing with no drops. (A `sawFix` switch existed during 1.1.0 development and was removed: with it off, a moving saw stalled at a branch, because `SawMovementBehaviour.shouldDestroyStartBlock` skips `destroyBlock` for Dynamic Trees branches, and a stationary saw fell through to the breaker path and still cut the tree.)
- **`DynamicTreeMixin`** `@Overwrite`s Create's `compat.dynamictrees.DynamicTree`. Create ships it with the logic commented out; this restores it, based on Create PR #9898. This is the core saw/drill compat: it cuts the whole tree and gathers drops so Create routes them into contraption storage or onto the ground.
- **Breaker entry points** (`SawBlockEntityMixin`, `SawMovementBehaviourMixin`, `BlockBreakingKineticBlockEntityMixin`, `BlockBreakingMovementBehaviourMixin`, `RollerMovementBehaviourMixin`) send Dynamic Trees branches and roots down the compat path for stationary and moving breakers. The `Mth.clamp` redirects in the `tick` methods keep break cracks showing on branches.
  - The breaker mixins `@WrapOperation` the one call in Create's base classes (`tickBreaker` → `destroyBlock`, `tick` → `onBlockBroken`), so add-ons that override those methods with their own break code are covered too (Create: More Drill Heads does this, and Create's own roller did). The HEAD injections stay for other callers. The stationary saw is excluded from the `tick` wrap so it keeps its own path; the moving saw never reaches `destroyBlock` for branches (`SawMovementBehaviour.shouldDestroyStartBlock`).
  - The roller also breaks the blocks beside its path from its own `onBlockBroken`, outside `tickBreaker`, hence `RollerMovementBehaviourMixin`. It wraps the call in `onBlockBroken`, because Create: Enchantable Machinery's roller overrides `destroyBlock`.
- **`Cracks`** moves break cracks from an invisible `trunk_shell` (trunks with radius above 8) to the middle block of the trunk. Both breaker mixins wrap `Level.destroyBlockProgress` with it. Create's saws and roller use the same base code.
- **`ServerLevelMixin`** (`levelEvent`) replaces block-break particles of a `trunk_shell` (its model has no particle texture, so they are purple) with the bark particles of the trunk, or drops them if the trunk is gone. Seen in game on a piston-driven machine, never with an axe; what sends them was not proven (`Contraption.addBlocksToWorld` is the likely one), so the fix is at the one place all of them pass.
- **`MushroomStems`** gives `DynamicTreeMixin` a Silk Touch axe for Dynamic Trees Plus mushroom stem drops when `silkTouchMushroomStems` is on (DT+ is optional, so its class is looked up by name).
- **`ToolDir`** is a server-thread `ThreadLocal` handoff. A breaker mixin records which side of the tree faces the machine just before the cut, and the Dynamic Trees cut reads it once (`take`) so the falling-tree animation falls away from the machine. Always set it right before the cut; `take` clears it.
- **`BranchBlockMixin`** (`futureBreak`) sends deployer-with-axe drops to the deployer.
- **`BlockBehaviourMixin`** (`getDestroyProgress`) makes axes break surface roots at log speed.
- **`TreeCutterMixin`** (`isLog`) stops Create's vanilla tree cutter from treating Dynamic Trees branches as logs, which used to delete trees with no drops.

The mixin targets were checked against the real Create 6.0.10 and Dynamic Trees 1.7.2 jars. When you change a target or descriptor, check it against those jars' bytecode (`javap -c -p`) instead of guessing; Create's internals change between versions.

## Create version range

`neoforge.mods.toml` allows Create `[6.0.10,6.1)`. Within 6.0.x, `MixinPlugin` turns off only the fixes whose Create code changed, so a Create patch can't crash the game at launch. Create 6.1 or newer still stops the game, so the mod gets checked first (or retired, if Create merged the fix upstream). Don't widen the range without checking the new Create source and running `verify-mixin-targets`.

## Background and roadmap

From the original design chat (owner's notes, not in the repo):
- The bug: Create issue #9657 (confirmed; duplicates such as #10220 were reported on 6.0.10), also reported as Dynamic Trees #1216. Create's fix is PR #9898, which was not merged at the time.
- Only Minecraft 1.21.1 has the no-drops bug. Create 6.0.8 for 1.20.1 ships the Dynamic Trees saw compat active, so a 1.20.1 port would only bring the extras (falling trees, roots, deployer drops, break cracks). It is low priority, done only if users ask.
- Dynamic Trees has a Fabric 1.21.1 beta, so a Fabric port is possible if Create runs on Fabric 1.21.1 (not yet checked).
- The old "Dynamic Trees Create Compat" add-on does not work on Create 6 and must not be in the pack alongside this mod.

1.1.0 (2026-11-19): Create-update safety (`MixinPlugin`), the config file (`Config`), the Create range widened to `[6.0.10,6.1)`, and the "For modpack makers", "Config" and "Tested with" page sections. Tested in game by the owner.

1.2.0 (2026-12-27): roller and add-on breaker coverage, `fallingTreeAnimation` switch, `silkTouchMushroomStems` switch. All tested on a headless dev server on 2026-11-19 (stationary drill, piston-driven moving drill, roller, stationary saw, mushroom stems on and off, animation on and off, and a control run with `breakerFix` off where the roller deleted the tree with no wood). Tested in game by the owner on 2026-12-26 and 2026-12-27, with three fixes added after the first round: cracks on thick trunks (`Cracks`), no purple particles (`ServerLevelMixin`), and Enchantable Machinery's roller beside its path. More Drill Heads coverage is from reading its bytecode only; it was not run.

Planned for later:
- Auto-replant. After a machine cuts a tree at its lowest branch, take one seed of that tree from the drops (never a free seed) and plant it (`TreeHelper.findRootNode`, `Species.getSeedStack`, `Species.plantSapling`). The config default is off. Dev-server finding: the rooty soil is already gone (back to dirt) within seconds of the cut, so replant must plant on the dirt, not wait for rooty soil.
- In-game control per machine: shift + right-click with an empty hand (Create's wrench uses shift + right-click) to switch between "replant" and "clear forest", with an action-bar message. A moving contraption can't be clicked, so the mode is set before assembly. Storing it is a small piece of saved data, so the page should then say "no blocks or items", not "no saved data".

Research notes (2026-11-19, from issue trackers and bytecode):
- Sable / Create Aeronautics "Recursive update" crashes and tick freezes through `ChunkTreeHelper.getStateSafe` (Dynamic Trees #1173; Sable #1113, #843, #1162): every log was Sable 1.2.2. Sable 2.x passes a fake single-block getter (`PhysicsColliderBlockGetter`) to shape code, so it is fixed upstream. A guard in `ChunkTreeHelper.canAccessStateSafely` for Sable's `LevelAccelerator` (use `getChunkNow`) would only help packs stuck on old Aeronautics: low priority.
- Slice & Dice #246 (lost Dynamic Trees sapling/seed recipes) is 1.20-only. On 1.21.1, Dynamic Trees ships them as normal recipe data.
- Create's saw already skips `minecraft:saplings`, and Dynamic Trees and all add-ons in the owner's pack put their saplings in that tag, so Create #2946 should not happen. The harvester also ignores Dynamic Trees saplings (not `BushBlock` or `SpecialPlantable`), but clears Dynamic Trees leaves like vanilla leaves.
- The harvester treats any block with an `age` property at max as a crop. Dynamic Trees fruit uses vanilla `age` (0-3), so the harvester should already pick ripe fruit and reset it to age 0. No code expected.
- Create's Tree Fertilizer accepts Dynamic Trees saplings (bonemealable and tagged) and grows them in a fake "dream world", then copies the blocks over. Result unknown.

Not yet tested in game; each needs the owner's test before any code is written:
- Mechanical Harvester on Dynamic Trees fruit (apples, add-on fruit and nut trees). Expected to work already.
- A saw contraption passing over a planted Dynamic Trees sapling (old Create #2946). Expected to work already.
- Create's Tree Fertilizer on a Dynamic Trees sapling.
- A piston or gantry moving a branch or rooty soil
- Create Aeronautics (Sable 2.x) contraptions cutting trees (Dynamic Trees #1216)
- A stress test in a copy of ATM10 (about 500 mods)

## Skills

Project skills in `.claude/skills/`:
- `deploy-test`: build, then copy the jar into a Prism instance (default `MegaPack2_BUP`), replacing old copies.
- `log-triage`: find mixin, Create and Dynamic Trees failures in an instance's `latest.log` and newest crash report.
- `verify-mixin-targets`: use javap to check every mixin target against the Create and Dynamic Trees jars. Run before every release and after dependency updates.

## Releases and metadata

- Bump the version only in `gradle.properties` (`mod_version`). `src/main/resources/META-INF/neoforge.mods.toml` has `version = "${mod_version}"`, which `processResources` (Gradle `expand`) and `build.sh` (sed) fill in. Because Gradle `expand` is Groovy templating, a literal `$` in that file must be escaped as `\$`.
- Releases update `CHANGELOG.md`. `README.md` (GitHub), `MODRINTH.md` (the Modrinth page, with absolute image URLs) and `CURSEFORGE.md` (the CurseForge page: like `MODRINTH.md`, but without Modrinth links and Modrinth's AI label) hold mostly the same content and should be kept in sync.
- User-facing text uses short, plain sentences, and the "vibe coded" credit to Claude stays in the README, MODRINTH page and mods.toml `credits`.
- `docs/` and `src/main/resources/icon.png` are hand-made by the owner (no AI); don't regenerate them.
