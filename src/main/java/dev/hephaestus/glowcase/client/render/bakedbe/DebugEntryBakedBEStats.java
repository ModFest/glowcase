package dev.hephaestus.glowcase.client.render.bakedbe;

import dev.hephaestus.glowcase.mixinsupport.BakeryRenderDebug;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class DebugEntryBakedBEStats implements DebugScreenEntry {
	private static final DebugGroup GROUP = DebugGroup.Builder.titled("Glowcase Bakery Stats").withAccentColor(0xff4444).build();

	@Override
	public void display(
		final DebugScreenDisplayer displayer,
		@Nullable final Level serverOrClientLevel,
		@Nullable final LevelChunk clientChunk,
		@Nullable final LevelChunk serverChunk
	) {
		displayer.addToGroup(GROUP, ((BakeryRenderDebug) Minecraft.getInstance().levelRenderer).glowcase$getBakeryStats());
	}

	@Override
	public boolean isAllowed(final boolean reducedDebugInfo) {
		return true;
	}
}
