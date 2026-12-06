package com.gustavo.fnaf.client;

import com.gustavo.fnaf.AnimatronicEntity;
import com.gustavo.fnaf.FnaR;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class AnimatronicRenderer extends HumanoidMobRenderer<AnimatronicEntity, HumanoidModel<AnimatronicEntity>> {
	public AnimatronicRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
	}

	@Override
	public ResourceLocation getTextureLocation(AnimatronicEntity entity) {
		return FnaR.id("textures/entity/" + entity.getKind().id + ".png");
	}
}
