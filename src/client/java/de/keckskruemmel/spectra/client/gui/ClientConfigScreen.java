package de.keckskruemmel.spectra.client.gui;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.locale.Language;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.light.BounceSettings;
import de.keckskruemmel.spectra.client.shader.BeamShader;
import de.keckskruemmel.spectra.config.ConfigEntry;

public class ClientConfigScreen extends Screen {
	private enum Tab {
		PRESETS("presets", null),
		PACKS("packs", null),
		BEAMS("beams", "beam."),
		PARTICLES("particles", "particles."),
		SHADER("shader", "shader."),
		LOOK("look", "look."),
		BOUNCE("bounce", "bounce.");

		final String id;
		final String prefix;

		Tab(String id, String prefix) {
			this.id = id;
			this.prefix = prefix;
		}
	}

	private static final int SIDEBAR = 84;
	private static final int ROW_HEIGHT = 24;
	private static final String[][] PRESETS = {
			{"vanilla", "fog", "0", "sunShafts", "0", "puddles", "0", "prismRainbow", "0", "reflections", "0", "wetness", "0", "gi", "0", "ao", "0", "bloom", "0", "grade", "0", "exposure", "1", "saturation", "1", "contrast", "1", "warmth", "0",
					"tonemap", "0", "sharpen", "0", "vignette", "0", "grain", "0"},
			{"spectra", "fog", "0.25", "sunShafts", "0.5", "puddles", "0.6", "prismRainbow", "0.7", "reflections", "0.35", "wetness", "0.6", "gi", "0.6", "ao", "0.6", "bloom", "0.5", "grade", "0.4", "exposure", "1", "saturation", "1", "contrast", "1", "warmth", "0",
					"tonemap", "0.3", "sharpen", "0.15", "vignette", "0.25", "grain", "0"},
			{"cinematic", "fog", "0.4", "sunShafts", "0.8", "puddles", "0.8", "prismRainbow", "0.8", "reflections", "0.7", "wetness", "0.8", "gi", "0.8", "ao", "0.9", "bloom", "0.7", "grade", "0.7", "exposure", "1", "saturation", "0.92", "contrast", "1.12",
					"warmth", "0.25", "tonemap", "0.8", "sharpen", "0.2", "vignette", "0.55", "grain", "0.02"},
			{"vivid", "fog", "0.2", "sunShafts", "0.5", "puddles", "0.5", "prismRainbow", "0.9", "reflections", "0.35", "wetness", "0.5", "gi", "0.7", "ao", "0.5", "bloom", "0.6", "grade", "0.5", "exposure", "1.05", "saturation", "1.4", "contrast", "1.1",
					"warmth", "0.1", "tonemap", "0.45", "sharpen", "0.3", "vignette", "0.15", "grain", "0"},
			{"soft", "fog", "0.5", "sunShafts", "0.6", "puddles", "0.6", "prismRainbow", "0.6", "reflections", "0.4", "wetness", "0.6", "gi", "1.0", "ao", "0.4", "bloom", "1.0", "grade", "0.3", "exposure", "1.05", "saturation", "0.9", "contrast", "0.92",
					"warmth", "0.15", "tonemap", "0.2", "sharpen", "0", "vignette", "0.35", "grain", "0"},
	};

	private static Tab remembered = Tab.PRESETS;
	private static String activePreset = "";

	private final Screen parent;
	private Tab tab = remembered;

	public ClientConfigScreen(Screen parent) {
		super(Component.translatable("spectra.config.title"));
		this.parent = parent;
		ThemedWidget.Panel.reset();
	}

	public ClientConfigScreen(Screen parent, int tabIndex) {
		this(parent);
		tab = Tab.values()[tabIndex];
	}

	public static int tabCount() {
		return Tab.values().length;
	}

	private static String text(String key) {
		return Component.translatable(key).getString();
	}

	@Override
	protected void init() {
		int panelWidth = Math.min(width - 16, 430);
		int panelHeight = Math.min(height - 12, 238);
		int x = (width - panelWidth) / 2;
		int y = (height - panelHeight) / 2;

		addRenderableWidget(new ThemedWidget.Panel(x, y, panelWidth, panelHeight, SIDEBAR, y + 30 + tab.ordinal() * 24, "SPECTRA", text("spectra.config.subtitle")));

		int tabY = y + 30;
		for (Tab entry : Tab.values()) {
			addRenderableWidget(new ThemedWidget.Action(x + 8, tabY, SIDEBAR - 8, 20, text("spectra.tab." + entry.id), "", true, () -> tab == entry, () -> {
				tab = entry;
				remembered = entry;
				rebuildWidgets();
			}).delayed(0.05F + entry.ordinal() * 0.03F));
			tabY += 24;
		}

		int contentX = x + SIDEBAR + 14;
		int contentWidth = panelWidth - SIDEBAR - 22;
		int contentTop = y + 30;
		int footerY = y + panelHeight - 26;

		if (tab == Tab.PRESETS) {
			buildPresets(contentX, contentTop, contentWidth);
		} else if (tab == Tab.PACKS) {
			buildPacks(contentX, contentTop, contentWidth);
		} else {
			buildOptions(contentX, contentTop, contentWidth, footerY - contentTop - 4);
		}

		addRenderableWidget(new ThemedWidget.Action(x + panelWidth - 176, footerY, 80, 18, text("spectra.config.reset"), "", false, () -> false, () -> {
			ClientConfig.FILE.resetAll();
			activePreset = "";
			rebuildWidgets();
		}).delayed(0.3F));
		addRenderableWidget(new ThemedWidget.Action(x + panelWidth - 92, footerY, 84, 18, text("spectra.config.done"), "", false, () -> false, this::onClose).delayed(0.34F));
	}

