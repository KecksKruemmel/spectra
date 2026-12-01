package de.keckskruemmel.spectra.config;

import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public abstract class ConfigEntry<T> {
	private final String key;
	private final T fallback;
	protected T value;

	protected ConfigEntry(String key, T fallback) {
		this.key = key;
		this.fallback = fallback;
		this.value = fallback;
	}

	public String key() {
		return key;
	}

	public T get() {
		return value;
	}

	public T fallback() {
		return fallback;
	}

	public void reset() {
		value = fallback;
	}

	public abstract boolean parse(String text);

	public abstract void read(JsonElement element);

	public abstract JsonElement write();

	public abstract String describeRange();

	public String display() {
		return String.valueOf(value);
	}

	public static final class Bool extends ConfigEntry<Boolean> {
		public Bool(String key, boolean fallback) {
			super(key, fallback);
		}

		public void set(boolean next) {
			value = next;
		}

		@Override
		public boolean parse(String text) {
			String lower = text.toLowerCase(Locale.ROOT);
			if (lower.equals("true") || lower.equals("on") || lower.equals("yes")) {
				value = true;
				return true;
			}
			if (lower.equals("false") || lower.equals("off") || lower.equals("no")) {
				value = false;
				return true;
			}
			return false;
		}

		@Override
		public void read(JsonElement element) {
			if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
				value = element.getAsBoolean();
			}
		}

		@Override
		public JsonElement write() {
			return new JsonPrimitive(value);
		}

		@Override
		public String describeRange() {
			return "true or false";
		}

		@Override
		public String display() {
			return value ? "on" : "off";
		}
	}

	public static final class Int extends ConfigEntry<Integer> {
		private final int min;
		private final int max;

		public Int(String key, int fallback, int min, int max) {
			super(key, fallback);
			this.min = min;
			this.max = max;
		}

		public int min() {
			return min;
		}

		public int max() {
			return max;
		}

		public void set(int next) {
			value = Math.max(min, Math.min(max, next));
		}

		@Override
		public boolean parse(String text) {
			try {
				set(Integer.parseInt(text.trim()));
				return true;
			} catch (NumberFormatException e) {
				return false;
			}
		}

		@Override
		public void read(JsonElement element) {
			if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
				set(element.getAsInt());
			}
		}

		@Override
		public JsonElement write() {
			return new JsonPrimitive(value);
		}

		@Override
		public String describeRange() {
			return min + " to " + max;
		}
	}

	public static final class Dec extends ConfigEntry<Double> {
		private final double min;
		private final double max;

		public Dec(String key, double fallback, double min, double max) {
			super(key, fallback);
			this.min = min;
			this.max = max;
		}

		public double min() {
			return min;
		}

		public double max() {
			return max;
		}

		public float getF() {
			return value.floatValue();
		}

		public void set(double next) {
			value = Math.max(min, Math.min(max, Math.round(next * 100.0) / 100.0));
		}

		@Override
		public boolean parse(String text) {
			try {
				set(Double.parseDouble(text.trim()));
				return true;
			} catch (NumberFormatException e) {
				return false;
			}
		}

		@Override
		public void read(JsonElement element) {
			if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
				set(element.getAsDouble());
			}
		}

		@Override
		public JsonElement write() {
			return new JsonPrimitive(value);
		}

		@Override
		public String describeRange() {
			return min + " to " + max;
		}
	}
}
