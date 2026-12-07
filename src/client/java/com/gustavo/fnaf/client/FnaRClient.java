package com.gustavo.fnaf.client;

import org.lwjgl.glfw.GLFW;

import com.gustavo.fnaf.ModRegistry;
import com.gustavo.fnaf.net.ActionPayload;
import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;
import com.gustavo.fnaf.net.CameraViewPayload;
import com.gustavo.fnaf.net.VentMapPayload;
import com.gustavo.fnaf.net.VentLurePlacePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;

public class FnaRClient implements ClientModInitializer {
	/** Основные действия: A/D двери, W маска, Z фонарик. Планшет: S открыть, Q вентиляция, E камеры. */
	private static final int[] KEYS = {
			GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_Z
	};
	private static final int[] KEY_ACTIONS = { 0, 1, 2, 4 };

	private static boolean guard = false;
	private static boolean mask = false;
	private static boolean cameraView = false;
	private static int cameraEntityId = -1;
	private static final int[] CAMERA_KEYS = { GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT };
	private static final boolean[] wasCameraKeyDown = new boolean[CAMERA_KEYS.length];
	private static final boolean[] wasDown = new boolean[KEYS.length];
	private static final int[] TABLET_KEYS = { GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_E };
	private static final int[] TABLET_ACTIONS = { 7, 8, 9 };
	private static final boolean[] wasTabletKeyDown = new boolean[TABLET_KEYS.length];
	private static boolean tabletOpen = false;
	private static int tabletPage = 0;
	private static int ventConfiguredMask = 0;
	private static int ventOccupiedMask = 0;
	private static String ventOccupantIcons = "---------------";
	private static int ventLureCell = -1;
	private static boolean wasMouseDown = false;
	private static InputConstants.Key originalInventoryKey;
	private static InputConstants.Key originalDropKey;

	@Override
	public void onInitializeClient() {
		ModRegistry.ENTITIES.values().forEach(type -> EntityRendererRegistry.register(type, AnimatronicRenderer::new));

		ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE, (payload, ctx) -> {
			guard = payload.on();
			ctx.client().execute(() -> {
				if (guard) reserveTabletKeys();
				else {
					setTabletOpen(false);
					tabletPage = 0;
					restoreTabletKeys();
					restorePlayerCamera();
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(MaskStatePayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			mask = payload.on();
			if (mask && tabletOpen) setTabletOpen(false);
		}));

		ClientPlayNetworking.registerGlobalReceiver(VentMapPayload.TYPE, (payload, ctx) -> {
			ventConfiguredMask = payload.configuredMask();
			ventOccupiedMask = payload.occupiedMask();
			ventOccupantIcons = payload.occupantIcons();
			ventLureCell = payload.lureCell();
		});

		ClientPlayNetworking.registerGlobalReceiver(CameraViewPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			cameraView = payload.active();
			cameraEntityId = payload.entityId();
			if (!cameraView) restorePlayerCamera();
		}));

		HudRenderCallback.EVENT.register((gui, tickCounter) -> { renderMask(gui); renderTablet(gui); });
		ClientTickEvents.END_CLIENT_TICK.register(FnaRClient::tick);
	}

	/** Q и E используются планшетом во время ночи, поэтому временно отключаем их vanilla-действия. */
	private static void reserveTabletKeys() {
		Minecraft mc = Minecraft.getInstance();
		if (originalInventoryKey == null) originalInventoryKey = InputConstants.getKey(mc.options.keyInventory.saveString());
		if (originalDropKey == null) originalDropKey = InputConstants.getKey(mc.options.keyDrop.saveString());
		mc.options.keyInventory.setKey(InputConstants.UNKNOWN);
		mc.options.keyDrop.setKey(InputConstants.UNKNOWN);
		KeyMapping.resetMapping();
	}

	private static void setTabletOpen(boolean open) {
		if (tabletOpen == open) return;
		tabletOpen = open;
		Minecraft mc = Minecraft.getInstance();
		if (open) mc.mouseHandler.releaseMouse();
		else if (mc.player != null && mc.screen == null) mc.mouseHandler.grabMouse();
		wasMouseDown = false;
	}

	private static void restoreTabletKeys() {
		Minecraft mc = Minecraft.getInstance();
		if (originalInventoryKey != null) {
			mc.options.keyInventory.setKey(originalInventoryKey);
			originalInventoryKey = null;
		}
		if (originalDropKey != null) {
			mc.options.keyDrop.setKey(originalDropKey);
			originalDropKey = null;
		}
		KeyMapping.resetMapping();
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
			java.util.Arrays.fill(wasCameraKeyDown, false);
			java.util.Arrays.fill(wasTabletKeyDown, false);
			wasMouseDown = false;
			return;
		}
		if (cameraView && mc.level != null && cameraEntityId >= 0) {
			net.minecraft.world.entity.Entity camera = mc.level.getEntity(cameraEntityId);
			if (camera != null && mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
		}
		long window = mc.getWindow().getWindow();
		boolean mouseDown = mc.mouseHandler.isLeftPressed();
		if (tabletOpen && tabletPage == 0 && mouseDown && !wasMouseDown) {
			int selectedCell = getVentCellAtMouse(mc);
			if (selectedCell >= 0) {
				ClientPlayNetworking.send(new VentLurePlacePayload(selectedCell));
				ventLureCell = selectedCell;
			}
		}
		wasMouseDown = mouseDown;
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = InputConstants.isKeyDown(window, KEYS[i]);
			if (down && !wasDown[i]) {
				if (!(i == 2 && tabletOpen)) ClientPlayNetworking.send(new ActionPayload(KEY_ACTIONS[i]));
			}
			wasDown[i] = down;
		}
		for (int i = 0; i < CAMERA_KEYS.length; i++) {
			boolean down = InputConstants.isKeyDown(window, CAMERA_KEYS[i]);
			if (cameraView && down && !wasCameraKeyDown[i]) {
				ClientPlayNetworking.send(new ActionPayload(i == 0 ? 5 : 6));
			}
			wasCameraKeyDown[i] = down;
		}

