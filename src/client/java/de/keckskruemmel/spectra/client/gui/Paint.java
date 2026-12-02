package de.keckskruemmel.spectra.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//#if modern
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** The few drawing calls the settings screen needs, hiding the GuiGraphics rename between 1.21 and 26.x. */
final class Paint {
	static final int PANEL = 0xF00B1220;
	static final int PANEL_LIGHT = 0xF0101A2C;
	static final int ROW = 0xFF141F33;
	static final int ROW_HOVER = 0xFF1D2C47;
	static final int EDGE_DARK = 0xFF24385A;
	static final int EDGE = 0xFF3F6A9C;
	static final int ACCENT = 0xFF7FD6FF;
	static final int FILL_LOW = 0xFF1B4F7A;
	static final int FILL_HIGH = 0xFF2F8FC4;
	static final int TEXT = 0xFFE6F1FF;
	static final int MUTED = 0xFF7D93B3;
	static final int OFF = 0xFF2A3A55;
	private static final int[] SPECTRUM = {0xFFFF3A2A, 0xFFFFB030, 0xFF5CFF6A, 0xFF38B8FF, 0xFF8A5CFF};

	private float alpha = 1.0F;
	private int dy;

	//#if modern
	private final GuiGraphicsExtractor graphics;

	Paint(GuiGraphicsExtractor graphics) {
		this.graphics = graphics;
	}
	//#else
	private final GuiGraphics graphics;

	Paint(GuiGraphics graphics) {
		this.graphics = graphics;
	}
	//#endif

	static Font font() {
		return Minecraft.getInstance().font;
	}

	/** Everything drawn after this is faded by alpha and shifted down by dy pixels. */
	void begin(float alpha, int dy) {
		this.alpha = alpha;
		this.dy = dy;
	}

	static int lerp(int from, int to, float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		int a = (int) ((from >>> 24) + ((to >>> 24) - (from >>> 24)) * t);
		int r = (int) (((from >> 16) & 255) + (((to >> 16) & 255) - ((from >> 16) & 255)) * t);
		int g = (int) (((from >> 8) & 255) + (((to >> 8) & 255) - ((from >> 8) & 255)) * t);
		int b = (int) ((from & 255) + ((to & 255) - (from & 255)) * t);
		return a << 24 | r << 16 | g << 8 | b;
	}

	private int fade(int color) {
		int a = (int) ((color >>> 24) * alpha);
		return a << 24 | (color & 0xFFFFFF);
	}

	void rect(int x, int y, int w, int h, int color) {
		if (w > 0 && h > 0) {
			graphics.fill(x, y + dy, x + w, y + dy + h, fade(color));
		}
	}

	void gradient(int x, int y, int w, int h, int top, int bottom) {
		graphics.fillGradient(x, y + dy, x + w, y + dy + h, fade(top), fade(bottom));
	}

	void frame(int x, int y, int w, int h, int color) {
		rect(x, y, w, 1, color);
		rect(x, y + h - 1, w, 1, color);
		rect(x, y + 1, 1, h - 2, color);
		rect(x + w - 1, y + 1, 1, h - 2, color);
	}

	/** Thin frame with short bright corner ticks. */
	void cornerFrame(int x, int y, int w, int h) {
		frame(x, y, w, h, EDGE_DARK);
		for (int i = 0; i < 6; i++) {
			rect(x + i, y, 1, 1, ACCENT);
			rect(x, y + i, 1, 1, ACCENT);
			rect(x + w - 1 - i, y + h - 1, 1, 1, EDGE);
			rect(x + w - 1, y + h - 1 - i, 1, 1, EDGE);
		}
	}

	/** Colour of the visible spectrum, 0 is infrared red and 1 is ultraviolet violet. */
	static int spectrum(float t) {
		float position = Math.max(0.0F, Math.min(0.999F, t)) * (SPECTRUM.length - 1);
		int index = (int) position;
		return lerp(SPECTRUM[index], SPECTRUM[index + 1], position - index);
	}

	void text(String text, int x, int y, int color) {
		if (fade(color) >>> 24 < 8) {
			return;
		}
		//#if modern
		graphics.text(font(), text, x, y + dy, fade(color), true);
		//#else
		graphics.drawString(font(), text, x, y + dy, fade(color), true);
		//#endif
	}

	void centered(String text, int centerX, int y, int color) {
		text(text, centerX - font().width(text) / 2, y, color);
	}

	void rightAligned(String text, int right, int y, int color) {
		text(text, right - font().width(text), y, color);
	}
}