	private void buildPresets(int x, int y, int width) {
		int order = 0;
		for (String[] preset : PRESETS) {
			String name = preset[0];
			addRenderableWidget(new ThemedWidget.Action(x, y, width, 28, text("spectra.preset." + name), text("spectra.preset." + name + ".desc"), false,
					() -> name.equals(activePreset), () -> {
						applyPreset(preset);
						activePreset = name;
					}).delayed(0.12F + order++ * 0.05F));
			y += 32;
		}
	}

	private void buildPacks(int x, int y, int width) {
		int status = BeamShader.packStatus();
		addRenderableWidget(new ThemedWidget.Action(x, y, width, 28, text("spectra.packs.status." + status), text("spectra.packs.status." + status + ".desc"), false,
				() -> status == 2, () -> {
				}).delayed(0.1F));
		y += 32;
		String[] packs = {"complementary", "bsl", "photon", "makeup", "voxels"};
		int order = 0;
		for (String pack : packs) {
			addRenderableWidget(new ThemedWidget.Action(x, y, width, 20, text("spectra.packs." + pack), "", false, () -> false, () -> {
			}).delayed(0.16F + order++ * 0.04F));
			y += 22;
		}
		addRenderableWidget(new ThemedWidget.Action(x, y + 2, width, 18, text("spectra.packs.browse"), "", false, () -> false,
				() -> ConfirmLinkScreen.confirmLinkNow(this, java.net.URI.create("https://modrinth.com/shaders"))).delayed(0.4F));
	}

	public static void applyPreset(String name) {
		for (String[] preset : PRESETS) {
			if (preset[0].equals(name)) {
				applyPreset(preset);
				activePreset = name;
			}
		}
	}

	public static List<String> presetNames() {
		return java.util.Arrays.stream(PRESETS).map(preset -> preset[0]).toList();
	}

	private static void applyPreset(String[] preset) {
		for (int i = 1; i + 1 < preset.length; i += 2) {
			String key = switch (preset[i]) {
				case "gi" -> "shader.globalIllumination";
				case "ao" -> "shader.ambientOcclusion";
				case "bloom" -> "shader.bloom";
				case "grade" -> "shader.colorGrade";
				default -> "look." + preset[i];
			};
			String value = preset[i + 1];
			ClientConfig.FILE.find(key).ifPresent(entry -> entry.parse(value));
		}
		ClientConfig.FILE.save();
	}

	private void buildOptions(int x, int y, int width, int available) {
		List<ConfigEntry<?>> entries = ClientConfig.FILE.entries().stream().filter(entry -> entry.key().startsWith(tab.prefix)).toList();
		int perColumn = Math.max(1, available / ROW_HEIGHT);
		int columns = Math.max(1, Math.min(2, (entries.size() + perColumn - 1) / perColumn));
		int rows = (entries.size() + columns - 1) / columns;
		int columnWidth = (width - (columns - 1) * 8) / columns;
		for (int i = 0; i < entries.size(); i++) {
			int column = i / rows;
			int row = i % rows;
			addOption(entries.get(i), x + column * (columnWidth + 8), y + row * ROW_HEIGHT, columnWidth, 0.1F + (row + column) * 0.04F);
		}
	}

	private void addOption(ConfigEntry<?> entry, int x, int y, int width, float delay) {
		String label = text("spectra.option." + entry.key());
		ThemedWidget widget = entry instanceof ConfigEntry.Bool flag
				? new ThemedWidget.Toggle(x, y, width, flag, label)
				: new ThemedWidget.Slider(x, y, width, entry, label, () -> valueText(entry));
		String tip = "spectra.option." + entry.key() + ".tip";
		if (Language.getInstance().has(tip)) {
			widget.setTooltip(Tooltip.create(Component.translatable(tip)));
		}
		addRenderableWidget(widget.delayed(delay));
	}

	private static String valueText(ConfigEntry<?> entry) {
		if (entry == ClientConfig.BOUNCE_QUALITY) {
			return BounceSettings.QUALITY_NAMES[ClientConfig.BOUNCE_QUALITY.get()];
		}
		return entry.display();
	}

	@Override
	public void onClose() {
		ClientConfig.FILE.save();
		//#if modern
		Minecraft.getInstance().setScreenAndShow(parent);
		//#else
		Minecraft.getInstance().setScreen(parent);
		//#endif
	}
}
