package dev.createdtfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.compat.dynamictrees.DynamicTree;
import com.simibubi.create.content.kinetics.base.BlockBreakingKineticBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.kinetics.saw.TreeCutter;
import dev.createdtfix.Config;
import dev.createdtfix.Cracks;
import dev.createdtfix.ToolDir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stationary block breakers (drill, and add-on breakers that use Create's base class, such as
 * More Drill Heads). The stationary saw keeps its own path (DynamicTreeMixin).
 */
@Mixin(value = BlockBreakingKineticBlockEntity.class, remap = false)
public abstract class BlockBreakingKineticBlockEntityMixin {

	@Shadow
	protected BlockPos breakingPos;

	/**
	 * Catches the break in Create's base tick, before it reaches onBlockBroken. Add-ons that
	 * override onBlockBroken with their own break code (More Drill Heads) would otherwise skip
	 * the injection below and delete the tree with no drops.
	 */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/content/kinetics/base/BlockBreakingKineticBlockEntity;onBlockBroken(Lnet/minecraft/world/level/block/state/BlockState;)V"))
	private void createdtfix$cutDynamicTreeAnyBreaker(BlockBreakingKineticBlockEntity self, BlockState stateToBreak,
		Operation<Void> original) {
		if ((Object) self instanceof SawBlockEntity || !createdtfix$tryCut(stateToBreak))
			original.call(self, stateToBreak);
	}

	/** Other callers of Create's own onBlockBroken (for example the drill's super call). */
	@Inject(method = "onBlockBroken", at = @At("HEAD"), cancellable = true)
	private void createdtfix$cutDynamicTree(BlockState stateToBreak, CallbackInfo ci) {
		if (createdtfix$tryCut(stateToBreak))
			ci.cancel();
	}

	/** A Dynamic Trees branch is cut as a whole tree; drops land in front of the machine. */
	@Unique
	private boolean createdtfix$tryCut(BlockState stateToBreak) {
		if (!Config.on(Config.BREAKER_FIX) || !TreeCutter.canDynamicTreeCutFrom(stateToBreak.getBlock()))
			return false;
		Level level = ((BlockEntity) (Object) this).getLevel();
		if (level == null)
			return false;
		BlockPos cut = breakingPos;
		BlockPos self = ((BlockEntity) (Object) this).getBlockPos();
		ToolDir.set(Direction.getNearest(self.getX() - cut.getX(), self.getY() - cut.getY(), self.getZ() - cut.getZ()));
		new DynamicTree(cut).destroyBlocks(level, null, (dropPos, stack) -> {
			if (stack.isEmpty() || !level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))
				return;
			Vec3 v = Vec3.atCenterOf(cut);
			ItemEntity item = new ItemEntity(level, v.x, v.y, v.z, stack);
			item.setDefaultPickUpDelay();
			item.setDeltaMovement(Vec3.ZERO);
			level.addFreshEntity(item);
		});
		return true;
	}

	/** Draws the cracks on the visible middle of a thick trunk, not on its invisible shell. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;destroyBlockProgress(ILnet/minecraft/core/BlockPos;I)V"))
	private void createdtfix$cracksOnTrunk(Level level, int breakerId, BlockPos pos, int stage, Operation<Void> original) {
		original.call(level, breakerId, Cracks.visiblePos(level, pos, stage), stage);
	}

	/** Max 2 crack stages per step on Dynamic Trees branches, so the animation always shows. */
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"))
	private int createdtfix$visibleCracks(int value, int min, int max) {
		int step = Mth.clamp(value, min, max);
		if (!Config.on(Config.BREAK_CRACKS))
			return step;
		Level level = ((BlockEntity) (Object) this).getLevel();
		if (level != null && breakingPos != null
			&& TreeCutter.canDynamicTreeCutFrom(level.getBlockState(breakingPos).getBlock()))
			return Math.min(step, 2);
		return step;
	}
}
