package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.InfDistanceValue;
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
 * Composite [∞ 无限 / 限距] + distance buffer slider + [✎] exact edit + [重置] row
 * for keep-open container/entity/sign reach buffers ([04]–[06]).
 */
public class DreamInfDistanceRow extends DreamOptionRowBase {
	private static final int INF_BTN_WIDTH = 44;
	private static final int EDIT_BTN_WIDTH = 20;
	private static final int SLIDER_WIDTH = CONTROL_WIDTH - INF_BTN_WIDTH - EDIT_BTN_WIDTH - 4; // 68

	private final OptionSpec spec;
	private final PlayerDreamsConfig config;
	private final Runnable onPreviewRefresh;
	private final Consumer<Boolean> onCommitChange;
	private final DreamStoneButton infBtn;
	private final DreamSliderWidget slider;
	private final DreamStoneButton editBtn;
	private final DreamEditBox editBox;
	private final DreamStoneButton confirmBtn;
	private final DreamStoneButton resetBtn;
	private boolean editing;
	private boolean depOff;
	private boolean locked;

	public DreamInfDistanceRow(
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

		this.infBtn = new DreamStoneButton(0, 0, INF_BTN_WIDTH, CONTROL_HEIGHT, Component.empty(), () -> {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
				return;
			}
			InfDistanceValue cur = config.getInfDistance(spec.id());
			this.editing = false;
			this.setFocused(null);
			config.setInfDistance(spec.id(), cur.withInfinite(!cur.infinite()));
			this.onCommitChange.accept(spec.triggersVisualRefresh());
		});

		this.slider = new DreamSliderWidget(
			0, 0, SLIDER_WIDTH, CONTROL_HEIGHT,
			valueToRatio(config.getInfDistance(spec.id()).value()),
			ratio -> {
				InfDistanceValue cur = config.getInfDistance(spec.id());
				return cur.infinite() ? "无视距离" : "+" + spec.formatNumber(cur.value());
			},
			ratio -> {
				if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff) {
					return;
				}
				InfDistanceValue cur = config.getInfDistance(spec.id());
				if (cur.infinite()) {
					return;
				}
				double v = spec.snapSlider(ratioToValue(ratio));
				config.setInfDistance(spec.id(), cur.withValue(v));
				this.resetBtn.active = !this.locked && !this.depOff && !config.isVanilla(spec);
				this.onPreviewRefresh.run();
			},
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
		this.editBox.setMaxLength(16);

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

	private void enterEditMode() {
		InfDistanceValue cur = this.config.getInfDistance(this.spec.id());
		if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.depOff || cur.infinite()) {
			return;
		}
		this.editing = true;
		this.editBox.setValue(String.format(Locale.ROOT, "%." + this.spec.decimals() + "f", cur.value()));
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
			InfDistanceValue cur = this.config.getInfDistance(this.spec.id());
			this.config.setInfDistance(this.spec.id(), cur.withValue(clamped));
		} catch (NumberFormatException ignored) {
			// Keep previous value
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
		InfDistanceValue cur = this.config.getInfDistance(this.spec.id());
		boolean sliderDisabled = disabled || cur.infinite();
		if (sliderDisabled && this.editing) {
			this.editing = false;
		}
		float baseAlpha = this.depOff ? 0.45F : 1.0F;

		this.infBtn.setMessage(Component.literal(cur.infinite() ? "∞ 无限" : "限距"));
		this.infBtn.setTheme(cur.infinite() ? DreamStoneButton.Theme.DREAM : DreamStoneButton.Theme.NORMAL);
		this.infBtn.active = !disabled;
		this.infBtn.setAlpha(baseAlpha);

		this.slider.setRatioSilently(valueToRatio(cur.value()));
		this.slider.setDreamHighlighted(false);
		this.slider.active = !sliderDisabled;
		this.slider.setAlpha(sliderDisabled ? 0.55F : baseAlpha);

		this.editBtn.active = !sliderDisabled;
		this.editBtn.setAlpha(sliderDisabled ? 0.55F : baseAlpha);

		this.editBox.setEditable(!sliderDisabled);
		this.editBox.active = !sliderDisabled;

		this.confirmBtn.active = !sliderDisabled;
		this.confirmBtn.setAlpha(baseAlpha);

		this.resetBtn.active = !disabled && !this.config.isVanilla(this.spec);
		this.resetBtn.setAlpha(baseAlpha);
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

		this.infBtn.setPosition(ctrlX, btnY);
		this.infBtn.extractRenderState(graphics);

		int sliderX = ctrlX + INF_BTN_WIDTH + 2;
		if (this.editing) {
			this.editBox.setPosition(sliderX, btnY);
			this.confirmBtn.setPosition(sliderX + SLIDER_WIDTH + 2, btnY);
			this.editBox.extractRenderState(graphics);
			this.confirmBtn.extractRenderState(graphics);
		} else {
			this.slider.setPosition(sliderX, btnY);
			this.editBtn.setPosition(sliderX + SLIDER_WIDTH + 2, btnY);
			this.slider.extractRenderState(graphics);
			this.editBtn.extractRenderState(graphics);
		}

		this.resetBtn.setPosition(resetX(contentRight), btnY);
		this.resetBtn.extractRenderState(graphics);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return this.editing
			? List.of(this.infBtn, this.editBox, this.confirmBtn, this.resetBtn)
			: List.of(this.infBtn, this.slider, this.editBtn, this.resetBtn);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return this.editing
			? List.of(this.infBtn, this.editBox, this.confirmBtn, this.resetBtn)
			: List.of(this.infBtn, this.slider, this.editBtn, this.resetBtn);
	}
}
