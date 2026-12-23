package dev.hephaestus.glowcase.client;

import dev.hephaestus.glowcase.Glowcase;
import dev.hephaestus.glowcase.client.render.bakedbe.DebugEntryBakedBEStats;
import dev.hephaestus.glowcase.client.render.block.entity.ConfigLinkBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.EntityDisplayBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.HyperlinkBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.ItemAcceptorBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.ItemDisplayBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.ItemProviderBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.OutlineBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.ParticleDisplayBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.PopupBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.RecipeBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.ScreenBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.SoundPlayerBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.SpriteBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.block.entity.TextBlockEntityRenderer;
import dev.hephaestus.glowcase.client.render.item.ItemHandRenderer;
import dev.hephaestus.glowcase.client.render.item.NoteItemHandRenderer;
import dev.hephaestus.glowcase.client.render.item.TabletItemHandRenderer;
import dev.hephaestus.glowcase.client.render.item.tint.GlowcaseTintSource;
import dev.hephaestus.glowcase.client.undo.TextUndoHistory;
import dev.hephaestus.glowcase.client.util.NoteTextColorResource;
import dev.hephaestus.glowcase.item.ScrollableItem;
import dev.hephaestus.glowcase.mixin.AbstractContainerScreenInvoker;
import dev.hephaestus.glowcase.packet.C2SSlotScrolled;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugEntryNoop;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;

public class GlowcaseClient implements ClientModInitializer {
	public static final ResourceKey<DebugScreenEntry> RENDER_SECTION_BORDERS = registerDebugScreenEntry("render_section_borders", new DebugEntryNoop());
	public static final ResourceKey<DebugScreenEntry> BAKED_BE_STATS = registerDebugScreenEntry("baked_be_stats", new DebugEntryBakedBEStats());

	public static final Boolean RRV_LOADED = FabricLoader.getInstance().isModLoaded("rrv");
	public static final Identifier PROVIDER_CROSSHAIR_TEXTURE = Glowcase.id("hud/provider_crosshair");
	public static final ScreenImageCache screenImageCache = new ScreenImageCache();

	public static final Identifier UNDO_HISTORY_ATTACHMENT_ID = Glowcase.id("undo_history_attachment");
	public static final AttachmentType<TextUndoHistory> UNDO_HISTORY_ATTACHMENT = AttachmentRegistry.createDefaulted(
		UNDO_HISTORY_ATTACHMENT_ID, TextUndoHistory::new
	);

	private double accScroll = 0;

	@Override
	public void onInitializeClient() {
		Glowcase.proxy = new GlowcaseClientProxy();

		var berReg = (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
		BlockEntityRenderers.register(berReg, Glowcase.TEXT_BLOCK_ENTITY.get(), TextBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.HYPERLINK_BLOCK_ENTITY.get(), HyperlinkBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.CONFIG_LINK_BLOCK_ENTITY.get(), ConfigLinkBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.ITEM_DISPLAY_BLOCK_ENTITY.get(), ItemDisplayBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.POPUP_BLOCK_ENTITY.get(), PopupBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.SCREEN_BLOCK_ENTITY.get(), ScreenBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.SPRITE_BLOCK_ENTITY.get(), SpriteBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.RECIPE_BLOCK_ENTITY.get(), RecipeBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.OUTLINE_BLOCK_ENTITY.get(), OutlineBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.PARTICLE_DISPLAY_BLOCK_ENTITY.get(), ParticleDisplayBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.SOUND_BLOCK_ENTITY.get(), SoundPlayerBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.ITEM_ACCEPTOR_BLOCK_ENTITY.get(), ItemAcceptorBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.ITEM_PROVIDER_BLOCK_ENTITY.get(), ItemProviderBlockEntityRenderer::new);
		BlockEntityRenderers.register(berReg, Glowcase.ENTITY_DISPLAY_BLOCK_ENTITY.get(), EntityDisplayBlockEntityRenderer::new);

		ItemHandRenderer.register(Glowcase.TABLET_ITEM.get().asItem(), new TabletItemHandRenderer());
		ItemHandRenderer.register(Glowcase.NOTE_ITEM.get().asItem(), new NoteItemHandRenderer());

		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Glowcase.id("auto"), GlowcaseTintSource.CODEC);

		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Glowcase.id("note_txt_color"), new NoteTextColorResource());

		ScreenEvents.BEFORE_INIT.register(((client, sc, scaledWidth, scaledHeight) -> {
			if (sc instanceof AbstractContainerScreen<?> hs) {
				ScreenMouseEvents.allowMouseScroll(hs).register((screen, x, y, h, v) -> allowMouseScroll((AbstractContainerScreen<?>) screen, v));
			}
		}));

		GlowcaseClientNetworking.init();
	}

	private static ResourceKey<DebugScreenEntry> registerDebugScreenEntry(final String name, final DebugScreenEntry entry) {
		var key = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, Glowcase.id(name));
		Registry.register(BuiltInClientRegistries.DEBUG_SCREEN_ENTRY, key, entry);
		return key;
	}
	/**
	 * @author zacharybarbanell
	 */
	private boolean allowMouseScroll(AbstractContainerScreen<?> screen, double scroll) {
		var slotWidget = ((AbstractContainerScreenInvoker) screen).invokeGetSlotAt();
		if (slotWidget == null) {
			return true;
		}

		var slot = slotWidget.slot();
		var stack = slot.getItem();

		if (!(stack.getItem() instanceof ScrollableItem si)) {
			return true;
		}

		if (accScroll * scroll < 0) {
			accScroll = 0;
		}

		accScroll += scroll;

		int amount = (int) accScroll;
		if (amount == 0) {
			return true;
		}

		accScroll -= amount;
		si.scroll(stack, Minecraft.getInstance().player, amount);
		ClientPlayNetworking.send(new C2SSlotScrolled(screen.getMenu().containerId, screen.getMenu().getStateId(), slot.index, amount));

		return false;
	}
}
