package com.gustavo.fnaf.client;

import org.lwjgl.glfw.GLFW;

import com.gustavo.fnaf.ModRegistry;
import com.gustavo.fnaf.net.ActionPayload;
import com.gustavo.fnaf.net.GuardStatePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;

public class FnaRClient implements ClientModInitializer {
	/** Клавиши охранника: A левая дверь, D правая, W маска, S камеры, Z фонарик (номера = ActionPayload). */
	private static final int[] KEYS = {
			GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_Z
	};

	private static boolean guard = false;
	private static final boolean[] wasDown = new boolean[KEYS.length];

	@Override
	public void onInitializeClient() {
		ModRegistry.ENTITIES.values().forEach(type -> EntityRendererRegistry.register(type, AnimatronicRenderer::new));

		ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE,
				(payload, ctx) -> guard = payload.on());

		ClientTickEvents.END_CLIENT_TICK.register(FnaRClient::tick);
	}

	private static void tick(Minecraft mc) {
		if (!guard || mc.player == null || mc.screen != null) {
			java.util.Arrays.fill(wasDown, false);
			return;
		}
		long window = mc.getWindow().getWindow();
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = InputConstants.isKeyDown(window, KEYS[i]);
			if (down && !wasDown[i]) {
				ClientPlayNetworking.send(new ActionPayload(i));
			}
			wasDown[i] = down;
		}
	}
}
