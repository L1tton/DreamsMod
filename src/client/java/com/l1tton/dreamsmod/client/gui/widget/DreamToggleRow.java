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
 * Boolean toggle option row (green "开启" / red "关闭") with Dream recommendation highlight and single-item [重置].
 */
public class DreamToggleRow extends DreamOptionRowBase {
	private final OptionSpec spec;
	private final PlayerDreamsConfig config;
	private final DreamStoneButton toggleBtn;
	private final DreamStoneButton resetBtn;
	private boolean depOff;

	public DreamToggleRow(OptionSpec spec, PlayerDreamsConfig config, Consumer<Boolean> onChange) {
		this.spec = spec;
		this.config = config;
		this.toggleBtn = new DreamStoneButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT, Component.empty(), () -> {
			if (DreamUiStyle.isReadOnlyLocked() || this.depOff) {
				return;
			}
			boolean next = !config.getBool(spec.id());
			config.setBool(spec.id(), next);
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
		boolean val = this.config.getBool(this.spec.id());
		this.depOff = !this.spec.isDependencyMet(this.config);
		boolean disabled = locked || this.depOff;

		this.toggleBtn.setMessage(val
			? Component.literal("开启").withStyle(ChatFormatting.GREEN)
			: Component.literal("关闭").withStyle(ChatFormatting.RED));
		this.toggleBtn.setTheme(val && this.spec.dreamRecommendedBool() ? DreamStoneButton.Theme.DREAM : DreamStoneButton.Theme.NORMAL);
		this.toggleBtn.active = !disabled;
		this.toggleBtn.setAlpha(this.depOff ? 0.45F : 1.0F);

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
		this.toggleBtn.setPosition(controlX(contentRight), btnY);
		this.resetBtn.setPosition(resetX(contentRight), btnY);
		this.toggleBtn.extractRenderState(graphics);
		this.resetBtn.extractRenderState(graphics);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return List.of(this.toggleBtn, this.resetBtn);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return List.of(this.toggleBtn, this.resetBtn);
	}
}
