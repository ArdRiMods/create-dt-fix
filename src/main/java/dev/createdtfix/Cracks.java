package dev.createdtfix;

import com.dtteam.dynamictrees.block.branch.TrunkShellBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Trunks thicker than 8 have invisible trunk shell blocks around their middle block. Machines
 * often break a shell first, and Minecraft does not draw break cracks on invisible blocks.
 */
public final class Cracks {
	private Cracks() {}

	/** Where to draw the cracks: the middle of the trunk for a trunk shell, else the same block. */
	public static BlockPos visiblePos(Level level, BlockPos pos, int stage) {
		if (stage < 0 || pos == null || !Config.on(Config.BREAK_CRACKS)) // stage -1 removes the cracks by id
			return pos;
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof TrunkShellBlock shell))
			return pos;
		TrunkShellBlock.ShellMuse muse = shell.getMuse(level, state, pos);
		return muse != null ? muse.pos() : pos;
	}
}
