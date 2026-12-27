package dev.createdtfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.dtteam.dynamictrees.block.branch.TrunkShellBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * No purple particles. The invisible trunk shell blocks around trunks thicker than 8 have no
 * particle texture, so breaking one with particles shows the purple "missing texture". An axe
 * cut never shows it, but machine cuts do. Sends the bark particles of the trunk instead, or nothing
 * if the trunk is already gone (its own bark particles were sent by the cut).
 */
@Mixin(value = ServerLevel.class, remap = false)
public abstract class ServerLevelMixin {

	@Inject(method = "levelEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V",
		at = @At("HEAD"), cancellable = true)
	private void createdtfix$noPurpleParticles(Player player, int type, BlockPos pos, int data, CallbackInfo ci) {
		if (type != LevelEvent.PARTICLES_DESTROY_BLOCK)
			return;
		BlockState state = Block.stateById(data);
		if (!(state.getBlock() instanceof TrunkShellBlock shell))
			return;
		ci.cancel();
		ServerLevel self = (ServerLevel) (Object) this;
		TrunkShellBlock.ShellMuse muse = shell.getMuse(self, state, pos);
		if (muse != null)
			self.levelEvent(player, type, pos, Block.getId(muse.state()));
	}
}
