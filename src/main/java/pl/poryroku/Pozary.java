package pl.poryroku;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;

public class Pozary {
	private static final class Pozar {
		final ServerLevel swiat;
		final BlockPos srodek;
		int tiki = 0;

		Pozar(ServerLevel swiat, BlockPos srodek) {
			this.swiat = swiat;
			this.srodek = srodek;
		}
	}

	private static final List<Pozar> POZARY = new ArrayList<>();

	static void rejestruj() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> POZARY.clear());

		ServerEntityEvents.ENTITY_LOAD.register((byt, swiat) -> {
			if (byt instanceof LightningBolt && PoryRoku.dzienRoku(swiat.getServer()) / 20 == 1) {
				POZARY.add(new Pozar(swiat, byt.blockPosition()));
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> POZARY.removeIf(Pozary::tik));
	}

	// zwraca true, gdy pożar się skończył
	private static boolean tik(Pozar p) {
		p.tiki++;
		if (p.tiki == 2) {
			// piorunochron chroni przed pożarem
			if (p.swiat.getBlockState(p.srodek).getBlock() instanceof LightningRodBlock
					|| p.swiat.getBlockState(p.srodek.below()).getBlock() instanceof LightningRodBlock) {
				return true;
			}
			podpal(p);
		}
		boolean koniec = p.tiki >= 20 * 60;
		// co pół sekundy gasimy ogień, który uciekł dalej niż 3 bloki
		if (p.tiki % 10 == 0 || koniec) {
			for (BlockPos pos : BlockPos.betweenClosed(p.srodek.offset(-6, -6, -6), p.srodek.offset(6, 6, 6))) {
				int odleglosc = Math.max(Math.abs(pos.getX() - p.srodek.getX()),
						Math.max(Math.abs(pos.getY() - p.srodek.getY()), Math.abs(pos.getZ() - p.srodek.getZ())));
				if ((koniec || odleglosc > 3) && p.swiat.getBlockState(pos).is(Blocks.FIRE)
						&& !p.swiat.getBlockState(pos.below()).is(Blocks.NETHERRACK)) {
					p.swiat.removeBlock(pos, false);
				}
			}
		}
		return koniec;
	}

	private static void podpal(Pozar p) {
		for (BlockPos pos : BlockPos.betweenClosed(p.srodek.offset(-3, -2, -3), p.srodek.offset(3, 2, 3))) {
			// sucha trawa zapala się w połowie miejsc
			if (p.swiat.getBlockState(pos).isAir() && p.swiat.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
					&& p.swiat.getRandom().nextFloat() < 0.5F) {
				p.swiat.setBlockAndUpdate(pos, BaseFireBlock.getState(p.swiat, pos));
			}
		}
	}
}
