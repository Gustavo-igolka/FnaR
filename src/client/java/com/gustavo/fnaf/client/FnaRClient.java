package com.gustavo.fnaf.client;

import com.gustavo.fnaf.ModRegistry;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class FnaRClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModRegistry.ENTITIES.values().forEach(type -> EntityRendererRegistry.register(type, AnimatronicRenderer::new));
	}
}
