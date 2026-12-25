package com.l1tton.dreamsmod.config;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class OptionSpec {
	private final String id;
	private final String moduleId;
	private final String groupId;
	private final String groupTitle;
	private final String name;
	private final @Nullable Identifier iconItemId;
	private final ControlType type;
	private final double min;
	private final double max;
	private final double step;
	private final int decimals;
	private final String unit;
	private final List<String> cycleOptions;
	private final Object vanillaDefault;
	private final Object dreamValue;
	private final boolean dreamRecommendedBool;
	private final @Nullable String recommendedCycleOption;
	private final @Nullable OptionDependency dependency;
	private final boolean syncToServer;
	private final boolean triggersVisualRefresh;

	private OptionSpec(Builder b) {
		this.id = Objects.requireNonNull(b.id);
		this.moduleId = Objects.requireNonNull(b.moduleId);
		this.groupId = Objects.requireNonNull(b.groupId);
		this.groupTitle = Objects.requireNonNull(b.groupTitle);
		this.name = Objects.requireNonNull(b.name);
		this.iconItemId = b.iconItemId;
		this.type = Objects.requireNonNull(b.type);
		this.min = b.min;
		this.max = b.max;
		this.step = b.step;
		this.decimals = b.decimals;
		this.unit = b.unit == null ? "" : b.unit;
		this.cycleOptions = b.cycleOptions == null ? List.of() : List.copyOf(b.cycleOptions);
		this.vanillaDefault = Objects.requireNonNull(b.vanillaDefault);
		this.dreamValue = Objects.requireNonNull(b.dreamValue);
		this.dreamRecommendedBool = b.dreamRecommendedBool;
		this.recommendedCycleOption = b.recommendedCycleOption;
		this.dependency = b.dependency;
		this.syncToServer = b.syncToServer;
		this.triggersVisualRefresh = b.triggersVisualRefresh;
	}

	public String id() { return this.id; }
	public String moduleId() { return this.moduleId; }
	public String groupId() { return this.groupId; }
	public String groupTitle() { return this.groupTitle; }
	public String name() { return this.name; }
	public @Nullable Identifier iconItemId() { return this.iconItemId; }
	public ControlType type() { return this.type; }
	public double min() { return this.min; }
	public double max() { return this.max; }
	public double step() { return this.step; }
	public int decimals() { return this.decimals; }
	public String unit() { return this.unit; }
	public List<String> cycleOptions() { return this.cycleOptions; }
	public Object vanillaDefault() { return this.vanillaDefault; }
	public Object dreamValue() { return this.dreamValue; }
	public boolean dreamRecommendedBool() { return this.dreamRecommendedBool; }
	public @Nullable String recommendedCycleOption() { return this.recommendedCycleOption; }
	public @Nullable OptionDependency dependency() { return this.dependency; }
	public boolean syncToServer() { return this.syncToServer; }
	public boolean triggersVisualRefresh() { return this.triggersVisualRefresh; }

	public boolean isDreamDifferentFromVanilla() {
		return !valuesEqual(this.dreamValue, this.vanillaDefault);
	}

	public boolean hasDreamRecommendation() {
		return this.dreamRecommendedBool || this.recommendedCycleOption != null || isDreamDifferentFromVanilla();
	}

	public boolean isDependencyMet(PlayerDreamsConfig config) {
		return this.dependency == null || this.dependency.isSatisfied(config);
	}

	public double clampDouble(double value) {
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			if (this.vanillaDefault instanceof Number n) {
				return n.doubleValue();
			}
			if (this.vanillaDefault instanceof InfDistanceValue inf) {
				return inf.value();
			}
			return this.min;
		}
		double clamped = Math.max(this.min, Math.min(this.max, value));
		double factor = Math.pow(10.0, this.decimals);
		return Math.round(clamped * factor) / factor;
	}

	public double snapSlider(double raw) {
		double clamped = Math.max(this.min, Math.min(this.max, raw));
		if (this.step > 0.0) {
			double steps = Math.round((clamped - this.min) / this.step);
			clamped = Math.max(this.min, Math.min(this.max, this.min + steps * this.step));
		}
		double factor = Math.pow(10.0, this.decimals);
		return Math.round(clamped * factor) / factor;
	}

	public String formatNumber(double value) {
		return String.format(Locale.ROOT, "%." + this.decimals + "f%s", value, this.unit);
	}

	public Object sanitizeValue(Object value) {
		if (value == null) {
			return this.vanillaDefault;
		}
		return switch (this.type) {
			case BOOL -> (value instanceof Boolean b) ? b : this.vanillaDefault;
			case CYCLE -> {
				String s = value.toString();
				yield this.cycleOptions.contains(s) ? s : this.vanillaDefault;
			}
			case SLIDER -> (value instanceof Number n) ? clampDouble(n.doubleValue()) : this.vanillaDefault;
			case INF_SLIDER -> {
				if (value instanceof InfDistanceValue inf) {
					yield new InfDistanceValue(inf.infinite(), clampDouble(inf.value()));
				}
				yield this.vanillaDefault;
			}
		};
	}

	public boolean valuesEqual(Object a, Object b) {
		if (a == b) {
			return true;
		}
		if (a == null || b == null) {
			return false;
		}
		return switch (this.type) {
			case BOOL, CYCLE -> a.equals(b);
			case SLIDER -> (a instanceof Number na && b instanceof Number nb)
				&& Math.abs(na.doubleValue() - nb.doubleValue()) < 1.0E-6;
			case INF_SLIDER -> (a instanceof InfDistanceValue ia && b instanceof InfDistanceValue ib)
				&& ia.equalsApprox(ib);
		};
	}

	public static Builder bool(String id, String moduleId, String groupId, String groupTitle, String name, boolean vanilla, boolean dream) {
		return new Builder(id, moduleId, groupId, groupTitle, name, ControlType.BOOL, vanilla, dream);
	}

	public static Builder cycle(String id, String moduleId, String groupId, String groupTitle, String name, List<String> options, String vanilla, String dream) {
		Builder b = new Builder(id, moduleId, groupId, groupTitle, name, ControlType.CYCLE, vanilla, dream);
		b.cycleOptions = options;
		return b;
	}

	public static Builder slider(
		String id, String moduleId, String groupId, String groupTitle, String name,
		double min, double max, double step, int decimals, String unit, double vanilla, double dream
	) {
		Builder b = new Builder(id, moduleId, groupId, groupTitle, name, ControlType.SLIDER, vanilla, dream);
		b.min = min;
		b.max = max;
		b.step = step;
		b.decimals = decimals;
		b.unit = unit;
		return b;
	}

	public static Builder infSlider(
		String id, String moduleId, String groupId, String groupTitle, String name,
		double min, double max, double step, int decimals, String unit,
		InfDistanceValue vanilla, InfDistanceValue dream
	) {
		Builder b = new Builder(id, moduleId, groupId, groupTitle, name, ControlType.INF_SLIDER, vanilla, dream);
		b.min = min;
		b.max = max;
		b.step = step;
		b.decimals = decimals;
		b.unit = unit;
		return b;
	}

	public static final class Builder {
		private final String id;
		private final String moduleId;
		private final String groupId;
		private final String groupTitle;
		private final String name;
		private final ControlType type;
		private final Object vanillaDefault;
		private final Object dreamValue;
		private @Nullable Identifier iconItemId;
		private double min;
		private double max;
		private double step;
		private int decimals;
		private String unit = "";
		private List<String> cycleOptions = List.of();
		private boolean dreamRecommendedBool;
		private @Nullable String recommendedCycleOption;
		private @Nullable OptionDependency dependency;
		private boolean syncToServer;
		private boolean triggersVisualRefresh;

		private Builder(
			String id, String moduleId, String groupId, String groupTitle, String name,
			ControlType type, Object vanillaDefault, Object dreamValue
		) {
			this.id = id;
			this.moduleId = moduleId;
			this.groupId = groupId;
			this.groupTitle = groupTitle;
			this.name = name;
			this.type = type;
			this.vanillaDefault = vanillaDefault;
			this.dreamValue = dreamValue;
		}

		public Builder icon(String itemPath) {
			this.iconItemId = Identifier.withDefaultNamespace(itemPath);
			return this;
		}

		public Builder recBool() {
			this.dreamRecommendedBool = true;
			return this;
		}

		public Builder recOption(String option) {
			this.recommendedCycleOption = option;
			return this;
		}

		public Builder dep(String optionId, Object requiredValue) {
			this.dependency = new OptionDependency(optionId, requiredValue);
			return this;
		}

		public Builder syncToServer() {
			this.syncToServer = true;
			return this;
		}

		public Builder triggersVisualRefresh() {
			this.triggersVisualRefresh = true;
			return this;
		}

		public OptionSpec build() {
			return new OptionSpec(this);
		}
	}
}
