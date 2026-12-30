package pl.poryroku;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

public class Zwierzeta {
	private static final Set<String> ODPORNE = Set.of("rabbit", "wolf", "fox", "polar_bear");
	// jedna doba w grze to 20 minut
	private static final int DOBA = 20 * 60;
	private static final Map<UUID, Integer> MROZ = new HashMap<>();
	private static int tiki = 0;

	static void rejestruj() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MROZ.clear());

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// sprawdzamy co 10 sekund, żeby nie obciążać laptopa
			if (++tiki < 200) return;
			tiki = 0;
			if (!PoryRoku.zima(server)) {
				MROZ.clear();
				return;
			}
			ServerLevel swiat = server.overworld();
			List<Animal> zwierzeta = new ArrayList<>();
			for (Entity byt : swiat.getAllEntities()) {
				if (byt instanceof Animal z && z.isAlive() && !z.isInWater()
						&& !ODPORNE.contains(BuiltInRegistries.ENTITY_TYPE.getKey(z.getType()).getPath())) {
					zwierzeta.add(z);
				}
			}
			for (Animal z : zwierzeta) {
				if (PoryRoku.pustynia(swiat, z.blockPosition()) || wPomieszczeniu(swiat, z.blockPosition())) {
					MROZ.remove(z.getUUID());
					continue;
				}
				int mroz = MROZ.merge(z.getUUID(), 10, Integer::sum);
				// po całej dobie na mrozie: jedno serce na minutę
				if (mroz > DOBA && (mroz - DOBA) % 60 == 0) {
					z.hurtServer(swiat, swiat.damageSources().freeze(), 2.0F);
				}
			}
		});
	}

	// pomieszczenie: dach nad głową i zamknięte ściany
	private static boolean wPomieszczeniu(ServerLevel swiat, BlockPos start) {
		if (swiat.getHeight(Heightmap.Types.MOTION_BLOCKING, start.getX(), start.getZ()) <= start.getY()) {
			return false;
		}
		ArrayDeque<BlockPos> kolejka = new ArrayDeque<>();
		Set<BlockPos> odwiedzone = new HashSet<>();
		kolejka.add(start);
		odwiedzone.add(start);
		while (!kolejka.isEmpty()) {
			BlockPos pos = kolejka.poll();
			for (Direction kierunek : Direction.values()) {
				BlockPos obok = pos.relative(kierunek);
				if (odwiedzone.contains(obok)) continue;
				BlockState blok = swiat.getBlockState(obok);
				boolean otwarte = blok.hasProperty(BlockStateProperties.OPEN) && blok.getValue(BlockStateProperties.OPEN);
				if (!otwarte && !blok.getCollisionShape(swiat, obok).isEmpty()) continue;
				odwiedzone.add(obok);
				// za dużo miejsca: to już dwór
				if (odwiedzone.size() > 600) return false;
				kolejka.add(obok);
			}
		}
		return true;
	}
}
