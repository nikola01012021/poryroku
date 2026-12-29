package pl.poryroku;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PoryRoku implements ModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("poryroku");

	@Override
	public void onInitialize() {
		LOGGER.info("Mod Pory Roku dziala!");
	}
}