		for (int i = 0; i < TABLET_KEYS.length; i++) {
			boolean down = InputConstants.isKeyDown(window, TABLET_KEYS[i]);
			if (down && !wasTabletKeyDown[i]) {
				if (i == 0) {
					if (tabletOpen || !mask) {
						setTabletOpen(!tabletOpen);
						if (tabletOpen) tabletPage = 0;
						ClientPlayNetworking.send(new ActionPayload(TABLET_ACTIONS[i]));
					}
				} else if (tabletOpen) {
					tabletPage = i == 1 ? 0 : 1;
					ClientPlayNetworking.send(new ActionPayload(TABLET_ACTIONS[i]));
				}
			}
			wasTabletKeyDown[i] = down;
		}
	}

	/** Возвращает клетку сетки под курсором, если игрок нажал внутри карты вентиляции. */
	private static int getVentCellAtMouse(Minecraft mc) {
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		int panelW = Math.min(260, w - 24);
		int panelH = Math.min(210, h - 24);
		int x = 12;
		int y = (h - panelH) / 2;
		int cell = Math.min(42, (panelW - 28) / 5);
		int gap = 3;
		int total = cell * 5 + gap * 4;
		int sx = x + (panelW - total) / 2;
		int sy = y + 52;
		double mx = mc.mouseHandler.xpos() * w / mc.getWindow().getWidth();
		double my = mc.mouseHandler.ypos() * h / mc.getWindow().getHeight();
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 5; col++) {
				int cx = sx + col * (cell + gap);
				int cy = sy + row * (cell + gap);
				if (mx >= cx && mx < cx + cell && my >= cy && my < cy + cell) return row * 5 + col;
			}
		}
		return -1;
	}

	/** Планшетный интерфейс: переключение между картой вентиляции и камерами. */
	private static void renderTablet(GuiGraphics gui) {
		if (!guard || !tabletOpen) return;
		int w = gui.guiWidth();
		int h = gui.guiHeight();
		int panelW = Math.min(260, w - 24);
		int panelH = Math.min(210, h - 24);
		int x = 12;
		int y = (h - panelH) / 2;
		gui.fill(x, y, x + panelW, y + panelH, 0xE6101820);
		gui.fill(x, y, x + panelW, y + 2, 0xFF55B9D7);
		gui.drawString(Minecraft.getInstance().font, "ПЛАНШЕТ", x + 10, y + 8, 0xFFFFFFFF, false);
		gui.drawString(Minecraft.getInstance().font, "Q — вентиляция", x + 10, y + 23, tabletPage == 0 ? 0xFF55DDAA : 0xFFAAAAAA, false);
		gui.drawString(Minecraft.getInstance().font, "E — камеры", x + 145, y + 23, tabletPage == 1 ? 0xFF55DDAA : 0xFFAAAAAA, false);
		if (tabletPage == 0) {
			int cell = Math.min(42, (panelW - 28) / 5);
			int gap = 3;
			int total = cell * 5 + gap * 4;
			int sx = x + (panelW - total) / 2;
			int sy = y + 52;
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 5; col++) {
					int cx = sx + col * (cell + gap);
					int cy = sy + row * (cell + gap);
					int index = row * 5 + col;
					int dx = Math.abs((ventLureCell % 5) - col);
					int dy = Math.abs((ventLureCell / 5) - row);
					boolean inLureArea = ventLureCell >= 0 && dx <= 1 && dy <= 1;
					int fill = (ventOccupiedMask & (1 << index)) != 0 ? 0xFF81513B
							: index == ventLureCell ? 0xFFB58A32
							: inLureArea ? 0xFF665A35
							: (ventConfiguredMask & (1 << index)) != 0 ? 0xFF285667 : 0xFF263B48;
					gui.fill(cx, cy, cx + cell, cy + cell, fill);
					gui.fill(cx, cy, cx + cell, cy + 1, 0xFF547080);
					char occupantIcon = index < ventOccupantIcons.length() ? ventOccupantIcons.charAt(index) : '-';
					String cellLabel = occupantIcon != '-' ? Character.toString(occupantIcon) : (col + 1) + ":" + (row + 1);
					gui.drawCenteredString(Minecraft.getInstance().font, cellLabel, cx + cell / 2, cy + cell / 2 - 4, 0xFFB8D7E5);
				}
			}
			gui.drawCenteredString(Minecraft.getInstance().font, ventLureCell >= 0 ? "ЛКМ по клетке — перенести аудиоловушку" : "ЛКМ по клетке — установить аудиоловушку", x + panelW / 2, y + panelH - 18, 0xFFB8D7E5);
		} else {
			gui.drawCenteredString(Minecraft.getInstance().font, "РЕЖИМ КАМЕР", x + panelW / 2, y + 95, 0xFF55DDAA);
			gui.drawCenteredString(Minecraft.getInstance().font, "← / → — смена камеры", x + panelW / 2, y + 113, 0xFFFFFFFF);
		}
	}

	private static void restorePlayerCamera() {
		Minecraft mc = Minecraft.getInstance();
		cameraView = false;
		cameraEntityId = -1;
		if (mc.player != null) mc.setCameraEntity(mc.player);
	}
}
