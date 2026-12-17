package dev.hephaestus.glowcase.mixin.client.bakedbe;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.PipelineCache;
import dev.hephaestus.glowcase.client.GlowcaseRenderTypes;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.stream.Stream;

@Mixin(RenderPipelines.class)
public class RenderPipelinesMixin {
	@Inject(at = @At("RETURN"), method = "dynamicPipelinesToPrecompile")
	private static void glowcasePipelines(
		ShaderManager.PipelineCompilationContext context,
		CallbackInfoReturnable<Stream<PipelineCache.Key>> cir,
		@Local(name = "dynamicPipelines") List<PipelineCache.Key> dynamicPipelines,
		@Local(name = "improvedTransparency") boolean improvedTransparency
	) {
		RenderPipelines.precompiledOitPipelines(
			dynamicPipelines,
			stage -> GlowcaseRenderTypes.screen(new GlowcaseRenderTypes.ScreenParameters(true, stage)),
			improvedTransparency
		);
		RenderPipelines.precompiledOitPipelines(
			dynamicPipelines,
			stage -> GlowcaseRenderTypes.screen(new GlowcaseRenderTypes.ScreenParameters(false, stage)),
			improvedTransparency
		);
	}
}
