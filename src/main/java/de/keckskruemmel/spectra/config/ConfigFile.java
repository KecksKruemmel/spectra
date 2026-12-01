package de.keckskruemmel.spectra.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import de.keckskruemmel.spectra.Spectra;

public final class ConfigFile {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final String fileName;
	private final List<ConfigEntry<?>> entries = new ArrayList<>();

	public ConfigFile(String fileName) {
		this.fileName = fileName;
	}

	public <E extends ConfigEntry<?>> E add(E entry) {
		entries.add(entry);
		return entry;
	}

	public List<ConfigEntry<?>> entries() {
		return entries;
	}

	public Optional<ConfigEntry<?>> find(String key) {
		return entries.stream().filter(entry -> entry.key().equals(key)).findFirst();
	}

	private Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(fileName);
	}

	public void load() {
		Path path = path();
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				JsonObject json = GSON.fromJson(reader, JsonObject.class);
				if (json != null) {
					for (ConfigEntry<?> entry : entries) {
						if (json.has(entry.key())) {
							entry.read(json.get(entry.key()));
						}
					}
				}
			} catch (IOException | JsonParseException e) {
				Spectra.LOGGER.warn("Could not read {}, falling back to defaults for broken values", fileName, e);
			}
		}
		save();
	}

	public void save() {
		JsonObject json = new JsonObject();
		for (ConfigEntry<?> entry : entries) {
			json.add(entry.key(), entry.write());
		}
		try {
			Files.createDirectories(path().getParent());
			try (Writer writer = Files.newBufferedWriter(path())) {
				GSON.toJson(json, writer);
			}
		} catch (IOException e) {
			Spectra.LOGGER.warn("Could not write {}", fileName, e);
		}
	}

	public void resetAll() {
		entries.forEach(ConfigEntry::reset);
	}
}
