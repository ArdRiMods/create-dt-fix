package dev.createdtfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.compat.dynamictrees.DynamicTree;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour;
import com.simibubi.create.content.kinetics.saw.TreeCutter;
import dev.createdtfix.Config;
import dev.createdtfix.Cracks;
import dev.createdtfix.ToolDir;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Moving block breakers on contraptions (drill, roller, and add-on breakers that use Create's
 * base class, such as More Drill Heads). The saw has its own path (DynamicTreeMixin): its
 * shouldDestroyStartBlock skips destroyBlock for Dynamic Trees branches.
 */
@Mixin(value = BlockBreakingMovementBehaviour.class, remap = false)
public abstract class BlockBreakingMovementBehaviourMixin {

	/**
	 * Catches the break in Create's base class, before it reaches destroyBlock. Add-ons that
	 * override destroyBlock with their own break code (More Drill Heads, Create's roller) would
	 * otherwise skip the injection below and delete the tree with no drops.
	 */
	@WrapOperation(method = "tickBreaker", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/content/kinetics/base/BlockBreakingMovementBehaviour;destroyBlock(Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;Lnet/minecraft/core/BlockPos;)V"))
	private void createdtfix$cutDynamicTreeAnyBreaker(BlockBreakingMovementBehaviour self, MovementContext context,
		BlockPos pos, Operation<Void> original) {
		if (!createdtfix$tryCut(context, pos))
			original.call(self, context, pos);
	}

	/** Other callers of Create's own destroyBlock. */
	@Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
	private void createdtfix$cutDynamicTree(MovementContext context, BlockPos pos, CallbackInfo ci) {
		if (createdtfix$tryCut(context, pos))
			ci.cancel();
	}

	/** A Dynamic Trees branch is cut as a whole tree, with drops sent to contraption storage. */
	@Unique
	private boolean createdtfix$tryCut(MovementContext context, BlockPos pos) {
		Level world = context.world;
		if (!Config.on(Config.BREAKER_FIX) || !TreeCutter.canDynamicTreeCutFrom(world.getBlockState(pos).getBlock()))
			return false;
		ToolDir.setFromPositions(pos, context.position, context.motion);
		MovementBehaviour self = (MovementBehaviour) (Object) this;
		new DynamicTree(pos).destroyBlocks(world, null, (dropPos, stack) -> self.collectOrDropItem(context, stack));
		return true;
	}

	/** Draws the cracks on the visible middle of a thick trunk, not on its invisible shell. */
	@WrapOperation(method = "tickBreaker", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;destroyBlockProgress(ILnet/minecraft/core/BlockPos;I)V"))
	private void createdtfix$cracksOnTrunk(Level level, int breakerId, BlockPos pos, int stage, Operation<Void> original) {
		original.call(level, breakerId, Cracks.visiblePos(level, pos, stage), stage);
	}

	/** Max 2 crack stages per step on Dynamic Trees branches, so the animation always shows. */
	@Redirect(method = "tickBreaker", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"))
	private int createdtfix$visibleCracks(int value, int min, int max, MovementContext context) {
		int step = Mth.clamp(value, min, max);
		if (!Config.on(Config.BREAK_CRACKS))
			return step;
		BlockPos pos = NbtUtils.readBlockPos(context.data, "BreakingPos").orElse(null);
		if (pos != null && TreeCutter.canDynamicTreeCutFrom(context.world.getBlockState(pos).getBlock()))
			return Math.min(step, 2);
		return step;
	}
}
