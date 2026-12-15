package com.am.tides.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class TideClientSettings {
	/** 0 = off, 1 = thickest mist. */
	public static volatile double fogDensity = 0.6;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("amtides.properties");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		try (InputStream in = Files.newInputStream(f)) {
			Properties p = new Properties();
			p.load(in);
			fogDensity = clamp(Double.parseDouble(p.getProperty("fogDensity", "0.6")));
		} catch (IOException | NumberFormatException ignored) {}
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("fogDensity", Double.toString(fogDensity));
		try (OutputStream out = Files.newOutputStream(file())) {
			p.store(out, "Whispering Tides");
		} catch (IOException ignored) {}
	}

	public static void setFogDensity(double d) {
		fogDensity = clamp(d);
	}

	private static double clamp(double d) {
		return Math.max(0.0, Math.min(1.0, d));
	}

	private TideClientSettings() {}
}
