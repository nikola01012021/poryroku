package pl.poryroku;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

public class Kaluze {
	// położenie wody i dzień, w którym powstała
	private static final Map<BlockPos, Long> WODA = new HashMap<>();
	private static int tiki = 0;

	static void rejestruj() {
		ServerLifecycleEvents.SERVER_STARTED.register(Kaluze::wczytaj);
		ServerLifecycleEvents.SERVER_STOPPING.register(Kaluze::zapisz);

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (++tiki < 40) return;
			tiki = 0;
			ServerLevel swiat = server.overworld();
			long dzien = swiat.getOverworldClockTime() / 24000L;

			// kałuże wysychają po 3 dniach
			boolean zmiana = WODA.entrySet().removeIf(w -> {
				if (dzien - w.getValue() < 3 || !swiat.isLoaded(w.getKey())) return false;
				if (swiat.getBlockState(w.getKey()).is(Blocks.WATER)) swiat.removeBlock(w.getKey(), false);
				return true;
			});

			if (PoryRoku.dzienRoku(server) / 20 == 0) {
				RandomSource los = swiat.getRandom();
				for (ServerPlayer gracz : server.getPlayerList().getPlayers()) {
					if (gracz.level().dimension() != Level.OVERWORLD) continue;
					for (int i = 0; i < 30 && WODA.size() < 300; i++) {
						BlockPos pos = swiat.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
								gracz.blockPosition().offset(los.nextInt(49) - 24, 0, los.nextInt(49) - 24));
						for (BlockPos p : dolek(swiat, pos)) {
							swiat.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
							WODA.put(p, dzien);
							zmiana = true;
						}
					}
				}
			}
			if (zmiana) zapisz(server);
		});
	}

	// zwraca pola małego dołka (najwyżej 6) albo nic, jeśli woda by się wylała
	private static Set<BlockPos> dolek(ServerLevel swiat, BlockPos start) {
		Set<BlockPos> pola = new LinkedHashSet<>();
		List<BlockPos> kolejka = new ArrayList<>(List.of(start));
		while (!kolejka.isEmpty()) {
			BlockPos pos = kolejka.remove(kolejka.size() - 1);
			if (pola.contains(pos)) continue;
			BlockState tu = swiat.getBlockState(pos);
			BlockState pod = swiat.getBlockState(pos.below());
			// tylko na ziemi i trawie, żeby nie zalewać budowli
			if (!(tu.isAir() || tu.is(Blocks.SNOW))
					|| !(pod.is(Blocks.GRASS_BLOCK) || pod.is(Blocks.DIRT))) return Set.of();
			pola.add(pos);
			if (pola.size() > 6) return Set.of();
			for (Direction kierunek : Direction.Plane.HORIZONTAL) {
				BlockPos obok = pos.relative(kierunek);
				if (!swiat.getBlockState(obok).isSolidRender()) kolejka.add(obok);
			}
		}
		return pola;
	}

	private static Path plik(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("poryroku_kaluze.txt");
	}

	private static void wczytaj(MinecraftServer server) {
		WODA.clear();
		try {
			if (!Files.exists(plik(server))) return;
			for (String linia : Files.readAllLines(plik(server))) {
				String[] c = linia.split(" ");
				WODA.put(BlockPos.of(Long.parseLong(c[0])), Long.parseLong(c[1]));
			}
		} catch (IOException | RuntimeException e) {
			e.printStackTrace();
		}
	}

	private static void zapisz(MinecraftServer server) {
		List<String> linie = new ArrayList<>();
		WODA.forEach((pos, dzien) -> linie.add(pos.asLong() + " " + dzien));
		try {
			Files.write(plik(server), linie);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}
