package pl.poryroku;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

public class Sniezyca {
	private static int tiki = 0;
	private static long ostatniDzien = -1;

	static boolean naDworze(ServerLevel swiat, BlockPos pos) {
		return PoryRoku.zima(swiat.getServer()) && swiat.dimension() == Level.OVERWORLD
				&& swiat.isRaining() && swiat.canSeeSky(pos.above()) && !PoryRoku.pustynia(swiat, pos);
	}

	static void rejestruj() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (++tiki < 20) return;
			tiki = 0;
			boolean zima = PoryRoku.zima(server);
			boolean wiosna = PoryRoku.dzienRoku(server) / 20 == 0;
			ServerLevel overworld = server.overworld();

			// każdego dnia zimy 40% szans na śnieżycę (5 minut)
			long dzien = overworld.getOverworldClockTime() / 24000L;
			if (zima && dzien != ostatniDzien) {
				ostatniDzien = dzien;
				if (overworld.getRandom().nextFloat() < 0.4F) {
					server.getCommands().performPrefixedCommand(
							server.createCommandSourceStack().withSuppressedOutput(), "weather rain 6000");
				}
			}

			for (ServerPlayer gracz : server.getPlayerList().getPlayers()) {
				ServerLevel swiat = (ServerLevel) gracz.level();
				if (swiat.dimension() != Level.OVERWORLD) continue;

				if (naDworze(swiat, gracz.blockPosition()) && !gracz.isCreative() && !gracz.isSpectator()) {
					gracz.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false));
					swiat.sendParticles(ParticleTypes.SNOWFLAKE, gracz.getX(), gracz.getY() + 1.5, gracz.getZ(),
							150, 4.0, 2.0, 4.0, 0.05);
				}

				// zima: śnieg przybywa, wiosna: topnieje. Tylko kilka miejsc na sekundę
				if (zima && swiat.isRaining()) zmienSnieg(swiat, gracz.blockPosition(), true);
				if (wiosna) zmienSnieg(swiat, gracz.blockPosition(), false);
			}
		});
	}

	private static void zmienSnieg(ServerLevel swiat, BlockPos srodek, boolean pada) {
		RandomSource los = swiat.getRandom();
		for (int i = 0; i < (pada ? 20 : 60); i++) {
			BlockPos pos = swiat.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
					srodek.offset(los.nextInt(65) - 32, 0, los.nextInt(65) - 32));
			if (PoryRoku.pustynia(swiat, pos)) continue;
			BlockState tu = swiat.getBlockState(pos);
			if (pada) {
				if (tu.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(swiat, pos)) {
					swiat.setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
				} else if (tu.is(Blocks.SNOW) && tu.getValue(BlockStateProperties.LAYERS) < 3) {
					swiat.setBlockAndUpdate(pos, tu.setValue(BlockStateProperties.LAYERS,
							tu.getValue(BlockStateProperties.LAYERS) + 1));
				}
			} else if (swiat.getBiome(pos).value().warmEnoughToRain(pos, swiat.getSeaLevel())) {
				if (tu.is(Blocks.SNOW)) swiat.removeBlock(pos, false);
				else if (swiat.getBlockState(pos.below()).is(Blocks.SNOW)) swiat.removeBlock(pos.below(), false);
			}
		}
	}
}
