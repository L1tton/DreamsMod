package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.OptionSpec;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/**
 * Slider row with MaLiLib-style [✎] inline precision {@link DreamEditBox} toggle (supports 4-decimal inputs like 0.9929).
 * Dragging updates local preview only; C2S sync fires on slider release, Enter/[✓], or [重置].
 */
public class DreamSliderEditRow extends DreamOptionRowBase {
	private static final int EDIT_BTN_WIDTH = 20;
	private static final int SLIDER_WIDTH = CONTROL_WIDTH - EDIT_BTN_WIDTH - 2; // 114

	private final OptionSpec spec;
	private final PlayerDreamsConfig config;
	private final Consumer<Boolean> onCommitChange;
	private final Runnable onPreviewRefresh;
	private final DreamSliderWidget slider;
	private final DreamStoneButton editBtn;
	private final DreamEditBox editBox;
	private final DreamStoneButton confirmBtn;
	private final DreamStoneButton resetBtn;
	private boolean editing;
	private boolean depOff;
	private boolean locked;

	public DreamSliderEditRow(
		OptionSpec spec,
		PlayerDreamsConfig config,
		Runnable onPreviewRefresh,
		Consumer<Boolean> onCommitChange
	) {
		this.spec = spec;
		this.config = config;
		this.onPreviewRefresh = onPreviewRefresh;
		this.onCommitChange = onCommitChange;

		this.resetBtn = new DreamStoneButton(0, 0, RESET_WIDTH, CONTROL_HEIGHT, "重置", () -> {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
				return;
			}
			this.editing = false;
			this.setFocused(null);
			config.resetOption(spec.id());
			this.onCommitChange.accept(spec.triggersVisualRefresh());
		});

		this.slider = new DreamSliderWidget(
			0, 0, SLIDER_WIDTH, CONTROL_HEIGHT,
			valueToRatio(config.getDouble(spec.id())),
			ratio -> spec.formatNumber(config.getDouble(spec.id())),
			this::onSliderPreview,
			() -> {
				if (!DreamUiStyle.isReadOnlyLocked() && !this.locked && !this.depOff) {
					this.onCommitChange.accept(spec.triggersVisualRefresh());
				}
			}
		);

		this.editBtn = new DreamStoneButton(0, 0, EDIT_BTN_WIDTH, CONTROL_HEIGHT, "✎", this::enterEditMode).withTakeFocus(false);

		this.editBox = new DreamEditBox(Minecraft.getInstance().font, 0, 0, SLIDER_WIDTH, CONTROL_HEIGHT, Component.literal(spec.name()))
			.withOnEnter(this::commitInlineEdit)
			.withOnEscape(this::cancelInlineEdit)
			.withOnBlur(this::commitInlineEdit);
		this.editBox.setMaxLength(20);

