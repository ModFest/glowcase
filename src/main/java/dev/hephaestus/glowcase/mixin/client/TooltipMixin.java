package dev.hephaestus.glowcase.mixin.client;

import dev.hephaestus.glowcase.client.util.TooltipCow;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @author Ampflower
 **/
@Mixin(Tooltip.class)
public class TooltipMixin implements TooltipCow {

	@Shadow
	@Final
	private @Nullable Component narration;

	@Shadow
	@Final
	private Optional<TooltipComponent> component;

	@Shadow
	@Final
	private @Nullable Identifier style;

	@Shadow
	@Final
	private List<Component> messages;

	@Shadow
	@Final
	private @Nullable Component title;

	@Shadow
	@Final
	private boolean extraSpaceAfterTitle;

	@Shadow
	@Final
	private boolean besideCursor;

	@Shadow
	@Final
	private boolean splitLines;

	// I mean in theory we could also just do (Tooltip)(Object)new Self(), but this is stricter,
	// and would yield more clear errors that aren't just random mid-runtime explosions.
	@Invoker("<init>")
	private static Tooltip invokeConstructor(
		final @Nullable Component title,
		final List<Component> messages,
		final @Nullable Component narration,
		final Optional<TooltipComponent> component,
		final @Nullable Identifier style,
		final boolean extraSpaceAfterTitle,
		final boolean besideCursor,
		final boolean splitLines
	) {
		throw new AssertionError();
	}

	@Unique
	private Tooltip copyWithMessages(final List<Component> messages) {
		return invokeConstructor(
			this.title,
			messages,
			this.narration,
			this.component,
			this.style,
			this.extraSpaceAfterTitle,
			this.besideCursor,
			this.splitLines
		);
	}

	@Override
	public Tooltip glowcase$prependLine(final Component component) {
		var m = new ArrayList<>(this.messages);
		m.addFirst(component);
		return this.copyWithMessages(m);
	}

	@Override
	public Tooltip glowcase$appendLine(final Component component) {
		var m = new ArrayList<>(this.messages);
		m.add(component);
		return this.copyWithMessages(m);
	}
}
