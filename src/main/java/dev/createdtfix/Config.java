package dev.createdtfix;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/create_dt_fix-common.toml. One switch per fix, all on by default.
 * The saw fix has no switch: turning it off could only bring the no-drops bug back. It turns
 * itself off when Create ships its own fix (MixinPlugin).
 * Read at the moment a fix runs, so a change applies without a restart
 * (NeoForge reloads the file when it is saved).
 */
public final class Config {
	private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

	public static final ModConfigSpec.BooleanValue BREAKER_FIX = B
		.comment("Drill, plough and add-on breakers that use Create's breaker code cut a whole Dynamic Tree, with drops.")
		.define("breakerFix", true);

	public static final ModConfigSpec.BooleanValue FALL_AWAY = B
		.comment("A tree cut by a machine falls away from the machine. Off: it falls in a random direction.")
		.define("fallAwayFromMachine", true);

	public static final ModConfigSpec.BooleanValue DEPLOYER_DROPS = B
		.comment("A deployer with an axe gets the drops of the tree it cuts.")
		.define("deployerDrops", true);

	public static final ModConfigSpec.BooleanValue SAW_CUTS_ROOTS = B
		.comment("Saws cut Dynamic Trees surface roots (a moving saw no longer stops at a root).")
		.define("sawCutsRoots", true);

	public static final ModConfigSpec.BooleanValue AXE_ROOT_SPEED = B
		.comment("Axes cut Dynamic Trees surface roots at log speed.")
		.define("axeRootSpeed", true);

	public static final ModConfigSpec.BooleanValue BREAK_CRACKS = B
		.comment("Break cracks always show on branches while a machine cuts them.")
		.define("breakCracks", true);

	public static final ModConfigSpec.BooleanValue FALLING_TREE_ANIMATION = B
		.comment("A tree cut by a machine plays the falling-tree animation (no drops, animation only).",
			"Off: the tree is gone at once. Saves an entity and a packet per tree, for big tree farms.")
		.define("fallingTreeAnimation", true);

	public static final ModConfigSpec.BooleanValue SILK_TOUCH_MUSHROOM_STEMS = B
		.comment("Machines cut Dynamic Trees Plus mushroom stems as if with a Silk Touch axe, so the stems drop.",
			"Off: no stems drop, the same as plain Create on vanilla huge mushrooms. Caps are not changed.")
		.define("silkTouchMushroomStems", false);

	public static final ModConfigSpec SPEC = B.build();

	private Config() {}

	/** The switch's value, or "on" if the config file is not loaded yet. */
	public static boolean on(ModConfigSpec.BooleanValue value) {
		return !SPEC.isLoaded() || value.get();
	}
}
