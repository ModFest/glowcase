package dev.hephaestus.glowcase.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import dev.hephaestus.glowcase.Glowcase;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Consumer;

public final class GlowcaseRenderTypes {
	private static final DepthStencilState DEPTH_BIAS = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F);

	public static RenderPipeline screen(final ScreenParameters params) {
		return RenderPipelines.dynamicPipeline(
			params,
			"glowcase_screen",
			c -> {
				//noinspection DataFlowIssue
				var builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
					.withBindGroupLayout(BindGroupLayouts.PROJECTION)
					.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
					.withBindGroupLayout(BindGroupLayouts.FOG)
					.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
					.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
					.withVertexShader("core/text")
					.withFragmentShader("core/text")
					.withPrimitiveTopology(PrimitiveTopology.QUADS)
					.withCull(c.culling)
					.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
					.withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT");

				return finishDynamicPipeline(builder, Glowcase.id("screen" + (c.culling ? "" : "_no_cull")), true, c.oitStage, nonOitBuilder -> {
					nonOitBuilder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
					nonOitBuilder.withDepthStencilState(DEPTH_BIAS);
				});
			}
		);
	}

	private static final BiFunction<Identifier, Boolean, RenderType> SCREEN = Util.memoize((texture, culling) -> {
		RenderSetup state = RenderSetup.builder(stage -> screen(new ScreenParameters(culling, stage)))
			.withTexture("Sampler0", texture)
			.useLightmap()
			.sortOnUpload()
			.createRenderSetup();
		return RenderType.create("glowcase_screen", state);
	});

	public static RenderType getScreen(Identifier texture, boolean culling) {
		return SCREEN.apply(texture, culling);
	}

	public static RenderPipeline finishDynamicPipeline(
		final RenderPipeline.Builder builder,
		final Identifier location,
		final boolean supportsOit,
		final @Nullable OitStage oitStage,
		final @Nullable Consumer<RenderPipeline.Builder> nonOitSetup
	) {
		return finishDynamicPipeline(builder, location, supportsOit, oitStage, nonOitSetup, null, null, null, null);
	}

	public static RenderPipeline finishDynamicPipeline(
		final RenderPipeline.Builder builder,
		final Identifier location,
		final boolean supportsOit,
		final @Nullable OitStage oitStage,
		final @Nullable Consumer<RenderPipeline.Builder> nonOitSetup,
		final @Nullable Consumer<RenderPipeline.Builder> oitSetup,
		final @Nullable Consumer<RenderPipeline.Builder> oitAccumulateSetup,
		final @Nullable Consumer<RenderPipeline.Builder> colorOutputSetup,
		final @Nullable String locationPostfix
	) {
		if (oitStage != null) {
			if (!supportsOit) {
				throw new IllegalArgumentException("OIT stage must be null for pipeline permutation of \"" + location + "\" which doesn't support OIT.");
			}

			if (oitSetup != null) {
				oitSetup.accept(builder);
			}

			switch (oitStage) {
				case DEPTH_BOUNDS:
					builder.withSnippet(RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET);
					break;
				case TRANSMITTANCE:
					builder.withSnippet(RenderPipelines.OIT_TRANSMITTANCE_SNIPPET);
					break;
				case ACCUMULATE:
					builder.withSnippet(RenderPipelines.OIT_ACCUMULATE_SNIPPET);
					if (oitAccumulateSetup != null) {
						oitAccumulateSetup.accept(builder);
					}

					if (colorOutputSetup != null) {
						colorOutputSetup.accept(builder);
					}
			}
		} else {
			if (nonOitSetup != null) {
				nonOitSetup.accept(builder);
			}

			if (colorOutputSetup != null) {
				colorOutputSetup.accept(builder);
			}
		}

		builder.withLocation(
			Identifier.fromNamespaceAndPath(
				location.getNamespace(),
				"pipeline/"
				+ (oitStage != null ? "oit_" + oitStage.name().toLowerCase(Locale.ROOT) + "_" : "")
				+ location.getPath()
				+ (locationPostfix != null ? "_" + locationPostfix : "")
			)
		);
		return builder.build();
	}

	public record ScreenParameters(boolean culling, @Nullable OitStage oitStage) {}
}
