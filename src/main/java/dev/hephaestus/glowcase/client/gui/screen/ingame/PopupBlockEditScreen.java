package dev.hephaestus.glowcase.client.gui.screen.ingame;

import dev.hephaestus.glowcase.block.entity.HyperlinkBlockEntity;
import dev.hephaestus.glowcase.block.entity.PopupBlockEntity;
import dev.hephaestus.glowcase.client.GlowcaseClient;
import dev.hephaestus.glowcase.client.gui.widget.ingame.GlowcaseEditBox;
import dev.hephaestus.glowcase.client.gui.widget.ingame.color.HexColorEditBox;
import dev.hephaestus.glowcase.client.gui.widget.ingame.color.picker.ColorPickerWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.text.GlowcaseMultilineEditBox;
import dev.hephaestus.glowcase.client.gui.widget.ingame.text.UndoRedoButtonsWidget;
import dev.hephaestus.glowcase.packet.C2SEditPopupBlock;
import dev.hephaestus.glowcase.util.TextJustify;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

public class PopupBlockEditScreen extends TextEditorScreen implements BlockEditor<PopupBlockEntity> {
	private final PopupBlockEntity popupBlockEntity;

	private GlowcaseMultilineEditBox glowcaseEditBox;
	private UndoRedoButtonsWidget undoRedoButtons;
	private GlowcaseEditBox titleEntryWidget;

	private HexColorEditBox colorEntryWidget;

	private ColorPickerWidget colorPickerWidget;

	public PopupBlockEditScreen(PopupBlockEntity blockEntity) {
		this.popupBlockEntity = blockEntity;
	}

	@Override
	public void init() {
		super.init();
		int innerPadding = this.width / 100;

		int titleY = 2;
		int buttonsRowY = titleY + 20 + 1;
		int editBoxY = buttonsRowY + 20;

		this.glowcaseEditBox = GlowcaseMultilineEditBox.builder(
			this.font, this.popupBlockEntity.lines,
			2, editBoxY, this.width - 4, this.height - 40 - innerPadding,
			parsedLines -> {
				this.popupBlockEntity.lines = parsedLines;
				this.popupBlockEntity.renderDirty = true;
			}
		).build();
		this.glowcaseEditBox.updateSettings(this.popupBlockEntity.color, true, this.popupBlockEntity.textAlignment);
		this.glowcaseEditBox.checkAndSetUndoHistory(this.popupBlockEntity.getAttachedOrCreate(GlowcaseClient.UNDO_HISTORY_ATTACHMENT));
		this.undoRedoButtons = UndoRedoButtonsWidget.builder(this.glowcaseEditBox).build();

		this.titleEntryWidget = new GlowcaseEditBox(this.font, this.width / 10, titleY, 8 * this.width / 10, 20, Component.empty());
		this.titleEntryWidget.setMaxLength(HyperlinkBlockEntity.TITLE_MAX_LENGTH);
		this.titleEntryWidget.setValue(this.popupBlockEntity.title);
		this.titleEntryWidget.setHint(Component.translatable("gui.glowcase.title"));
		this.titleEntryWidget.setResponder(value -> {
			this.popupBlockEntity.title = value;
			this.popupBlockEntity.renderDirty = true;
		});

		this.initJustifyButtons(0, 0, 0);

		this.colorPickerWidget = createColorPickerWidget();
		this.colorEntryWidget = HexColorEditBox.builder(this.minecraft.font, 0, 0,
			() -> this.popupBlockEntity.color, color -> {
				this.popupBlockEntity.color = color;
				this.popupBlockEntity.renderDirty = true;
				this.glowcaseEditBox.setTextColor(this.popupBlockEntity.color);
			})
			.setWidth(50)
			.setColorPickerWidget(this.colorPickerWidget)
			.build();

		this.initFormattingButtons(0, 0, 0);

		this.addRenderableWidget(this.glowcaseEditBox);
		this.addRenderableWidget(this.undoRedoButtons);
		this.addRenderableWidget(this.titleEntryWidget);
		this.addRenderableWidget(this.colorEntryWidget);

		LinearLayout layout = LinearLayout.horizontal().spacing(2);
		layout.addChild(this.undoRedoButtons, LayoutSettings.defaults().paddingRight(2));
		layout.addChild(this.justifyLeftButton);
		layout.addChild(this.justifyCenterButton, LayoutSettings.defaults().paddingLeft(-2));
		layout.addChild(this.justifyRightButton, LayoutSettings.defaults().paddingLeft(-2).paddingRight(2));
		layout.addChild(this.colorEntryWidget, LayoutSettings.defaults().paddingRight(2));
		for (Button formattingButton : this.formattingButtons) {
			layout.addChild(formattingButton);
		}
		layout.arrangeElements();
		FrameLayout.centerInRectangle(layout, 0, buttonsRowY, this.width, buttonsRowY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		this.extractColorPicker(graphics);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.keyPressedColorPicker(event)) return true;
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.mouseClickedColorPicker(event, doubleClick)) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected TextJustify getJustify() {
		return this.popupBlockEntity.textAlignment;
	}

	@Override
	protected void setJustify(final TextJustify justify) {
		this.popupBlockEntity.textAlignment = justify;
		this.glowcaseEditBox.setTextAlignment(justify);
	}

	@Override
	public @Nullable CustomPacketPayload getUpdatePayload() {
		return C2SEditPopupBlock.of(popupBlockEntity);
	}

	@Override
	public PopupBlockEntity getBlockEntity() {
		return this.popupBlockEntity;
	}

	@Override
	public ColorPickerWidget getColorPickerWidget() {
		return this.colorPickerWidget;
	}

	@Override
	GlowcaseMultilineEditBox getGlowcaseMultilineEditBox() {
		return this.glowcaseEditBox;
	}

	@Override
	public void onClose() {
		super.onClose();
		this.popupBlockEntity.setAttached(GlowcaseClient.UNDO_HISTORY_ATTACHMENT, this.glowcaseEditBox.saveAndGetUndoHistory());
	}
}
