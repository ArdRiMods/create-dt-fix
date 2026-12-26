package dev.createdtfix;

import com.dtteam.dynamictrees.block.branch.BranchBlock;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * silkTouchMushroomStems: Dynamic Trees Plus mushroom stems only drop with Silk Touch (same as
 * vanilla stems), and a machine cuts with no tool, so they drop nothing. With the switch on, a
 * machine cut of a mushroom uses a Silk Touch axe for the stem drops only. Caps are unchanged.
 * Dynamic Trees Plus is optional, so its class is looked up by name.
 */
public final class MushroomStems {
	private static final String MUSHROOM_BRANCH = "com.dtteam.dynamictreesplus.block.mushroom.MushroomBranchBlock";
	private static Class<?> mushroomBranch;
	private static boolean looked;

	private MushroomStems() {}

	/** The tool for the stem drops: a Silk Touch axe for mushrooms (switch on), else no tool. */
	public static ItemStack toolFor(Level level, BranchBlock branch) {
		if (!Config.on(Config.SILK_TOUCH_MUSHROOM_STEMS) || !isMushroom(branch))
			return ItemStack.EMPTY;
		ItemStack axe = new ItemStack(Items.NETHERITE_AXE);
		axe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		return axe;
	}

	private static boolean isMushroom(BranchBlock branch) {
		if (!looked) {
			looked = true;
			try {
				mushroomBranch = Class.forName(MUSHROOM_BRANCH, false, branch.getClass().getClassLoader());
			} catch (Throwable t) {
				mushroomBranch = null; // Dynamic Trees Plus not installed
			}
		}
		return mushroomBranch != null && mushroomBranch.isInstance(branch);
	}
}
