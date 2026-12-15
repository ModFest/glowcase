package dev.hephaestus.glowcase.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import dev.hephaestus.glowcase.Glowcase;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import org.apache.commons.lang3.Validate;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Liberally stolen from ballotbox, which literally stole it from ModMenu. Thanks ModMenu!
 */
public class ModMetaUtil {
	private static final Map<Path, ExternalTextureProvider> modIconCache = new HashMap<>();

	public static ExternalTextureProvider createIcon(ModContainer iconSource, String iconPath) {
		try {
			Optional<Path> optionalPath = iconSource.findPath(iconPath);

			if(optionalPath.isEmpty()) {
				Glowcase.LOGGER.warn("Missing icon for source {}", iconSource);
				return null;
			}

			Path path = optionalPath.get();

			var cachedIcon = modIconCache.get(path);
			if (cachedIcon != null) {
				return cachedIcon;
			}
			cachedIcon = modIconCache.get(path);
			if (cachedIcon != null) {
				return cachedIcon;
			}
			try (InputStream inputStream = Files.newInputStream(path)) {
				NativeImage image = NativeImage.read(Objects.requireNonNull(inputStream));
				Validate.validState(image.getHeight() == image.getWidth(), "Must be square icon");
				TextureResources tex = TextureResources.from2dImage(() -> "Mod " + iconPath, image);
				ExternalTextureProvider provider = new ExternalTextureProvider(tex);
				modIconCache.put(path, provider);
				return provider;
			}

		} catch (IllegalStateException e) {
			if (e.getMessage().equals("Must be square icon")) {
				Glowcase.LOGGER.error("Mod icon must be a square for icon source {}: {}",
					iconSource.getMetadata().getId(),
					iconPath,
					e
				);
			}

			return null;
		} catch (Throwable t) {
			if (!iconPath.equals("assets/" + iconSource.getMetadata().getId() + "/icon.png")) {
				Glowcase.LOGGER.error("Invalid mod icon for icon source {}: {}", iconSource.getMetadata().getId(), iconPath, t);
			}
			return null;
		}
	}

	public static ExternalTextureProvider getMissingIcon() {
		return createIcon(
			FabricLoader.getInstance()
				.getModContainer(Glowcase.MODID)
				.orElseThrow(() -> new RuntimeException("Cannot get ModContainer for Fabric mod with id " + Glowcase.MODID)),
			"assets/" + Glowcase.MODID + "/unknown_icon.png"
		);
	}

	public static ExternalTextureProvider getIcon(ModContainer mod, int preferredSize) {
		if (mod == null) return getMissingIcon();
		ModMetadata meta = mod.getMetadata();
		String modId = meta.getId();
		String iconPath = meta.getIconPath(preferredSize).orElse("assets/" + modId + "/icon.png");
		final String finalIconSourceId = modId;
		ModContainer iconSource = FabricLoader.getInstance()
			.getModContainer(modId)
			.orElseThrow(() -> new RuntimeException("Cannot get ModContainer for Fabric mod with id " + finalIconSourceId));
		var icon = createIcon(iconSource, iconPath);
		if (icon == null) return getMissingIcon();
		return icon;
	}
}
