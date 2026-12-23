package dev.hephaestus.glowcase.client.gui.screen.ingame;

import dev.hephaestus.glowcase.block.entity.TextBlockEntity;
import dev.hephaestus.glowcase.client.GlowcaseClient;
import dev.hephaestus.glowcase.client.gui.widget.ingame.AnchorPositionGridWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.IconButtonWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.SuggestionListWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.color.HexColorEditBox;
import dev.hephaestus.glowcase.client.gui.widget.ingame.color.picker.ColorPickerWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.number.Vec3FieldsWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.slider.EditableSliderWidget;
import dev.hephaestus.glowcase.client.gui.widget.ingame.tab.GlowcaseTab;
import dev.hephaestus.glowcase.client.gui.widget.ingame.tab.GlowcaseTabNavBar;
import dev.hephaestus.glowcase.client.gui.widget.ingame.text.GlowcaseMultilineEditBox;
import dev.hephaestus.glowcase.client.gui.widget.ingame.text.UndoRedoButtonsWidget;
import dev.hephaestus.glowcase.client.util.Tooltips;
import dev.hephaestus.glowcase.packet.C2SEditTextBlock;
import dev.hephaestus.glowcase.util.TextJustify;
import dev.hephaestus.glowcase.util.ZOffset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class TextBlockEditScreen extends TextEditorScreen implements BlockEditor<TextBlockEntity> {
	private final TextBlockEntity textBlockEntity;

	private GlowcaseMultilineEditBox glowcaseEditBox;
	private UndoRedoButtonsWidget undoRedoButtons;
	private HexColorEditBox colorEntryWidget;
	private HexColorEditBox backgroundColorEntryWidget;

	private ColorPickerWidget colorPickerWidget;
	private SuggestionListWidget<Identifier> fontSuggestionWidget; // TODO - Preview font beside name :)

	private Button zFrontButton;
	private Button zCenterButton;
	private Button zBackButton;
	private Button insertFontButton;

	private AnchorPositionGridWidget anchorGrid;
	private CycleButton<Boolean> textShadowButton;
	private Vec3FieldsWidget offsetWidgets;
	private Vec3FieldsWidget rotationWidgets;

	public TextBlockEditScreen(TextBlockEntity textBlockEntity) {
		this.textBlockEntity = textBlockEntity;
	}

	@Override
	public void init() {
		super.init();

		this.glowcaseEditBox = GlowcaseMultilineEditBox.builder(
			this.font, this.textBlockEntity.lines, 2, 25, this.width - 4, this.height - 28,
			parsedLines -> {
				this.textBlockEntity.lines = new ArrayList<>(parsedLines);
				this.textBlockEntity.rebake(true);
			}
		).build();
		this.glowcaseEditBox.updateSettings(this.textBlockEntity.color, this.textBlockEntity.shadow, this.textBlockEntity.textAlignment);
		this.glowcaseEditBox.textField.seekCursor(Whence.ABSOLUTE, 0);
		this.glowcaseEditBox.checkAndSetUndoHistory(this.textBlockEntity.getAttachedOrCreate(GlowcaseClient.UNDO_HISTORY_ATTACHMENT));

		this.addRenderableWidget(this.glowcaseEditBox);

		this.colorPickerWidget = this.createColorPickerWidget();

		List<AbstractWidget> editTabWidgets = this.initEditTabWidgets();
		List<AbstractWidget> viewTabWidgets = this.initViewTabWidgets();

		GlowcaseTabNavBar tabNavBar = GlowcaseTabNavBar.builder(
				this.width, height -> {
					this.glowcaseEditBox.setY(height + 3);
				})
			.setY(2)
			.setWidgetAreaPadding(2)
			.addTabs(
				new GlowcaseTab(
					Component.literal("Edit"), 20,
					editTabWidgets
				),
				new GlowcaseTab(
					Component.literal("View"), 42,
					viewTabWidgets
				)
			).build();
		this.addRenderableWidget(tabNavBar);
	}

	public List<AbstractWidget> initEditTabWidgets() {
		// nav bar y padding (2) + tab button height (20) + widget area padding (1) = 23;
		int firstRowY = 23;

		this.undoRedoButtons = UndoRedoButtonsWidget.builder(this.glowcaseEditBox).build();

		EditableSliderWidget scaleSlider = EditableSliderWidget.builder(
				this.font, this.textBlockEntity.scale, 0.125f, 16,
				aFloat -> Component.translatable("gui.glowcase.scale_value", aFloat),
				aFloat -> {
					this.textBlockEntity.scale = aFloat;
					this.textBlockEntity.rebake(true);
				})
			.setStep(0.125f)
			.setWidth(113)
			.build();
		scaleSlider.setTooltip(Tooltip.create(Component.translatable("gui.glowcase.text_scale_slider")));

		this.colorEntryWidget = HexColorEditBox.builder(this.minecraft.font, 0, 0,
				() -> this.textBlockEntity.color, color -> {
					this.textBlockEntity.color = color;
					this.textBlockEntity.rebake(true);
					this.glowcaseEditBox.setTextColor(color);
				}
			)
			.setEditableAlpha(true)
			.setPickerMinAlpha(0.102f) // Equal to 1A in hex, lower alpha values are skipped in rendering I believe
			.setColorPickerWidget(this.colorPickerWidget)
			.build();
		this.colorEntryWidget.setTooltip(Tooltip.create(Component.translatable("gui.glowcase.text_color")));

		this.backgroundColorEntryWidget = HexColorEditBox.builder(this.minecraft.font, 0, 0,
				() -> this.textBlockEntity.backgroundColor, color -> {
					this.textBlockEntity.backgroundColor = color;
					this.textBlockEntity.rebake(true);
				}
			)
			.setEditableAlpha(true)
			.setPickerDefaultAlpha(0x40 / 255.f)
			.setColorPickerWidget(this.colorPickerWidget)
			.build();
		this.backgroundColorEntryWidget.setTooltip(Tooltip.create(Component.translatable("gui.glowcase.background_color")));

		this.addRenderableWidget(this.undoRedoButtons);
		this.addRenderableWidget(scaleSlider);
		this.initFormattingButtons(0, 0, 0);
		this.addRenderableWidget(this.colorEntryWidget);
		this.addRenderableWidget(this.backgroundColorEntryWidget);

		LinearLayout editTabLayout = LinearLayout.horizontal().spacing(2);
		editTabLayout.addChild(this.undoRedoButtons, LayoutSettings.defaults().paddingRight(6));
		editTabLayout.addChild(scaleSlider, LayoutSettings.defaults().paddingRight(6));
		for (Button formattingButton : this.formattingButtons) {
			editTabLayout.addChild(formattingButton);
		}
		editTabLayout.addChild(this.colorEntryWidget, LayoutSettings.defaults().paddingLeft(6));
		editTabLayout.addChild(this.backgroundColorEntryWidget, LayoutSettings.defaults().paddingLeft(2));

		editTabLayout.arrangeElements(); // Setup initial positioning
		FrameLayout.centerInRectangle(editTabLayout, 0, firstRowY, this.width, firstRowY); // Finish positioning

		List<AbstractWidget> editTabWidgets = new ArrayList<>(this.formattingButtons);
		editTabWidgets.add(this.undoRedoButtons);
		editTabWidgets.add(scaleSlider);
		editTabWidgets.add(this.colorEntryWidget);
		editTabWidgets.add(this.backgroundColorEntryWidget);
		return editTabWidgets;
	}

	public List<AbstractWidget> initViewTabWidgets() {
		int firstRowY = 24;
		int secondRowY = firstRowY + 22;

		this.initJustifyButtons(0, 0, 0);

		this.zFrontButton = Button.builder(Component.translatable("gui.glowcase.front"), button -> {
			this.textBlockEntity.offset = ZOffset.FRONT.setZ(this.textBlockEntity.offset);
			this.textBlockEntity.rebake(true);
			this.updateSelectedZButton();
		}).size(50, 20).build();
		this.zCenterButton = Button.builder(Component.translatable("gui.glowcase.center"), button -> {
			this.textBlockEntity.offset = ZOffset.CENTER.setZ(this.textBlockEntity.offset);
			this.textBlockEntity.rebake(true);
			this.updateSelectedZButton();
		}).size(50, 20).build();
		this.zBackButton = Button.builder(Component.translatable("gui.glowcase.back"), button -> {
			this.textBlockEntity.offset = ZOffset.BACK.setZ(this.textBlockEntity.offset);
			this.textBlockEntity.rebake(true);
			this.updateSelectedZButton();
		}).size(50, 20).build();
		this.updateSelectedZButton();

		this.anchorGrid = new AnchorPositionGridWidget(
			0,
			0,
			this.textBlockEntity.anchor,
			anchor -> {
				final boolean shift = this.minecraft.hasShiftDown();
				final boolean alt = this.minecraft.hasAltDown();

				// shift = suppress syncing offset to anchor
				// alt = only set offset, keep anchor as-is
				// alt+shift = always sync offset to anchor

				final var oldAnchor = this.textBlockEntity.anchor;

				if (!shift | alt) {
					final double oldX = oldAnchor.getX() * 0.5d;
					final double oldY = oldAnchor.getY() * 0.5d;
					final var oldOffset = this.textBlockEntity.offset;

					if (alt || oldOffset.x() == oldX && oldOffset.y() == oldY) {
						final var newOffset = new Vec3(
							anchor.getX() * 0.5d,
							anchor.getY() * 0.5d,
							oldOffset.z()
						);

						this.textBlockEntity.offset = newOffset;
						this.offsetWidgets.setVec(newOffset);
					}
				}

				this.textBlockEntity.anchor = anchor;
				/*
				TODO: make the logic friendly to alt-only.
				if (!alt | shift) {
				} else {
					this.anchorGrid.anchor = oldAnchor;
				}
				*/
				this.textBlockEntity.rebake(true);
			});

		this.textShadowButton = CycleButton.onOffBuilder(this.textBlockEntity.shadow).create(
			Component.translatable("gui.glowcase.text_shadow"),
			(button, shadow) -> {
				this.textBlockEntity.shadow = shadow;
				this.textBlockEntity.rebake(true);
				this.glowcaseEditBox.setTextShadow(shadow);
			}
		);
		this.textShadowButton.setWidth(100);

		this.insertFontButton = IconButtonWidget.builder(Component.literal("Aa"), button -> {
				this.fontSuggestionWidget.setPosition(this.insertFontButton.getRight() - 200, this.insertFontButton.getBottom());
				if (this.fontSuggestionWidget.hasSuggestions()) {
					this.fontSuggestionWidget.updateSuggestions(new ArrayList<>(), "", this);
				} else {
					this.fontSuggestionWidget.updateSuggestions(getAvailableFontIds(), "", this);
				}
			}).bounds(0, 0, 20, 20)
			.tooltip(Tooltip.create(Component.translatable("gui.glowcase.insert_font")))
			.build();

		this.fontSuggestionWidget = new SuggestionListWidget<>(
			this.insertFontButton, this.font,
			0, 0, 200, 200,
			10, 4, 10,
			identifier -> {
				// TODO - The logic behind this will need some updating if a Block Font button is ever added
				this.insertTag("font '" + identifier.toString() + "'");
				this.fontSuggestionWidget.updateSuggestions(new ArrayList<>(), "", this);
			},
			Identifier::toString
		);
		this.fontSuggestionWidget.updateSuggestions(new ArrayList<>(), "", this);

		this.offsetWidgets = Vec3FieldsWidget.builder(this.font, this.textBlockEntity.offset)
			.setWidth(106)
			.setEditBoxCharacterLimit(5)
			.setTooltips(Tooltips.OFFSET_AXES)
			.setOnValueChange(vec3 -> {
				this.textBlockEntity.offset = vec3;
				this.textBlockEntity.rebake(true);
			})
			.build();
		this.rotationWidgets = Vec3FieldsWidget.builder(this.font, this.textBlockEntity.rotation)
			.setWidth(106)
			.setRotation(true)
			.setEditBoxCharacterLimit(5)
			.setOnValueChange(vec3 -> {
				this.textBlockEntity.rotation = vec3;
				this.textBlockEntity.rebake(true);
			})
			.build();

		this.addRenderableWidget(this.zFrontButton);
		this.addRenderableWidget(this.zCenterButton);
		this.addRenderableWidget(this.zBackButton);
		this.addRenderableWidget(this.anchorGrid);
		this.addRenderableWidget(this.textShadowButton);

		this.addRenderableWidget(this.offsetWidgets);
		this.addRenderableWidget(this.rotationWidgets);
		this.addRenderableWidget(this.insertFontButton);

		LinearLayout viewTabFirstRowLayout = LinearLayout.horizontal().spacing(2);
		viewTabFirstRowLayout.addChild(this.justifyLeftButton);
		viewTabFirstRowLayout.addChild(this.justifyCenterButton, LayoutSettings.defaults().paddingLeft(-2));
		viewTabFirstRowLayout.addChild(this.justifyRightButton, LayoutSettings.defaults().paddingLeft(-2).paddingRight(4));
		viewTabFirstRowLayout.addChild(this.zFrontButton);
		viewTabFirstRowLayout.addChild(this.zCenterButton, LayoutSettings.defaults().paddingLeft(-2));
		viewTabFirstRowLayout.addChild(this.zBackButton, LayoutSettings.defaults().paddingLeft(-2).paddingRight(2));
		viewTabFirstRowLayout.addChild(this.anchorGrid, LayoutSettings.defaults().paddingRight(4));
		viewTabFirstRowLayout.addChild(this.textShadowButton);

		viewTabFirstRowLayout.arrangeElements(); // Setup initial positioning
		FrameLayout.centerInRectangle(viewTabFirstRowLayout, 0, firstRowY, this.width, 42); // Finish positioning

		this.rotationWidgets.setPosition(this.anchorGrid.getX() - 4 - this.rotationWidgets.getWidth(), secondRowY);
		this.offsetWidgets.setPosition(this.rotationWidgets.getX() - 4 - this.offsetWidgets.getWidth(), secondRowY);
		this.insertFontButton.setPosition(this.anchorGrid.getRight() + 6, secondRowY);

		return List.of(
			this.justifyRightButton, this.justifyCenterButton, this.justifyLeftButton,
			this.zFrontButton, this.zCenterButton, this.zBackButton,
			this.anchorGrid, this.textShadowButton,
			this.offsetWidgets, this.rotationWidgets, this.insertFontButton
		);
	}

	@Override
	protected TextJustify getJustify() {
		return this.textBlockEntity.textAlignment;
	}

	@Override
	protected void setJustify(final TextJustify justify) {
		this.textBlockEntity.textAlignment = justify;
		this.glowcaseEditBox.setTextAlignment(justify);
	}

	public void updateSelectedZButton() {
		final double z = this.textBlockEntity.offset.z();
		this.zFrontButton.active = z != ZOffset.FRONT.offset;
		this.zCenterButton.active = z != ZOffset.CENTER.offset;
		this.zBackButton.active = z != ZOffset.BACK.offset;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		this.fontSuggestionWidget.extractRenderState(graphics);
		this.extractColorPicker(graphics);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.keyPressedColorPicker(event)) return true;
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (mouseClickedColorPicker(event, doubleClick)) return true;
		if (this.fontSuggestionWidget.mouseClicked(event, doubleClick)) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.fontSuggestionWidget.draggingScrollbar && this.fontSuggestionWidget.mouseDragged(event, dx, dy)) return true;
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (this.fontSuggestionWidget.isFocused() && this.fontSuggestionWidget.isMouseOver(x, y)
			&& this.fontSuggestionWidget.mouseScrolled(x, y, scrollX, scrollY)) return true;
		return super.mouseScrolled(x, y, scrollX, scrollY);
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
	public TextBlockEntity getBlockEntity() {
		return this.textBlockEntity;
	}

	@Override
	public @Nullable CustomPacketPayload getUpdatePayload() {
		return C2SEditTextBlock.of(textBlockEntity);
	}

	@Override
	public void onClose() {
		super.onClose();
		this.textBlockEntity.setAttached(GlowcaseClient.UNDO_HISTORY_ATTACHMENT, this.glowcaseEditBox.saveAndGetUndoHistory());
	}

	// This is so cursed but it gives the best order of fonts given the amount of repetitive entries
	// Some number of fonts have duplicate entries within an "include" folder, which may or may not work with QuickText
	// Minecraft fonts are listed first (predefined order), while remaining fonts come afterward
	// Any fonts within the "include" folder, Minecraft or external, are omitted
	public static List<Identifier> getAvailableFontIds() {
		ResourceManager manager = Minecraft.getInstance().getResourceManager();
		FileToIdConverter converter = FileToIdConverter.json("font");
		List<Identifier> availableFonts = new ArrayList<>(); // All available fonts, including "include" folder entries
		List<Identifier> fontsInOrder = new ArrayList<>(); // List of fonts to return
		fontsInOrder.add(Identifier.withDefaultNamespace("default")); // Set proper order of Vanilla's builtin fonts
		fontsInOrder.add(Identifier.withDefaultNamespace("alt"));
		fontsInOrder.add(Identifier.withDefaultNamespace("illageralt"));
		fontsInOrder.add(Identifier.withDefaultNamespace("uniform"));

		for (Map.Entry<Identifier, List<Resource>> fontEntry : converter.listMatchingResourceStacks(manager).entrySet()) {
			Identifier fontName = converter.fileToId(fontEntry.getKey());
			availableFonts.add(fontName);
		}

		for (Iterator<Identifier> iterator = availableFonts.iterator(); iterator.hasNext(); ) {
			Identifier id = iterator.next();
			if (id.getNamespace().equals("minecraft") && !id.getPath().contains("include/")) {
				iterator.remove();
				if (fontsInOrder.contains(id)) continue; // Likely because we added the builtin fonts already
				fontsInOrder.add(id);
			}
		}

		for (Iterator<Identifier> iterator = availableFonts.iterator(); iterator.hasNext(); ) {
			Identifier id =  iterator.next();
			if (!id.getPath().contains("include/")) {
				iterator.remove();
				if (fontsInOrder.contains(id)) continue; // Shouldn't happen but just in case
				fontsInOrder.add(id);
			}
		}

		return fontsInOrder;
	}
}
