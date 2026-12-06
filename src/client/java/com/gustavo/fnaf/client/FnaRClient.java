package com.gustavo.fnaf.client;

import org.lwjgl.glfw.GLFW;

import com.gustavo.fnaf.ModRegistry;
import com.gustavo.fnaf.net.ActionPayload;
import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class FnaRClient implements ClientModInitializer {
	/** Клавиши охранника: A левая дверь, D правая, W маска, S камеры, Z фонарик (номера = ActionPayload). */
	private static final int[] KEYS = {
			GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_Z
	};

	private static boolean guard = false;
	private static boolean mask = false;
	private static final boolean[] wasDown = new boolean[KEYS.length];

	@Override
	public void onInitializeClient() {
		ModRegistry.ENTITIES.values().forEach(type -> EntityRendererRegistry.register(type, AnimatronicRenderer::new));

		ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE,
				(payload, ctx) -> guard = payload.on());

		ClientPlayNetworking.registerGlobalReceiver(MaskStatePayload.TYPE,
				(payload, ctx) -> mask = payload.on());

		HudRenderCallback.EVENT.register((gui, tickCounter) -> renderMask(gui));
		ClientTickEvents.END_CLIENT_TICK.register(FnaRClient::tick);
	}

	/** Накладка маски: тёмные края и узкая смотровая щель по центру. */
	private static void renderMask(GuiGraphics gui) {
		if (!guard || !mask) return;
		int w = gui.guiWidth();
		int h = gui.guiHeight();
		int shade = 0xD9000000;
		int side = Math.max(12, w / 5);
		int top = h / 4;
		int bottom = h / 4;
		gui.fill(0, 0, w, top, shade);
		gui.fill(0, h - bottom, w, h, shade);
		gui.fill(0, top, side, h - bottom, shade);
		gui.fill(w - side, top, w, h - bottom, shade);
		gui.fill(side, top, w - side, top + 3, 0xFF080808);
		gui.fill(side, h - bottom - 3, w - side, h - bottom, 0xFF080808);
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
