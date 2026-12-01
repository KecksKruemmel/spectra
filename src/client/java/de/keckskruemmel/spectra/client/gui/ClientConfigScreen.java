package de.keckskruemmel.spectra.client.gui;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.light.BounceSettings;
import de.keckskruemmel.spectra.config.ConfigEntry;

public class ClientConfigScreen extends Screen {
	private static final int ROWS = 7;
	private static final int ROW_HEIGHT = 24;
	private static final int LABEL_WIDTH = 170;
	private static final int STEP_WIDTH = 22;

	private final Screen parent;
	private int page;

	public ClientConfigScreen(Screen parent) {
		super(Component.translatable("spectra.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		List<ConfigEntry<?>> entries = ClientConfig.FILE.entries();
		int pages = (entries.size() + ROWS - 1) / ROWS;
		page = Math.max(0, Math.min(page, pages - 1));
		int left = width / 2 - (LABEL_WIDTH + 4 * STEP_WIDTH + 12) / 2;
		int top = 40;

		addRenderableWidget(Button.builder(title, button -> {
		}).bounds(width / 2 - 100, 10, 200, 20).build()).active = false;

		int first = page * ROWS;
		for (int row = 0; row < ROWS && first + row < entries.size(); row++) {
			addRow(entries.get(first + row), left, top + row * ROW_HEIGHT);
		}

		int bottom = top + ROWS * ROW_HEIGHT + 12;
		addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1)).bounds(left, bottom, 40, 20).build()).active = page > 0;
		addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1)).bounds(left + 44, bottom, 40, 20).build()).active = page < pages - 1;
		addRenderableWidget(new StringWidget(left + 92, bottom + 5, 60, 10, Component.literal((page + 1) + " / " + pages), font));
		addRenderableWidget(Button.builder(Component.translatable("spectra.config.reset"), button -> {
			ClientConfig.FILE.resetAll();
			rebuildWidgets();
		}).bounds(left + 160, bottom, 80, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("spectra.config.done"), button -> onClose()).bounds(left + 244, bottom, 60, 20).build());
	}

	private void turn(int direction) {
		page += direction;
		rebuildWidgets();
	}

	private void addRow(ConfigEntry<?> entry, int left, int y) {
		if (entry instanceof ConfigEntry.Bool flag) {
			int wide = LABEL_WIDTH + 4 * STEP_WIDTH + 12;
			addRenderableWidget(Button.builder(label(entry), button -> {
				flag.set(!flag.get());
				button.setMessage(label(entry));
			}).bounds(left, y, wide, 20).build());
			return;
		}
		Button name = addRenderableWidget(Button.builder(label(entry), button -> {
		}).bounds(left, y, LABEL_WIDTH, 20).build());
		name.active = false;
		int x = left + LABEL_WIDTH + 4;
		addStep(entry, name, "<<", -5, x, y);
		addStep(entry, name, "<", -1, x + STEP_WIDTH + 1, y);
		addStep(entry, name, ">", 1, x + 2 * STEP_WIDTH + 2, y);
		addStep(entry, name, ">>", 5, x + 3 * STEP_WIDTH + 3, y);
	}

	private void addStep(ConfigEntry<?> entry, Button name, String text, int multiplier, int x, int y) {
		addRenderableWidget(Button.builder(Component.literal(text), button -> {
			nudge(entry, multiplier);
			name.setMessage(label(entry));
		}).bounds(x, y, STEP_WIDTH, 20).build());
	}

	private static void nudge(ConfigEntry<?> entry, int multiplier) {
		if (entry instanceof ConfigEntry.Int number) {
			int step = Math.max(1, (number.max() - number.min()) / 40);
			number.set(number.get() + step * multiplier);
		} else if (entry instanceof ConfigEntry.Dec number) {
			double step = Math.max(0.01, Math.round((number.max() - number.min()) / 40.0 * 100.0) / 100.0);
			number.set(number.get() + step * multiplier);
		}
	}

	private static Component label(ConfigEntry<?> entry) {
		String value = entry == ClientConfig.BOUNCE_QUALITY ? BounceSettings.QUALITY_NAMES[ClientConfig.BOUNCE_QUALITY.get()] : entry.display();
		return Component.literal(entry.key() + ": " + value);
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
