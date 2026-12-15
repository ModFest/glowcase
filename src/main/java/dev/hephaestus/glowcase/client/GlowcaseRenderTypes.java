package dev.hephaestus.glowcase.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import dev.hephaestus.glowcase.Glowcase;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.Optional;
import java.util.function.BiFunction;

public final class GlowcaseRenderTypes {
	private static final DepthStencilState DEPTH_BIAS = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F);

	public static RenderPipeline screen(final boolean culling) {
		return RenderPipelines.dynamicPipeline(
			culling,
			"gui",
			c -> {
				var builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
					.withLocation(Glowcase.id("screen_" + c))
					.withBindGroupLayout(BindGroupLayouts.PROJECTION)
					// TODO For some reason glowcase seems to patch the shader to add some glowcase fog uniform and without next line it crashes idk
					.withBindGroupLayout(BindGroupLayouts.FOG)
					.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
					.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
					.withVertexShader("core/text")
					.withFragmentShader("core/text")
					.withPrimitiveTopology(PrimitiveTopology.QUADS)
					.withCull(Boolean.TRUE.equals(c))
					.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
					.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
					.withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT")
					.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
					.withDepthStencilState(DEPTH_BIAS);

//				colorOutputSetup.accept(builder);

				// we have finishDynamicPipeline at home (otherwise it lands in minecraft namespace)
				builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
				builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F));

				return builder.build();


//				return RenderPipelines.finishDynamicPipeline(builder, "glowcase_screen_" + c, false, null, nonOitBuilder -> {
//					nonOitBuilder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
//					nonOitBuilder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F));
//				});
			}
		);
	}

//	private static final OitPipelineSet SCREEN_OIT = RenderPipelines.register(
//		OitPipelineSet.builder(
//			"glowcase_screen",
//			RenderPipeline.builder(RenderPipelines.WORLD_TEXT_SNIPPET)
//		).build()
//	);

	private static final BiFunction<Identifier, Boolean, RenderType> SCREEN = Util.memoize((texture, culling) -> {
		RenderSetup state = RenderSetup.nonOitBuilder(screen(culling))
			.withTexture("Sampler0", texture)
//			.setOitPipelines(SCREEN_OIT)
			.useLightmap()
			.sortOnUpload()
			.createRenderSetup();
		return RenderType.create("glowcase_screen", state);
	});

	public static RenderType getScreen(Identifier texture, boolean culling) {
		return SCREEN.apply(texture, culling);
	}
}
