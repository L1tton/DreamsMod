package com.l1tton.dreamsmod.config;

public record OptionDependency(String optionId, Object requiredValue) {
	public boolean isSatisfied(PlayerDreamsConfig config) {
		OptionSpec target = OptionRegistry.getOption(this.optionId);
		if (target == null) {
			return true;
		}
		return target.valuesEqual(config.getValue(this.optionId), this.requiredValue);
	}
}
