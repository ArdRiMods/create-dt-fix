# Changelog

## 1.2.0 (not released yet)
- Mechanical Roller cuts Dynamic Trees with drops (it used to delete them with no drops).
- Add-on breakers that replace Create's break code with their own now cut Dynamic Trees with drops too (found in Create: More Drill Heads).
- Add-on rollers with their own break code (Create: Enchantable Machinery) also cut trees beside their path with drops.
- Break cracks now show on thick trunks and mushroom stems too (they were drawn on an invisible block).
- No more purple "missing texture" particles when a machine cuts a thick trunk.
- New switch `fallingTreeAnimation` (on by default): turn it off to skip the falling-tree animation for machine cuts, lighter for big tree farms.
- New switch `silkTouchMushroomStems` (off by default): machines drop Dynamic Trees Plus mushroom stems, as with a Silk Touch axe.

## 1.1.0 (2026-11-19)
- New config file `config/create_dt_fix-common.toml`: one on/off switch per fix, all on by default.
- Create-update safety: if a Create update changes code this mod needs, only that fix turns off (with a line in the log). The game no longer crashes at launch.
- If Create ships its own Dynamic Trees saw fix, this mod's saw fix turns off and the other fixes stay on.
- Works with any Create 6.0.x from 6.0.10 (was locked to 6.0.10).
- Page: new "For modpack makers", "Config" and "Tested with" sections.

## 1.0.1 (2026-11-17)
- New hand-made mod-list logo (replaces the AI-drawn logo from 1.0.0). No code changes.

## 1.0.0 (2026-11-16)
First release. Minecraft 1.21.1, NeoForge, Create 6.0.10, Dynamic Trees 1.7+.
- Re-enable Create's Mechanical Saw compat for Dynamic Trees (drops into storage).
- Drill, plough and add-on breakers that use Create's breaker code cut Dynamic Trees with drops.
- Trees fall away from the machine (animation only).
- Deployer with an axe: drops go to the deployer.
- Saws cut Dynamic Trees surface roots; axes cut roots at log speed.
- Create's vanilla tree cutter ignores Dynamic Trees branches (fixes trees that vanished with no drops).
- Break cracks always show on branches.
- Server-side only.
- Vibe coded: code by Claude (Anthropic AI), tested in game by the author.
