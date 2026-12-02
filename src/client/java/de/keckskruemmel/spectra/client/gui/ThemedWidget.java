package de.keckskruemmel.spectra.client.gui;

import java.util.function.Supplier;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
//#if modern
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

import de.keckskruemmel.spectra.config.ConfigEntry;

/** Widgets of the settings screen, drawn in the dark glass and spectrum look of the mod. */
abstract class ThemedWidget extends AbstractWidget {
	private static final float RISE_SECONDS = 0.3F;

	private final long born = System.nanoTime();
	private float delay;
	private long lastFrame;
	private float hover;

	ThemedWidget(int x, int y, int width, int height, Component message) {
		super(x, y, width, height, message);
	}

	static float now() {
		return System.nanoTime() / 1.0e9F;
	}

	/** Seconds this widget waits after being created before it slides in. */
	ThemedWidget delayed(float seconds) {
		this.delay = seconds;
		return this;
	}

	/** Moves value towards target; the step is scaled by the frame time so it looks the same at any frame rate. */
	static float ease(float value, float target, float dt, float speed) {
		return value + (target - value) * (1.0F - (float) Math.exp(-dt * speed));
	}

	/** 0..1 hover amount that fades instead of switching. */
	protected float hover() {
		return hover;
	}

	abstract void paint(Paint paint, int mouseX, int mouseY, float dt);