		this.confirmBtn = new DreamStoneButton(0, 0, EDIT_BTN_WIDTH, CONTROL_HEIGHT, "✓", this::commitInlineEdit)
			.withTheme(DreamStoneButton.Theme.DREAM)
			.withTakeFocus(false);
	}

	private double valueToRatio(double value) {
		double span = this.spec.max() - this.spec.min();
		if (span <= 0.0) {
			return 0.0;
		}
		return Math.clamp((value - this.spec.min()) / span, 0.0, 1.0);
	}

	private double ratioToValue(double ratio) {
		return this.spec.min() + Math.clamp(ratio, 0.0, 1.0) * (this.spec.max() - this.spec.min());
	}

	private void onSliderPreview(double ratio) {
		if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
			return;
		}
		double v = this.spec.snapSlider(ratioToValue(ratio));
		this.config.setDouble(this.spec.id(), v);
		this.slider.setDreamHighlighted(this.config.isDreamMatch(this.spec));
		this.resetBtn.active = !this.locked && !this.depOff && !this.config.isVanilla(this.spec);
		this.onPreviewRefresh.run();
	}

	private void enterEditMode() {
		if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
			return;
		}
		this.editing = true;
		double cur = this.config.getDouble(this.spec.id());
		this.editBox.setValue(String.format(Locale.ROOT, "%." + this.spec.decimals() + "f", cur));
		this.editBox.moveCursorToEnd(false);
		this.editBox.setHighlightPos(0);
		this.setFocused(this.editBox);
	}

	private void commitInlineEdit() {
		if (!this.editing) {
			return;
		}
		if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
			this.editing = false;
			this.setFocused(null);
			return;
		}
		String raw = this.editBox.getValue().trim();
		try {
			double parsed = Double.parseDouble(raw);
			double clamped = this.spec.clampDouble(parsed);
			this.config.setDouble(this.spec.id(), clamped);
		} catch (NumberFormatException ignored) {
			// Keep previous valid value
		}
		this.editing = false;
		this.setFocused(null);
		this.onCommitChange.accept(this.spec.triggersVisualRefresh());
	}

	@Override
	public boolean isEditingInline() {
		return this.editing;
	}

	@Override
	public boolean cancelInlineEdit() {
		if (!this.editing) {
			return false;
		}
		this.editing = false;
		this.setFocused(null);
		return true;
	}

	@Override
	public void flushPending() {
		if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
			this.discardPending();
			return;
		}
		if (this.editing) {
			commitInlineEdit();
		} else {
			this.slider.flushPendingCommit();
		}
	}

	@Override
	public void discardPending() {
		this.editing = false;
		this.setFocused(null);
		this.slider.discardPendingCommit();
	}

	@Override
	public void refreshState(boolean locked) {
		this.locked = locked;
		this.depOff = !this.spec.isDependencyMet(this.config);
		boolean disabled = locked || this.depOff;
		if (disabled && this.editing) {
			this.editing = false;
		}
		float alpha = this.depOff ? 0.45F : 1.0F;

		this.slider.setRatioSilently(valueToRatio(this.config.getDouble(this.spec.id())));
		this.slider.setDreamHighlighted(this.config.isDreamMatch(this.spec));
		this.slider.active = !disabled;
		this.slider.setAlpha(alpha);

		this.editBtn.active = !disabled;
		this.editBtn.setAlpha(alpha);

		this.editBox.setEditable(!disabled);
		this.editBox.active = !disabled;

		this.confirmBtn.active = !disabled;
		this.confirmBtn.setAlpha(alpha);

		this.resetBtn.active = !disabled && !this.config.isVanilla(this.spec);
		this.resetBtn.setAlpha(alpha);
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		int x = this.getContentX();
		int y = this.getContentY();
		int w = this.getContentWidth();
		int h = this.getContentHeight();
		extractOptionRowFrame(graphics, x, y, w, h, hovered, this.spec, this.config, this.depOff);

		int contentRight = x + w - 4;
		int ctrlX = controlX(contentRight);
		int btnY = y + (h - CONTROL_HEIGHT) / 2;

		if (this.editing) {
			this.editBox.setPosition(ctrlX, btnY);
			this.confirmBtn.setPosition(ctrlX + SLIDER_WIDTH + 2, btnY);
			this.editBox.extractRenderState(graphics);
			this.confirmBtn.extractRenderState(graphics);
		} else {
			this.slider.setPosition(ctrlX, btnY);
			this.editBtn.setPosition(ctrlX + SLIDER_WIDTH + 2, btnY);
			this.slider.extractRenderState(graphics);
			this.editBtn.extractRenderState(graphics);
		}

		this.resetBtn.setPosition(resetX(contentRight), btnY);
		this.resetBtn.extractRenderState(graphics);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return this.editing
			? List.of(this.editBox, this.confirmBtn, this.resetBtn)
			: List.of(this.slider, this.editBtn, this.resetBtn);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return this.editing
			? List.of(this.editBox, this.confirmBtn, this.resetBtn)
			: List.of(this.slider, this.editBtn, this.resetBtn);
	}
}
