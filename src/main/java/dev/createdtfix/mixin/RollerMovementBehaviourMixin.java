package dev.createdtfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.compat.dynamictrees.DynamicTree;
import com.simibubi.create.content.contraptions.actors.roller.RollerMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.saw.TreeCutter;
import dev.createdtfix.Config;
import dev.createdtfix.ToolDir;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Create's roller breaks blocks with its own code (BlockHelper.destroyBlock) before calling
 * Create's breaker code, so a Dynamic Trees branch was broken as a plain block and the tree
 * vanished with no drops. The roller also breaks the blocks beside its path from onBlockBroken,
 * which never goes through tickBreaker, so it needs its own hook.
 */
@Mixin(value = RollerMovementBehaviour.class, remap = false)
public abstract class RollerMovementBehaviourMixin {

	/**
	 * Blocks beside the path. Caught before destroyBlock, because add-on rollers that override it
	 * (Create: Enchantable Machinery) break the block with their own code before calling Create's.
	 */
	@WrapOperation(method = "onBlockBroken", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/content/contraptions/actors/roller/RollerMovementBehaviour;destroyBlock(Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;Lnet/minecraft/core/BlockPos;)V"))
	private void createdtfix$cutDynamicTreeBesidePath(RollerMovementBehaviour self, MovementContext context,
		BlockPos pos, Operation<Void> original) {
		if (!createdtfix$tryCut(context, pos))
			original.call(self, context, pos);
	}

	/** Other callers of Create's own roller destroyBlock. */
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
}