	//#if modern
	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		draw(new Paint(graphics), mouseX, mouseY);
	}
	//#else
	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
		draw(new Paint(graphics), mouseX, mouseY);
	}
	//#endif

	private void draw(Paint paint, int mouseX, int mouseY) {
		long nowNanos = System.nanoTime();
		float dt = lastFrame == 0 ? 0.016F : Math.min(0.1F, (nowNanos - lastFrame) / 1.0e9F);
		lastFrame = nowNanos;
		hover = ease(hover, isHoveredOrFocused() && active ? 1.0F : 0.0F, dt, 16.0F);

		float t = Math.max(0.0F, Math.min(1.0F, ((nowNanos - born) / 1.0e9F - delay) / RISE_SECONDS));
		float rise = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
		paint.begin(rise, Math.round((1.0F - rise) * 8.0F));
		paint(paint, mouseX, mouseY, dt);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}

	/** Background panel with the title and the moving tab marker; takes no input. */
	static final class Panel extends ThemedWidget {
		private static long opened;
		private static float markerY = -1.0F;

		private final String title;
		private final String subtitle;
		private final int sidebar;
		private final int markerTarget;

		Panel(int x, int y, int width, int height, int sidebar, int markerTarget, String title, String subtitle) {
			super(x, y, width, height, Component.literal(title));
			this.title = title;
			this.subtitle = subtitle;
			this.sidebar = sidebar;
			this.markerTarget = markerTarget;
			this.active = false;
			if (markerY < 0.0F) {
				markerY = markerTarget;
			}
		}

		/** Called when the screen is opened, so the entrance and the marker start fresh. */
		static void reset() {
			opened = System.nanoTime();
			markerY = -1.0F;
		}

		@Override
		void paint(Paint p, int mouseX, int mouseY, float dt) {
			float open = Math.max(0.0F, Math.min(1.0F, (System.nanoTime() - opened) / 1.0e9F / 0.25F));
			open = 1.0F - (1.0F - open) * (1.0F - open);
			p.begin(open, Math.round((1.0F - open) * 10.0F));

			int x = getX();
			int y = getY();
			p.rect(x - 2, y - 2, width + 4, height + 4, 0x66000000);
			p.rect(x, y, width, height, Paint.PANEL);
			p.rect(x + 4, y + 26, sidebar, height - 30, Paint.PANEL_LIGHT);

			markerY = ease(markerY, markerTarget, dt, 14.0F);
			int my = Math.round(markerY);
			p.rect(x + 4, my, sidebar, 20, Paint.FILL_LOW);
			p.rect(x + 4, my, 2, 20, Paint.spectrum((my - y) / (float) height));

			p.cornerFrame(x, y, width, height);
			p.text(title, x + 12, y + 9, Paint.ACCENT);
			p.text(subtitle, x + 12 + Paint.font().width(title) + 8, y + 9, Paint.MUTED);

			int lineX = x + 8;
			int lineWidth = width - 16;
			float sweep = now() * 0.2F;
			sweep -= (float) Math.floor(sweep);
			for (int i = 0; i < lineWidth; i += 2) {
				float t = i / (float) lineWidth;
				float near = Math.max(0.0F, 1.0F - Math.abs(t - (sweep * 1.3F - 0.15F)) * 5.0F);
				p.rect(lineX + i, y + 21, 2, 1, Paint.lerp(Paint.EDGE_DARK, Paint.spectrum(t), 0.3F + 0.7F * near));
			}
		}

		@Override
		public boolean isMouseOver(double mouseX, double mouseY) {
			return false;
		}
	}

	/** A button that runs an action. Used for tabs, presets and the footer. */
	static final class Action extends ThemedWidget {
		private final Runnable action;
		private final Supplier<Boolean> selected;
		private final String hint;
		private final boolean tab;
		private float flash;
		private float lit;

		Action(int x, int y, int width, int height, String label, String hint, boolean tab, Supplier<Boolean> selected, Runnable action) {
			super(x, y, width, height, Component.literal(label));
			this.action = action;
			this.selected = selected;
			this.hint = hint;
			this.tab = tab;
		}

		@Override
		void paint(Paint p, int mouseX, int mouseY, float dt) {
			float h = hover();
			lit = ease(lit, selected.get() ? 1.0F : 0.0F, dt, 12.0F);
			flash = ease(flash, 0.0F, dt, 4.0F);
			int x = getX();
			int y = getY();

			if (tab) {
				if (h > 0.01F) {
					p.rect(x, y, width, height, Paint.lerp(0x00000000, 0x407FD6FF, h));
				}
				int color = Paint.lerp(Paint.MUTED, Paint.TEXT, Math.max(h * 0.7F, lit));
				p.text(getMessage().getString(), x + 10 + Math.round(h * 2.0F), y + 6, color);
				return;
			}

			int fill = Paint.lerp(Paint.ROW, Paint.ROW_HOVER, h);
			fill = Paint.lerp(fill, Paint.FILL_LOW, lit);
			fill = Paint.lerp(fill, 0xFF7FD6FF, flash * 0.5F);
			p.rect(x, y, width, height, fill);
			p.frame(x, y, width, height, Paint.lerp(Paint.EDGE_DARK, Paint.ACCENT, Math.max(h, lit)));
			p.rect(x + 1, y + 1, Math.round(3.0F * h) + (lit > 0.5F ? 2 : 0), height - 2, Paint.spectrum(((y * 7) % 97) / 97.0F));

			int textColor = Paint.lerp(Paint.MUTED, Paint.TEXT, Math.max(h, lit));
			if (hint.isEmpty()) {
				p.centered(getMessage().getString(), x + width / 2, y + (height - 8) / 2, textColor);
			} else {
				int shift = 8 + Math.round(h * 2.0F);
				p.text(getMessage().getString(), x + shift, y + 4, Paint.TEXT);
				p.text(hint, x + shift, y + 14, Paint.MUTED);
			}
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			flash = 1.0F;
			action.run();
		}
	}

	/** Switch for a boolean option. The knob slides between the two ends. */
	static final class Toggle extends ThemedWidget {
		private final ConfigEntry.Bool entry;
		private float knob = -1.0F;

		Toggle(int x, int y, int width, ConfigEntry.Bool entry, String label) {
			super(x, y, width, 20, Component.literal(label));
			this.entry = entry;
		}

		@Override
		void paint(Paint p, int mouseX, int mouseY, float dt) {
			boolean on = entry.get();
			float target = on ? 1.0F : 0.0F;
			knob = knob < 0.0F ? target : ease(knob, target, dt, 18.0F);
			float h = hover();
			int x = getX();
			int y = getY();

			p.rect(x, y, width, height, Paint.lerp(Paint.ROW, Paint.ROW_HOVER, h));
			p.frame(x, y, width, height, Paint.lerp(Paint.EDGE_DARK, Paint.EDGE, h));
			p.text(getMessage().getString(), x + 6, y + 6, Paint.lerp(Paint.MUTED, Paint.TEXT, Math.max(h, knob)));

			int sx = x + width - 30;
			int sy = y + 4;
			p.rect(sx, sy, 24, 12, Paint.lerp(Paint.OFF, Paint.FILL_HIGH, knob));
			p.frame(sx, sy, 24, 12, Paint.lerp(Paint.EDGE_DARK, Paint.ACCENT, knob));
			int kx = sx + 2 + Math.round(knob * 12.0F);
			p.rect(kx, sy + 2, 8, 8, Paint.lerp(Paint.MUTED, Paint.ACCENT, knob));
			p.rect(kx, sy + 2, 8, 1, Paint.lerp(0x40FFFFFF, 0x80FFFFFF, knob));
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			entry.set(!entry.get());
		}
	}

	/** Slider for a number option. The filled part follows the value with a short delay, so jumps look smooth. */
	static final class Slider extends ThemedWidget {
		private final ConfigEntry<?> entry;
		private final Supplier<String> valueText;
		private float shown;
		private boolean dragging;

		Slider(int x, int y, int width, ConfigEntry<?> entry, String label, Supplier<String> valueText) {
			super(x, y, width, 20, Component.literal(label));
			this.entry = entry;
			this.valueText = valueText;
		}

		private float fraction() {
			if (entry instanceof ConfigEntry.Int number) {
				return (number.get() - number.min()) / (float) (number.max() - number.min());
			}
			ConfigEntry.Dec number = (ConfigEntry.Dec) entry;
			return (float) ((number.get() - number.min()) / (number.max() - number.min()));
		}

		private void apply(double mouseX) {
			double f = Math.max(0.0, Math.min(1.0, (mouseX - getX() - 3) / (double) (width - 6)));
			if (entry instanceof ConfigEntry.Int number) {
				number.set((int) Math.round(number.min() + f * (number.max() - number.min())));
			} else {
				ConfigEntry.Dec number = (ConfigEntry.Dec) entry;
				number.set(Math.round((number.min() + f * (number.max() - number.min())) * 100.0) / 100.0);
			}
		}

		@Override
		void paint(Paint p, int mouseX, int mouseY, float dt) {
			shown = ease(shown, fraction(), dt, dragging ? 40.0F : 12.0F);
			float h = hover();
			int x = getX();
			int y = getY();

			p.rect(x, y, width, height, Paint.lerp(Paint.ROW, Paint.ROW_HOVER, h));
			int track = width - 2;
			int filled = Math.round(track * shown);
			for (int i = 0; i < filled; i += 2) {
				int color = Paint.lerp(Paint.ROW, Paint.spectrum(i / (float) track), 0.45F + 0.2F * h);
				p.rect(x + 1 + i, y + 1, Math.min(2, filled - i), height - 2, color);
			}
			p.frame(x, y, width, height, Paint.lerp(Paint.EDGE_DARK, Paint.EDGE, Math.max(h, dragging ? 1.0F : 0.0F)));
			int knob = x + 1 + Math.min(track - 2, filled);
			p.rect(knob, y + 1, 2, height - 2, Paint.ACCENT);
			if (dragging) {
				p.rect(knob - 1, y, 4, 1, Paint.ACCENT);
				p.rect(knob - 1, y + height - 1, 4, 1, Paint.ACCENT);
			}
			p.text(getMessage().getString(), x + 6, y + 6, Paint.TEXT);
			p.rightAligned(valueText.get(), x + width - 6, y + 6, Paint.TEXT);
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			dragging = true;
			apply(event.x());
		}

		@Override
		protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
			apply(event.x());
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			dragging = false;
		}
	}
}
