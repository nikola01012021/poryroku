package pl.poryroku.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.poryroku.PoryRoku;

@Mixin(CropBlock.class)
public class UprawyMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void zimaBezWzrostu(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (level.dimension() != Level.OVERWORLD || !PoryRoku.zima(level.getServer())
				|| PoryRoku.pustynia(level, pos)) return;
		// szklarnia: szklany blok do 10 kratek nad uprawą
		for (int y = 1; y <= 10; y++) {
			if (level.getBlockState(pos.above(y)).getBlock() instanceof TransparentBlock) return;
		}
		ci.cancel();
	}
}
