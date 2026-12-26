package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.OptionSpec;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/**
 * Enum cycle option row; highlights green with "(Dream 推荐)" when matching {@link OptionSpec#recommendedCycleOption()}.
 */
public class DreamCycleRow extends DreamOptionRowBase {
	private final OptionSpec spec;
	private final PlayerDreamsConfig config;
	private final DreamStoneButton cycleBtn;
	private final DreamStoneButton resetBtn;
	private boolean depOff;

	public DreamCycleRow(OptionSpec spec, PlayerDreamsConfig config, Consumer<Boolean> onChange) {
		this.spec = spec;
		this.config = config;
		this.cycleBtn = new DreamStoneButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT, Component.empty(), () -> {
			if (DreamUiStyle.isReadOnlyLocked() || this.depOff) {
				return;
			}
			List<String> opts = spec.cycleOptions();
			if (opts.isEmpty()) {
				return;
			}
			String cur = config.getCycle(spec.id());
			int idx = opts.indexOf(cur);
			String next = opts.get((idx + 1) % opts.size());
			config.setCycle(spec.id(), next);
			onChange.accept(spec.triggersVisualRefresh());
		});
		this.resetBtn = new DreamStoneButton(0, 0, RESET_WIDTH, CONTROL_HEIGHT, "重置", () -> {
			if (DreamUiStyle.isReadOnlyLocked() || this.depOff) {
				return;
			}
			config.resetOption(spec.id());
			onChange.accept(spec.triggersVisualRefresh());
		});
	}

	@Override
	public void refreshState(boolean locked) {
		String val = this.config.getCycle(this.spec.id());
		this.depOff = !this.spec.isDependencyMet(this.config);
		boolean disabled = locked || this.depOff;

		boolean isRec = this.spec.recommendedCycleOption() != null && this.spec.recommendedCycleOption().equals(val);
		if (isRec) {
			this.cycleBtn.setMessage(
				Component.literal(val + " ").withStyle(ChatFormatting.WHITE)
					.append(Component.literal("(Dream 推荐)").withStyle(ChatFormatting.GREEN))
			);
			this.cycleBtn.setTheme(DreamStoneButton.Theme.DREAM);
		} else {
			this.cycleBtn.setMessage(Component.literal(val));
			this.cycleBtn.setTheme(DreamStoneButton.Theme.NORMAL);
		}
		this.cycleBtn.active = !disabled;
		this.cycleBtn.setAlpha(this.depOff ? 0.45F : 1.0F);

		this.resetBtn.active = !disabled && !this.config.isVanilla(this.spec);
		this.resetBtn.setAlpha(this.depOff ? 0.45F : 1.0F);
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		int x = this.getContentX();
		int y = this.getContentY();
		int w = this.getContentWidth();
		int h = this.getContentHeight();
		extractOptionRowFrame(graphics, x, y, w, h, hovered, this.spec, this.config, this.depOff);

		int contentRight = x + w - 4;
		int btnY = y + (h - CONTROL_HEIGHT) / 2;
		this.cycleBtn.setPosition(controlX(contentRight), btnY);
		this.resetBtn.setPosition(resetX(contentRight), btnY);
		this.cycleBtn.extractRenderState(graphics);
		this.resetBtn.extractRenderState(graphics);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return List.of(this.cycleBtn, this.resetBtn);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return List.of(this.cycleBtn, this.resetBtn);
	}
}
