package pl.poryroku;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public class PoryRoku implements ModInitializer {
	private static final String[] KOMENDY = {"wiosna", "lato", "jesien", "zima"};
	private static final String[] NAZWY = {"Wiosna", "Lato", "Jesień", "Zima"};
	private static final int DNI = 20;
	private static final int ROK = DNI * 4;
	// nowy świat: 10. dzień lata
	private static final int START = DNI + 9;

	private static int przesuniecie = START;
	private static int ostatniaPora = -1;

	@Override
	public void onInitialize() {
		Zimno.rejestruj();
		Pozary.rejestruj();
		Zwierzeta.rejestruj();
		Sniezyca.rejestruj();
		Kaluze.rejestruj();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			przesuniecie = START;
			ostatniaPora = -1;
			try {
				if (Files.exists(plik(server))) {
					przesuniecie = Integer.parseInt(Files.readString(plik(server)).trim());
				}
			} catch (IOException | NumberFormatException e) {
				e.printStackTrace();
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			int pora = dzienRoku(server) / DNI;
			if (pora != ostatniaPora) {
				ostatniaPora = pora;
				server.getPlayerList().broadcastSystemMessage(Component.literal(opis(server)), false);
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
			var komenda = Commands.literal("poraroku").executes(context -> {
				String tekst = opis(context.getSource().getServer());
				context.getSource().sendSuccess(() -> Component.literal(tekst), false);
				return 1;
			});
			for (int i = 0; i < KOMENDY.length; i++) {
				int pora = i;
				komenda.then(Commands.literal(KOMENDY[i]).executes(context -> {
					ustaw(context.getSource().getServer(), pora);
					return 1;
				}));
			}
			dispatcher.register(komenda);
		});
	}

	private static long dzienGry(MinecraftServer server) {
		return server.overworld().getOverworldClockTime() / 24000L;
	}

	public static boolean pustynia(ServerLevel swiat, BlockPos pos) {
		return swiat.getBiome(pos).is(Biomes.DESERT);
	}

	public static boolean zima(MinecraftServer server) {
		return dzienRoku(server) / DNI == 3;
	}

	static int dzienRoku(MinecraftServer server) {
		return (int) Math.floorMod(dzienGry(server) + przesuniecie, (long) ROK);
	}

	private static String opis(MinecraftServer server) {
		int dzien = dzienRoku(server);
		return NAZWY[dzien / DNI] + ", dzień " + (dzien % DNI + 1);
	}

	private static void ustaw(MinecraftServer server, int pora) {
		przesuniecie = (int) Math.floorMod(pora * DNI - dzienGry(server), (long) ROK);
		try {
			Files.writeString(plik(server), Integer.toString(przesuniecie));
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private static Path plik(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("poryroku.txt");
	}
}
