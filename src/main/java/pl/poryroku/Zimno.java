package pl.poryroku;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class Zimno {
	// ile sekund na mrozie ma każdy gracz
	private static final Map<UUID, Integer> MROZ = new HashMap<>();
	private static int tiki = 0;

	static void rejestruj() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// sprawdzamy tylko raz na sekundę, żeby nie obciążać laptopa
			if (++tiki < 20) return;
			tiki = 0;
			boolean zima = PoryRoku.dzienRoku(server) / 20 == 3;

			for (ServerPlayer gracz : server.getPlayerList().getPlayers()) {
				ServerLevel swiat = (ServerLevel) gracz.level();
				if (!zima || swiat.dimension() != Level.OVERWORLD || !gracz.isAlive()
						|| gracz.isCreative() || gracz.isSpectator()
						|| PoryRoku.pustynia(swiat, gracz.blockPosition())) {
					MROZ.remove(gracz.getUUID());
					continue;
				}
				// w śnieżycy marzniemy dwa razy szybciej
				int kroki = Sniezyca.naDworze(swiat, gracz.blockPosition()) ? 2 : 1;
				for (int k = 0; k < kroki; k++) {
					int mroz = MROZ.getOrDefault(gracz.getUUID(), 0);
					// przy ogniu ogrzewamy się 5 razy szybciej niż marzniemy
					mroz = cieplo(swiat, gracz.blockPosition()) ? Math.max(0, mroz - 5) : Math.min(70, mroz + 1);
					MROZ.put(gracz.getUUID(), mroz);

					if (mroz == 30) {
						gracz.sendSystemMessage(Component.literal("Robi ci się zimno. Ogrzej się!"));
					}
					if (mroz >= 60 && mroz % 4 == 0) {
						gracz.hurtServer(swiat, swiat.damageSources().freeze(), 1.0F);
					}
					// licznik stoi na 70, więc dalsze obrażenia liczymy osobno
					if (mroz == 70) {
						MROZ.put(gracz.getUUID(), 62);
					}
				}
			}
		});
	}

	private static boolean cieplo(ServerLevel swiat, BlockPos srodek) {
		for (BlockPos pos : BlockPos.betweenClosed(srodek.offset(-4, -2, -4), srodek.offset(4, 2, 4))) {
			BlockState blok = swiat.getBlockState(pos);
			if (blok.is(Blocks.FIRE) || blok.is(Blocks.SOUL_FIRE)) return true;
			boolean grzeje = blok.is(Blocks.CAMPFIRE) || blok.is(Blocks.SOUL_CAMPFIRE)
					|| blok.is(Blocks.FURNACE) || blok.is(Blocks.SMOKER) || blok.is(Blocks.BLAST_FURNACE);
			if (grzeje && blok.getValue(BlockStateProperties.LIT)) return true;
		}
		return false;
	}
}
