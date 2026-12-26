package com.gustavo.fnaf.client;

import org.lwjgl.glfw.GLFW;

import com.gustavo.fnaf.ModRegistry;
import com.gustavo.fnaf.Animatronic;
import com.gustavo.fnaf.AnimatronicEntity;
import com.gustavo.fnaf.net.ActionPayload;
import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;
import com.gustavo.fnaf.net.CameraViewPayload;
import com.gustavo.fnaf.net.VentMapPayload;
import com.gustavo.fnaf.net.VentLurePlacePayload;
import com.gustavo.fnaf.net.VannyMaskPayload;
import com.gustavo.fnaf.net.FlappyPointPayload;
import com.gustavo.fnaf.net.MinigameEventPayload;
import com.gustavo.fnaf.net.MinigameUnlockPayload;
import com.gustavo.fnaf.net.SudokuBoardPayload;
import com.gustavo.fnaf.net.SudokuSubmitPayload;
import com.gustavo.fnaf.net.StoryShopActionPayload;
import com.gustavo.fnaf.net.StoryShopStatePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public class FnaRClient implements ClientModInitializer {
	/** Основные действия: A/D двери, W маска, Z фонарик. Планшет: S открыть, Q вентиляция, E камеры. */
	private static final int[] KEYS = {
			GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_Z
	};
	private static final int[] KEY_ACTIONS = { 0, 1, 2, 4 };

	private static boolean guard = false;
	private static boolean mask = false;
	private static boolean vannyMask = false;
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
	private static boolean flappyStarted = false;
	private static boolean flappyGameOver = false;
	private static boolean flappyPassedObstacle = false;
	private static float flappyBallY = 0.0F;
	private static float flappyVelocity = 0.0F;
	private static float flappyObstacleX = 0.0F;
	private static float flappyGapCenter = 0.0F;
	private static int flappyScore = 0;
	private static int miniGame = 0;
	private static int unlockedMinigameMask = 7;
	private static boolean minesweeperStarted = false, minesweeperGameOver = false, minesweeperWon = false;
	private static final boolean[] minesweeperMines = new boolean[49];
	private static final boolean[] minesweeperRevealed = new boolean[49];
	private static final boolean[] minesweeperFlags = new boolean[49];
	private static int minesweeperRevealedSafe = 0;
	private static final int[] sudokuCells = new int[81];
	private static final boolean[] sudokuGiven = new boolean[81];
	private static int sudokuSelectedDigit = 1;
	private static boolean sudokuHasPuzzle = false, sudokuSubmitted = false;
	private static boolean cupcakeStarted = false, cupcakeExploded = false;
	private static int cupcakeClicks = 0, cupcakeTicks = 0, cupcakeNextDecayTick = 0, cupcakeLastClientClickTick = -1;
	private static boolean pizzaStarted = false, pizzaGameOver = false, pizzaMouthOpen = false;
	private static int pizzaScore = 0, pizzaSpawnTicks = 0;
	private static final java.util.ArrayList<PizzaItem> pizzaItems = new java.util.ArrayList<>();
	private static double pizzaMouthX = 0.0;
	private static int snakeScore = 0, snakeTicks = 0, snakeDx = 1, snakeDy = 0, snakeApple = 0;
	private static boolean snakeStarted = false, snakeGameOver = false;
	private static int tabletMouseX = 0, tabletMouseY = 0;
	private static final java.util.ArrayList<Integer> snakeBody = new java.util.ArrayList<>();
	private static final class PizzaItem { float x, y; final boolean bomb; PizzaItem(float x, float y, boolean bomb) { this.x = x; this.y = y; this.bomb = bomb; } }
	private static int ventConfiguredMask = 0;
	private static int ventOccupiedMask = 0;
	private static String ventOccupantIcons = "---------------";
	private static int ventLureCell = -1;
	private static InputConstants.Key originalInventoryKey;
	private static InputConstants.Key originalDropKey;
	private static String shopView = "closed", shopVendor = "", shopItems = "", shopDialogue = "", shopMessage = "", shopBalance = "";
	private static String shopPreviewVendor = "";
	private static AnimatronicEntity shopPreviewEntity;
	private static int shopScroll = 0;

	@Override
	public void onInitializeClient() {
		ModRegistry.ENTITIES.values().forEach(type -> EntityRendererRegistry.register(type, AnimatronicRenderer::new));

		ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE, (payload, ctx) -> {
			guard = payload.on();
			ctx.client().execute(() -> {
				if (guard) { reserveTabletKeys(); resetCupcakeClientState(); }
				else {
					resetCupcakeClientState();
					vannyMask = false;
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

		ClientPlayNetworking.registerGlobalReceiver(VannyMaskPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			vannyMask = payload.active();
		}));

		ClientPlayNetworking.registerGlobalReceiver(MinigameUnlockPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			unlockedMinigameMask = payload.unlockedMask();
			cupcakeExploded = (unlockedMinigameMask & (1 << 8)) != 0;
		}));

		ClientPlayNetworking.registerGlobalReceiver(StoryShopStatePayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			shopView = payload.view();
			if (!shopPreviewVendor.equals(payload.vendor())) {
				shopPreviewVendor = payload.vendor();
				shopPreviewEntity = null;
			}
			shopVendor = payload.vendor();
			shopItems = payload.items();
			shopDialogue = payload.dialogue();
			shopMessage = payload.message();
			shopBalance = payload.balance();
			shopScroll = 0;
			if ("closed".equals(shopView)) {
				if (ctx.client().screen instanceof StoryShopScreen) ctx.client().setScreen(null);
			} else if (!(ctx.client().screen instanceof StoryShopScreen)) {
				ctx.client().setScreen(new StoryShopScreen());
			}
		}));

		ClientPlayNetworking.registerGlobalReceiver(SudokuBoardPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
			String puzzle = payload.puzzle();
			if (puzzle == null || puzzle.length() != 81) return;
			for (int i = 0; i < 81; i++) {
				int value = puzzle.charAt(i) - '0';
				sudokuCells[i] = value >= 1 && value <= 9 ? value : 0;
				sudokuGiven[i] = sudokuCells[i] != 0;
			}
			sudokuSelectedDigit = 1;
			sudokuSubmitted = false;
			sudokuHasPuzzle = true;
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

		HudRenderCallback.EVENT.register((gui, tickCounter) -> renderMask(gui));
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
		if (!open) resetCurrentMinigame();
		tabletOpen = open;
		Minecraft mc = Minecraft.getInstance();
		if (open) mc.setScreen(new TabletScreen());
		else if (mc.screen instanceof TabletScreen) mc.setScreen(null);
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
		if (!guard || (!mask && !vannyMask)) return;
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
		// Планшетный Screen должен оставаться активным, но не блокировать игровые клавиши
		// охранника и обновление точки обзора камеры.
		if (!guard || mc.player == null || (mc.screen != null && !(mc.screen instanceof TabletScreen))) {
			java.util.Arrays.fill(wasDown, false);
			java.util.Arrays.fill(wasCameraKeyDown, false);
			java.util.Arrays.fill(wasTabletKeyDown, false);
			return;
		}
		if (cameraView && mc.level != null && cameraEntityId >= 0) {
			net.minecraft.world.entity.Entity camera = mc.level.getEntity(cameraEntityId);
			if (camera != null && mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
		}
		if (tabletOpen && tabletPage == 2) {
			if (cupcakeStarted && !cupcakeExploded) tickCupcake();
			if (miniGame == 0 && flappyStarted && !flappyGameOver) tickFlappy(mc);
			else if (miniGame == 1 && pizzaStarted && !pizzaGameOver) tickPizza();
			else if (miniGame == 2 && snakeStarted && !snakeGameOver) tickSnake();
		}

		long window = mc.getWindow().getWindow();
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = InputConstants.isKeyDown(window, KEYS[i]);
			if (down && !wasDown[i]) {
				if (!(i == 2 && tabletOpen) && !(tabletOpen && tabletPage == 2 && miniGame == 2 && isSnakeHovered() && i < 2)) ClientPlayNetworking.send(new ActionPayload(KEY_ACTIONS[i]));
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
					setTabletPage(i == 1 ? 0 : 1);
				}
			}
			wasTabletKeyDown[i] = down;
		}
	}

	/** Геометрия сетки вентиляции, общая для отрисовки и обработки кликов. */
	private static int getVentCellAtMouse(double mx, double my, int w, int h) {
		int panelW = Math.min(260, w - 24);
		int panelH = Math.min(210, h - 24);
		int x = 12;
		int y = (h - panelH) / 2;
		int cell = Math.min(42, (panelW - 28) / 5);
		int gap = 3;
		int total = cell * 5 + gap * 4;
		int sx = x + (panelW - total) / 2;
		int sy = y + 52;
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 5; col++) {
				int cx = sx + col * (cell + gap);
				int cy = sy + row * (cell + gap);
				if (mx >= cx && mx < cx + cell && my >= cy && my < cy + cell) return row * 5 + col;
			}
		}
		return -1;
	}

	private static void renderTablet(GuiGraphics gui, int mouseX, int mouseY) {
		if (!guard || !tabletOpen) return;
		tabletMouseX = mouseX;
		tabletMouseY = mouseY;
		int w = gui.guiWidth();
		int h = gui.guiHeight();
		int panelW = Math.min(260, w - 24);
		int panelH = Math.min(210, h - 24);
		int x = 12;
		int y = (h - panelH) / 2;
		gui.fill(x, y, x + panelW, y + panelH, 0xE6101820);
		gui.fill(x, y, x + panelW, y + 2, 0xFF55B9D7);
		gui.drawString(Minecraft.getInstance().font, "ПЛАНШЕТ", x + 10, y + 8, 0xFFFFFFFF, false);
		gui.drawString(Minecraft.getInstance().font, "Q ВЕНТ.", x + 10, y + 23, tabletPage == 0 ? 0xFF55DDAA : 0xFFAAAAAA, false);
		gui.drawString(Minecraft.getInstance().font, "E КАМЕРЫ", x + 94, y + 23, tabletPage == 1 ? 0xFF55DDAA : 0xFFAAAAAA, false);
		gui.drawString(Minecraft.getInstance().font, "ИГРЫ", x + 190, y + 23, tabletPage == 2 ? 0xFF55DDAA : 0xFFAAAAAA, false);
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
					int dx = ventLureCell < 0 ? 99 : Math.abs((ventLureCell % 5) - col);
					int dy = ventLureCell < 0 ? 99 : Math.abs((ventLureCell / 5) - row);
					boolean inLureArea = ventLureCell >= 0 && dx <= 1 && dy <= 1;
					boolean hovered = mouseX >= cx && mouseX < cx + cell && mouseY >= cy && mouseY < cy + cell;
					int fill = (ventOccupiedMask & (1 << index)) != 0 ? 0xFF81513B
							: index == ventLureCell ? 0xFFB58A32
							: inLureArea ? 0xFF665A35
							: (ventConfiguredMask & (1 << index)) != 0 ? 0xFF285667 : 0xFF263B48;
					if (hovered) fill = 0xFF397B91;
					gui.fill(cx, cy, cx + cell, cy + cell, fill);
					gui.fill(cx, cy, cx + cell, cy + 1, 0xFF547080);
					char occupantIcon = index < ventOccupantIcons.length() ? ventOccupantIcons.charAt(index) : '-';
					String cellLabel = occupantIcon != '-' ? Character.toString(occupantIcon) : (col + 1) + ":" + (row + 1);
					gui.drawCenteredString(Minecraft.getInstance().font, cellLabel, cx + cell / 2, cy + cell / 2 - 4, 0xFFB8D7E5);
				}
			}
			gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ — поставить / перенести аудиоловушку", x + panelW / 2, y + panelH - 18, 0xFFB8D7E5);
		} else if (tabletPage == 1) {
			gui.drawCenteredString(Minecraft.getInstance().font, "КАМЕРА НАБЛЮДЕНИЯ", x + panelW / 2, y + 72, 0xFF55DDAA);
			int by = y + 104;
			boolean leftHover = mouseX >= x + 18 && mouseX <= x + 112 && mouseY >= by && mouseY <= by + 28;
			boolean rightHover = mouseX >= x + 136 && mouseX <= x + panelW - 18 && mouseY >= by && mouseY <= by + 28;
			gui.fill(x + 18, by, x + 112, by + 28, leftHover ? 0xFF397B91 : 0xFF263B48);
			gui.fill(x + 136, by, x + panelW - 18, by + 28, rightHover ? 0xFF397B91 : 0xFF263B48);
			gui.drawCenteredString(Minecraft.getInstance().font, "← Назад", x + 65, by + 10, 0xFFFFFFFF);
			gui.drawCenteredString(Minecraft.getInstance().font, "Вперёд →", x + panelW - 65, by + 10, 0xFFFFFFFF);
			gui.drawCenteredString(Minecraft.getInstance().font, "Также работают клавиши ← / →", x + panelW / 2, y + 151, 0xFFB8D7E5);
		} else {
			renderMiniGameTabs(gui, x, y, panelW, mouseX, mouseY);
			if (miniGame == 0) renderFlappy(gui, x, y, panelW, panelH);
			else if (miniGame == 1) renderPizza(gui, x, y, panelW, panelH);
			else if (miniGame == 2) renderSnake(gui, x, y, panelW, panelH);
			else if (miniGame == 3) renderMinesweeper(gui, x, y, panelW, panelH, mouseX, mouseY);
			else if (miniGame == 4) renderCupcake(gui, x, y, panelW, panelH);
			else renderSudoku(gui, x, y, panelW, panelH, mouseX, mouseY);
		}
	}


	private static int miniBoardLeft(int x) { return x + 10; }
	private static int miniBoardRight(int x, int w) { return x + w - 10; }
	private static int miniBoardTop(int y) { return y + 68; }
	private static int miniBoardBottom(int y, int h) { return y + h - 28; }

	private static void resetPizzaAttempt() {
		pizzaStarted = false; pizzaGameOver = false; pizzaMouthOpen = false; pizzaItems.clear(); pizzaScore = 0; pizzaSpawnTicks = 0;
	}

	private static void startPizza() {
		resetPizzaAttempt();
		pizzaStarted = true; pizzaSpawnTicks = 18;
		pizzaMouthX = (miniBoardLeft(12) + miniBoardRight(12, Math.min(260, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 24))) / 2.0;
		ClientPlayNetworking.send(new MinigameEventPayload(1, 0));
	}

	private static void tickPizza() {
		Minecraft mc = Minecraft.getInstance();
		int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
		int panelW = Math.min(260, width - 24), panelH = Math.min(210, height - 24);
		int x = 12, y = (height - panelH) / 2;
		int left = miniBoardLeft(x), right = miniBoardRight(x, panelW), bottom = miniBoardBottom(y, panelH);
		if (pizzaSpawnTicks-- <= 0) {
			float itemX = left + 10 + (float)(Math.random() * Math.max(1, right - left - 20));
			pizzaItems.add(new PizzaItem(itemX, miniBoardTop(y) + 4, Math.random() < 0.24));
			pizzaSpawnTicks = 22;
		}
		for (int i = pizzaItems.size() - 1; i >= 0; i--) {
			PizzaItem item = pizzaItems.get(i); item.y += 2.25F;
			if (item.y < bottom - 15) continue;
			if (pizzaMouthOpen && Math.abs(item.x - pizzaMouthX) <= 16) {
				if (item.bomb) { pizzaGameOver = true; pizzaScore = 0; pizzaItems.clear(); ClientPlayNetworking.send(new MinigameEventPayload(1, 2)); return; }
				pizzaScore += pizzaScore >= 50 ? 2 : 1; ClientPlayNetworking.send(new MinigameEventPayload(1, 1));
			}
			pizzaItems.remove(i);
		}
	}

	private static void renderPizza(GuiGraphics gui, int x, int y, int w, int h) {
		int left = miniBoardLeft(x), right = miniBoardRight(x, w), top = miniBoardTop(y), bottom = miniBoardBottom(y, h);
		gui.fill(left, top, right, bottom, 0xFF142B36);
		gui.drawString(Minecraft.getInstance().font, "Очки: " + pizzaScore + " / 50", left + 5, top + 5, 0xFFFFFFFF, false);
		if (!pizzaStarted) {
			gui.drawCenteredString(Minecraft.getInstance().font, "ПОЕДАНИЕ ПИЦЦЫ", x + w / 2, top + 32, 0xFF55DDAA);
			gui.drawCenteredString(Minecraft.getInstance().font, "Зажми ЛКМ, чтобы открыть рот", x + w / 2, top + 52, 0xFFFFFFFF); return;
		}
		for (PizzaItem item : pizzaItems) {
			int ix = (int)item.x, iy = (int)item.y;
			gui.fill(ix - 5, iy - 5, ix + 6, iy + 6, item.bomb ? 0xFFB52D35 : 0xFFFFC84A);
			gui.drawCenteredString(Minecraft.getInstance().font, item.bomb ? "Б" : "П", ix, iy - 4, item.bomb ? 0xFFFFFFFF : 0xFF573515);
		}
		int mouthX = (int)pizzaMouthX;
		gui.fill(mouthX - 16, bottom - 12, mouthX + 16, bottom - 8, pizzaMouthOpen ? 0xFFFF6262 : 0xFFB8D7E5);
		gui.drawCenteredString(Minecraft.getInstance().font, pizzaMouthOpen ? "РОТ ОТКРЫТ" : "РОТ ЗАКРЫТ", x + w / 2, bottom - 25, 0xFFB8D7E5);
		if (pizzaGameOver) {
			gui.fill(left + 15, top + 25, right - 15, bottom - 25, 0xD9000000);
			gui.drawCenteredString(Minecraft.getInstance().font, "БОМБА! ПОПЫТКА ОКОНЧЕНА", x + w / 2, top + 47, 0xFFFF7777);
			gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ — начать заново", x + w / 2, top + 66, 0xFFFFFFFF);
		}
	}

	private static void resetSnakeAttempt() {
		snakeStarted = false; snakeGameOver = false; snakeScore = 0; snakeTicks = 0; snakeBody.clear(); snakeDx = 1; snakeDy = 0;
	}

	private static void startSnake() {
		resetSnakeAttempt(); snakeStarted = true;
		snakeBody.add(4 * 16 + 8); snakeBody.add(4 * 16 + 7); snakeBody.add(4 * 16 + 6);
		spawnSnakeApple(16, 9); ClientPlayNetworking.send(new MinigameEventPayload(2, 0));
	}

	private static void spawnSnakeApple(int cols, int rows) {
		int candidate; do { candidate = (int)(Math.random() * cols * rows); } while (snakeBody.contains(candidate)); snakeApple = candidate;
	}

	private static int snakeBoardX(int x, int w) { return x + (w - 160) / 2; }
	private static int snakeBoardY(int y) { return y + 78; }

	private static boolean isSnakeHovered() {
		Minecraft mc = Minecraft.getInstance(); int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
		int panelW = Math.min(260, width - 24), panelH = Math.min(210, height - 24), x = 12, y = (height - panelH) / 2;
		int bx = snakeBoardX(x, panelW), by = snakeBoardY(y);
		return tabletMouseX >= bx && tabletMouseX < bx + 160 && tabletMouseY >= by && tabletMouseY < by + 90;
	}

	private static void tickSnake() {
		if (++snakeTicks < 7) return; snakeTicks = 0;
		int head = snakeBody.get(0), nx = head % 16 + snakeDx, ny = head / 16 + snakeDy;
		if (nx < 0 || nx >= 16 || ny < 0 || ny >= 9) { snakeGameOver = true; return; }
		int next = ny * 16 + nx; boolean eats = next == snakeApple;
		if (snakeBody.contains(next) && !(next == snakeBody.get(snakeBody.size() - 1) && !eats)) { snakeGameOver = true; return; }
		snakeBody.add(0, next);
		if (eats) { snakeScore += snakeScore >= 7 ? 2 : 1; ClientPlayNetworking.send(new MinigameEventPayload(2, 1)); spawnSnakeApple(16, 9); }
		else snakeBody.remove(snakeBody.size() - 1);
	}

	private static void turnSnake(boolean right) {
		int dx = snakeDx, dy = snakeDy; if (right) { snakeDx = -dy; snakeDy = dx; } else { snakeDx = dy; snakeDy = -dx; }
	}

	private static void renderSnake(GuiGraphics gui, int x, int y, int w, int h) {
		int bx = snakeBoardX(x, w), by = snakeBoardY(y); gui.fill(bx - 2, by - 2, bx + 162, by + 92, 0xFF142B36);
		gui.drawString(Minecraft.getInstance().font, "Очки: " + snakeScore + " / 7", x + 17, y + 69, 0xFFFFFFFF, false);
		if (!snakeStarted) { gui.drawCenteredString(Minecraft.getInstance().font, "ЗМЕЙКА", x + w / 2, by + 30, 0xFF55DDAA); gui.drawCenteredString(Minecraft.getInstance().font, "A / D — поворот", x + w / 2, by + 48, 0xFFFFFFFF); return; }
		gui.fill(bx + (snakeApple % 16) * 10 + 2, by + (snakeApple / 16) * 10 + 2, bx + (snakeApple % 16) * 10 + 8, by + (snakeApple / 16) * 10 + 8, 0xFFFF5B55);
		for (int i = 0; i < snakeBody.size(); i++) { int part = snakeBody.get(i), px = bx + (part % 16) * 10, py = by + (part / 16) * 10; gui.fill(px + 1, py + 1, px + 9, py + 9, i == 0 ? 0xFF9DEB9D : 0xFF4D9A63); }
		if (snakeGameOver) { gui.fill(bx + 12, by + 28, bx + 148, by + 62, 0xD9000000); gui.drawCenteredString(Minecraft.getInstance().font, "ПОПЫТКА ОКОНЧЕНА", x + w / 2, by + 34, 0xFFFF7777); gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ — начать заново", x + w / 2, by + 48, 0xFFFFFFFF); }
	}

	private static final int MINESWEEPER_CELL = 12;
	private static final int MINESWEEPER_GAP = 2;
	private static int minesweeperBoardX(int x, int w) { return x + (w - 96) / 2; }
	private static int minesweeperBoardY(int y) { return y + 80; }

	private static void resetMinesweeperAttempt() {
		minesweeperStarted = false;
		minesweeperGameOver = false;
		minesweeperWon = false;
		minesweeperRevealedSafe = 0;
		java.util.Arrays.fill(minesweeperMines, false);
		java.util.Arrays.fill(minesweeperRevealed, false);
		java.util.Arrays.fill(minesweeperFlags, false);
		ClientPlayNetworking.send(new MinigameEventPayload(3, 0));
	}

	private static void startMinesweeper() {
		resetMinesweeperAttempt();
		minesweeperStarted = true;
		java.util.ArrayList<Integer> positions = new java.util.ArrayList<>();
		for (int i = 0; i < 49; i++) positions.add(i);
		java.util.Collections.shuffle(positions);
		for (int i = 0; i < 9; i++) minesweeperMines[positions.get(i)] = true;
	}

	private static int minesweeperAdjacentMines(int cell) {
		int x = cell % 7, y = cell / 7, count = 0;
		for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
			int nx = x + dx, ny = y + dy;
			if ((dx != 0 || dy != 0) && nx >= 0 && nx < 7 && ny >= 0 && ny < 7 && minesweeperMines[ny * 7 + nx]) count++;
		}
		return count;
	}

	private static void revealMinesweeperCell(int cell) {
		if (minesweeperRevealed[cell] || minesweeperFlags[cell] || minesweeperGameOver) return;
		if (minesweeperMines[cell]) {
			minesweeperGameOver = true;
			for (int i = 0; i < 49; i++) if (minesweeperMines[i]) minesweeperRevealed[i] = true;
			return;
		}
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add(cell);
		while (!queue.isEmpty()) {
			int current = queue.removeFirst();
			if (minesweeperRevealed[current] || minesweeperFlags[current] || minesweeperMines[current]) continue;
			minesweeperRevealed[current] = true;
			minesweeperRevealedSafe++;
			if (minesweeperAdjacentMines(current) != 0) continue;
			int x = current % 7, y = current / 7;
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
				int nx = x + dx, ny = y + dy;
				if (nx >= 0 && nx < 7 && ny >= 0 && ny < 7) {
					int next = ny * 7 + nx;
					if (!minesweeperRevealed[next] && !minesweeperFlags[next] && !minesweeperMines[next]) queue.addLast(next);
				}
			}
		}
		if (minesweeperRevealedSafe >= 40) {
			minesweeperWon = true;
			minesweeperGameOver = true;
			ClientPlayNetworking.send(new MinigameEventPayload(3, 4));
		}
	}

	private static void clickMinesweeper(double mouseX, double mouseY, boolean flag) {
		if ((unlockedMinigameMask & (1 << 3)) == 0) return;
		int bx = minesweeperBoardX(12, Math.min(260, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 24));
		int by = minesweeperBoardY((Minecraft.getInstance().getWindow().getGuiScaledHeight() - Math.min(210, Minecraft.getInstance().getWindow().getGuiScaledHeight() - 24)) / 2);
		int col = (int)(mouseX - bx) / (MINESWEEPER_CELL + MINESWEEPER_GAP);
		int row = (int)(mouseY - by) / (MINESWEEPER_CELL + MINESWEEPER_GAP);
		if (col < 0 || col >= 7 || row < 0 || row >= 7) return;
		int localX = (int)(mouseX - bx) % (MINESWEEPER_CELL + MINESWEEPER_GAP);
		int localY = (int)(mouseY - by) % (MINESWEEPER_CELL + MINESWEEPER_GAP);
		if (localX >= MINESWEEPER_CELL || localY >= MINESWEEPER_CELL) return;
		if (!minesweeperStarted || minesweeperGameOver) startMinesweeper();
		int cell = row * 7 + col;
		if (flag) {
			if (!minesweeperRevealed[cell]) minesweeperFlags[cell] = !minesweeperFlags[cell];
		} else revealMinesweeperCell(cell);
	}

	private static void renderMinesweeper(GuiGraphics gui, int x, int y, int w, int h, int mouseX, int mouseY) {
		if ((unlockedMinigameMask & (1 << 3)) == 0) {
			gui.drawCenteredString(Minecraft.getInstance().font, "САПЁР ЗАКРЫТ", x + w / 2, y + 102, 0xFFFFC45C);
			gui.drawCenteredString(Minecraft.getInstance().font, "Открой игру у Rockstar Bonnie", x + w / 2, y + 120, 0xFFFFFFFF);
			return;
		}
		gui.drawString(Minecraft.getInstance().font, "Поле 7×7 • мин: 9 • ЛКМ открыть / ПКМ флаг", x + 8, y + 67, 0xFFB8D7E5, false);
		int bx = minesweeperBoardX(x, w), by = minesweeperBoardY(y);
		for (int i = 0; i < 49; i++) {
			int col = i % 7, row = i / 7;
			int cx = bx + col * (MINESWEEPER_CELL + MINESWEEPER_GAP);
			int cy = by + row * (MINESWEEPER_CELL + MINESWEEPER_GAP);
			boolean hover = mouseX >= cx && mouseX < cx + MINESWEEPER_CELL && mouseY >= cy && mouseY < cy + MINESWEEPER_CELL;
			int fill = minesweeperRevealed[i] ? 0xFF53636A : minesweeperFlags[i] ? 0xFF8A6532 : hover ? 0xFF397B91 : 0xFF263B48;
			gui.fill(cx, cy, cx + MINESWEEPER_CELL, cy + MINESWEEPER_CELL, fill);
			if (minesweeperRevealed[i] && minesweeperMines[i]) {
				gui.drawCenteredString(Minecraft.getInstance().font, "*", cx + 6, cy + 2, 0xFFFF6262);
			} else if (minesweeperFlags[i] && !minesweeperRevealed[i]) {
				gui.drawCenteredString(Minecraft.getInstance().font, "F", cx + 6, cy + 2, 0xFFFFD45C);
			} else if (minesweeperRevealed[i]) {
				int count = minesweeperAdjacentMines(i);
				if (count > 0) gui.drawCenteredString(Minecraft.getInstance().font, Integer.toString(count), cx + 6, cy + 2, 0xFFFFFFFF);
			}
		}
		if (!minesweeperStarted) gui.drawCenteredString(Minecraft.getInstance().font, "Нажми на клетку, чтобы начать", x + w / 2, y + 190, 0xFFFFFFFF);
		else if (minesweeperWon) gui.drawCenteredString(Minecraft.getInstance().font, "ПОБЕДА! +20 ЛМ", x + w / 2, y + 190, 0xFF55DDAA);
		else if (minesweeperGameOver) gui.drawCenteredString(Minecraft.getInstance().font, "МИНА! Нажми клетку для новой попытки", x + w / 2, y + 190, 0xFFFF7777);
		else gui.drawCenteredString(Minecraft.getInstance().font, "Открыто безопасных клеток: " + minesweeperRevealedSafe + " / 40", x + w / 2, y + 190, 0xFFB8D7E5);
	}

	private static void renderMiniGameTabs(GuiGraphics gui, int x, int y, int w, int mouseX, int mouseY) {
		String[] labels = {"ШАР", "ПИЦ", "ЗМЕЙ", "САП", "КЕКС", "СУД"};
		for (int i = 0; i < 6; i++) {
			int bx = x + 5 + i * 42;
			boolean hover = mouseX >= bx && mouseX < bx + 40 && mouseY >= y + 42 && mouseY < y + 62;
			int color = miniGame == i ? 0xFF397B91 : hover ? 0xFF304B5B : 0xFF263B48;
			gui.fill(bx, y + 42, bx + 40, y + 62, color);
			gui.drawCenteredString(Minecraft.getInstance().font, labels[i], bx + 20, y + 48, 0xFFFFFFFF);
		}
	}


	private static final int SUDOKU_CELL = 12;
	private static int sudokuBoardX(int x, int w) { return x + (w - SUDOKU_CELL * 9) / 2; }
	private static int sudokuBoardY(int y) { return y + 68; }

	private static void renderSudoku(GuiGraphics gui, int x, int y, int w, int h, int mouseX, int mouseY) {
		if ((unlockedMinigameMask & (1 << 5)) == 0) {
			gui.drawCenteredString(Minecraft.getInstance().font, "СУДОКУ ЗАКРЫТО", x + w / 2, y + 105, 0xFFFFC45C);
			gui.drawCenteredString(Minecraft.getInstance().font, "Открой игру у Rockstar Bonnie", x + w / 2, y + 123, 0xFFFFFFFF);
			return;
		}
		if (!sudokuHasPuzzle) {
			gui.drawCenteredString(Minecraft.getInstance().font, "ГЕНЕРАЦИЯ СУДОКУ...", x + w / 2, y + 112, 0xFFB8D7E5);
			return;
		}
		int bx = sudokuBoardX(x, w), by = sudokuBoardY(y);
		for (int i = 0; i < 81; i++) {
			int row = i / 9, col = i % 9;
			int cx = bx + col * SUDOKU_CELL, cy = by + row * SUDOKU_CELL;
			boolean hover = mouseX >= cx && mouseX < cx + SUDOKU_CELL && mouseY >= cy && mouseY < cy + SUDOKU_CELL;
			int fill = sudokuGiven[i] ? 0xFF344B58 : hover ? 0xFF397B91 : 0xFF203743;
			gui.fill(cx, cy, cx + SUDOKU_CELL - 1, cy + SUDOKU_CELL - 1, fill);
			if (sudokuCells[i] != 0) gui.drawCenteredString(Minecraft.getInstance().font, Integer.toString(sudokuCells[i]), cx + SUDOKU_CELL / 2, cy + 2, sudokuGiven[i] ? 0xFFFFFFFF : 0xFF75E2B4);
		}
		for (int i = 0; i <= 9; i++) {
			int xx = bx + i * SUDOKU_CELL;
			int yy = by + i * SUDOKU_CELL;
			int thick = i % 3 == 0 ? 2 : 1;
			gui.fill(xx, by, xx + thick, by + SUDOKU_CELL * 9, 0xFF9BB7C4);
			gui.fill(bx, yy, bx + SUDOKU_CELL * 9, yy + thick, 0xFF9BB7C4);
		}
		int digitWidth = 22, digitGap = 2, digitsX = x + (w - (digitWidth * 9 + digitGap * 8)) / 2;
		int digitsY = by + SUDOKU_CELL * 9 + 2;
		for (int digit = 1; digit <= 9; digit++) {
			int dx = digitsX + (digit - 1) * (digitWidth + digitGap);
			gui.fill(dx, digitsY, dx + digitWidth, digitsY + 16, sudokuSelectedDigit == digit ? 0xFF397B91 : 0xFF263B48);
			gui.drawCenteredString(Minecraft.getInstance().font, Integer.toString(digit), dx + digitWidth / 2, digitsY + 4, 0xFFFFFFFF);
		}
		int newX = x + w / 2 - 48;
		gui.fill(newX, y + 197, newX + 96, y + 209, 0xFF304B5B);
		gui.drawCenteredString(Minecraft.getInstance().font, "НОВАЯ СУДОКУ", x + w / 2, y + 199, 0xFFFFFFFF);
	}

	private static boolean clickSudoku(double mouseX, double mouseY, int x, int y, int w) {
		if ((unlockedMinigameMask & (1 << 5)) == 0 || !sudokuHasPuzzle) return true;
		int bx = sudokuBoardX(x, w), by = sudokuBoardY(y);
		int digitsX = x + (w - (22 * 9 + 2 * 8)) / 2, digitsY = by + SUDOKU_CELL * 9 + 2;
		if (mouseY >= y + 197 && mouseY < y + 209 && mouseX >= x + w / 2 - 48 && mouseX < x + w / 2 + 48) {
			sudokuHasPuzzle = false;
			sudokuSubmitted = false;
			ClientPlayNetworking.send(new MinigameEventPayload(5, 0));
			return true;
		}
		if (mouseY >= digitsY && mouseY < digitsY + 16) {
			int relative = (int)mouseX - digitsX;
			int slot = relative / 24;
			if (relative >= 0 && slot >= 0 && slot < 9 && relative % 24 < 22) {
				sudokuSelectedDigit = slot + 1;
				sudokuSubmitted = false;
			}
			return true;
		}
		if (mouseX < bx || mouseX >= bx + SUDOKU_CELL * 9 || mouseY < by || mouseY >= by + SUDOKU_CELL * 9) return false;
		int col = ((int)mouseX - bx) / SUDOKU_CELL, row = ((int)mouseY - by) / SUDOKU_CELL;
		int cell = row * 9 + col;
		if (!sudokuGiven[cell]) {
			sudokuSubmitted = false;
			sudokuCells[cell] = sudokuSelectedDigit;
			boolean full = true;
			for (int value : sudokuCells) if (value == 0) { full = false; break; }
			if (full) {
				StringBuilder board = new StringBuilder(81);
				for (int value : sudokuCells) board.append((char)('0' + value));
				ClientPlayNetworking.send(new SudokuSubmitPayload(board.toString()));
				sudokuSubmitted = true;
			}
		}
		return true;
	}

	private static void resetCupcakeClientState() {
		cupcakeStarted = false;
		cupcakeExploded = false;
		cupcakeClicks = 0;
		cupcakeTicks = 0;
		cupcakeNextDecayTick = 0;
		cupcakeLastClientClickTick = -1;
	}

	private static void tickCupcake() {
		cupcakeTicks++;
		if (cupcakeClicks > 0 && cupcakeNextDecayTick > 0 && cupcakeTicks >= cupcakeNextDecayTick) {
			cupcakeClicks = Math.max(0, cupcakeClicks - 1);
			cupcakeNextDecayTick += 20;
		}
	}

	private static void clickCupcake() {
		if ((unlockedMinigameMask & (1 << 4)) == 0 || cupcakeExploded) return;
		if (cupcakeStarted && cupcakeTicks - cupcakeLastClientClickTick < 2) return;
		cupcakeStarted = true;
		cupcakeLastClientClickTick = cupcakeTicks;
		cupcakeClicks++;
		cupcakeNextDecayTick = cupcakeTicks + 80;
		ClientPlayNetworking.send(new MinigameEventPayload(4, 1));
		if (cupcakeClicks >= 27) cupcakeExploded = true;
	}

	private static void renderCupcake(GuiGraphics gui, int x, int y, int w, int h) {
		if ((unlockedMinigameMask & (1 << 4)) == 0) {
			gui.drawCenteredString(Minecraft.getInstance().font, "КЕКС ЗАКРЫТ", x + w / 2, y + 105, 0xFFFFC45C);
			gui.drawCenteredString(Minecraft.getInstance().font, "Открой игру у Rockstar Bonnie", x + w / 2, y + 123, 0xFFFFFFFF);
			return;
		}
		int left = miniBoardLeft(x), right = miniBoardRight(x, w), top = miniBoardTop(y), bottom = miniBoardBottom(y, h);
		gui.fill(left, top, right, bottom, 0xFF142B36);
		gui.drawCenteredString(Minecraft.getInstance().font, "КЛИКИ: " + cupcakeClicks + " / 27", x + w / 2, top + 12, 0xFFFFFFFF);
		int cx = x + w / 2, cy = top + 83;
		gui.fill(cx - 29, cy + 14, cx + 29, cy + 38, 0xFFB87942);
		gui.fill(cx - 24, cy + 8, cx + 24, cy + 15, 0xFFFFD5E4);
		gui.fill(cx - 20, cy - 3, cx + 20, cy + 9, 0xFFFFB7D0);
		gui.fill(cx - 8, cy - 10, cx + 8, cy - 2, 0xFFFFE6A6);
		gui.fill(cx - 2, cy - 17, cx + 3, cy - 9, 0xFF55DDAA);
		gui.drawCenteredString(Minecraft.getInstance().font, "До следующей ЛМ: " + (3 - cupcakeClicks % 3) + " клика", x + w / 2, bottom - 25, 0xFF55DDAA);
		if (cupcakeExploded) {
			gui.fill(left + 8, top + 25, right - 8, bottom - 10, 0xD9000000);
			gui.drawCenteredString(Minecraft.getInstance().font, "БУМ! КЕКС УНИЧТОЖЕН", x + w / 2, top + 62, 0xFFFF7777);
			gui.drawCenteredString(Minecraft.getInstance().font, "До конца ночи он недоступен", x + w / 2, top + 82, 0xFFFFFFFF);
		} else {
			gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ или Space — нажать на кекс", x + w / 2, bottom - 10, 0xFFFFFFFF);
			if (cupcakeStarted && cupcakeClicks > 0) gui.drawCenteredString(Minecraft.getInstance().font, "Без кликов 3 сек. — счётчик начнёт падать", x + w / 2, bottom - 39, 0xFFB8D7E5);
		}
	}

	private static int flappyLeft(int x) { return x + 10; }
	private static int flappyRight(int x, int w) { return x + w - 10; }
	private static int flappyTop(int y) { return y + 68; }
	private static int flappyBottom(int y, int h) { return y + h - 28; }

	private static void resetFlappyAttempt() {
		flappyStarted = false;
		flappyGameOver = false;
		flappyPassedObstacle = false;
		flappyScore = 0;
		flappyVelocity = 0.0F;
	}

	private static void resetCurrentMinigame() {
		if (miniGame == 0) resetFlappyAttempt();
		else if (miniGame == 1) { resetPizzaAttempt(); ClientPlayNetworking.send(new MinigameEventPayload(1, 0)); }
		else if (miniGame == 2) { resetSnakeAttempt(); ClientPlayNetworking.send(new MinigameEventPayload(2, 0)); }
		else if (miniGame == 3) resetMinesweeperAttempt();
		else if (miniGame == 5) { sudokuHasPuzzle = false; sudokuSubmitted = false; }
	}

	private static void setMiniGame(int game) {
		if (miniGame == game) return;
		resetCurrentMinigame();
		miniGame = game;
		ClientPlayNetworking.send(new MinigameEventPayload(game, 3));
	}

	private static void setTabletPage(int page) {
		int nextPage = Math.max(0, Math.min(2, page));
		boolean enteringMinigames = tabletPage != 2 && nextPage == 2;
		if (tabletPage == 2 && nextPage != 2) resetCurrentMinigame();
		tabletPage = nextPage;
		if (tabletPage == 1) ClientPlayNetworking.send(new ActionPayload(9));
		else if (tabletPage == 2) {
			ClientPlayNetworking.send(new ActionPayload(10));
			if (enteringMinigames) {
				if (miniGame != 0) { resetPizzaAttempt(); resetSnakeAttempt(); }
				miniGame = 0;
				ClientPlayNetworking.send(new MinigameEventPayload(0, 3));
			}
		} else ClientPlayNetworking.send(new ActionPayload(8));
	}

	private static void startFlappy(int x, int y, int w, int h) {
		int top = flappyTop(y);
		int bottom = flappyBottom(y, h);
		flappyStarted = true;
		flappyGameOver = false;
		flappyPassedObstacle = false;
		flappyBallY = (top + bottom) / 2.0F;
		flappyVelocity = 0.0F;
		flappyObstacleX = flappyRight(x, w) - 18;
		flappyGapCenter = top + 34 + (float)(Math.random() * Math.max(1, bottom - top - 68));
		flappyScore = 0;
	}

	private static void tickFlappy(Minecraft mc) {
		if (!(mc.screen instanceof TabletScreen screen)) return;
		int x = 12;
		int y = (screen.height - Math.min(210, screen.height - 24)) / 2;
		int panelW = Math.min(260, screen.width - 24);
		int panelH = Math.min(210, screen.height - 24);
		int top = flappyTop(y);
		int bottom = flappyBottom(y, panelH);
		int ballX = flappyLeft(x) + 35;

		flappyVelocity = Math.min(4.5F, flappyVelocity + 0.22F);
		flappyBallY += flappyVelocity;
		float previousObstacleX = flappyObstacleX;
		flappyObstacleX -= 2.2F;

		if (flappyBallY < top + 5 || flappyBallY > bottom - 5) {
			flappyGameOver = true;
			return;
		}

		int gapTop = (int)flappyGapCenter - 31;
		int gapBottom = (int)flappyGapCenter + 31;
		if (flappyObstacleX <= ballX + 5 && flappyObstacleX + 18 >= ballX - 5
				&& (flappyBallY - 5 < gapTop || flappyBallY + 5 > gapBottom)) {
			flappyGameOver = true;
			return;
		}

		if (!flappyPassedObstacle && previousObstacleX + 18 >= ballX && flappyObstacleX + 18 < ballX) {
			flappyPassedObstacle = true;
			flappyScore++;
			ClientPlayNetworking.send(new FlappyPointPayload());
		}

		if (flappyObstacleX + 18 < flappyLeft(x)) {
			flappyObstacleX = flappyRight(x, panelW) - 18;
			flappyGapCenter = top + 34 + (float)(Math.random() * Math.max(1, bottom - top - 68));
			flappyPassedObstacle = false;
		}
	}

	private static void renderFlappy(GuiGraphics gui, int x, int y, int w, int h) {
		int left = flappyLeft(x);
		int right = flappyRight(x, w);
		int top = flappyTop(y);
		int bottom = flappyBottom(y, h);
		gui.fill(left, top, right, bottom, 0xFF142B36);

		if (!flappyStarted) {
			gui.drawCenteredString(Minecraft.getInstance().font, "ПРЫЖКИ С ШАРИКОМ", x + w / 2, top + 25, 0xFF55DDAA);
			gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ или Space — начать", x + w / 2, top + 48, 0xFFFFFFFF);
			gui.drawCenteredString(Minecraft.getInstance().font, "Проходи между препятствиями", x + w / 2, top + 64, 0xFFB8D7E5);
			return;
		}

		int ballX = left + 35;
		int ballY = (int)flappyBallY;
		int gapTop = (int)flappyGapCenter - 31;
		int gapBottom = (int)flappyGapCenter + 31;
		int obstacleX = (int)flappyObstacleX;
		gui.fill(obstacleX, top, obstacleX + 18, Math.max(top, gapTop), 0xFF4B9A63);
		gui.fill(obstacleX, Math.min(bottom, gapBottom), obstacleX + 18, bottom, 0xFF4B9A63);
		gui.fill(ballX - 5, ballY - 5, ballX + 6, ballY + 6, 0xFFFFD45C);
		gui.drawString(Minecraft.getInstance().font, "Очки: " + flappyScore + " / 20", left + 5, top + 5, 0xFFFFFFFF, false);

		if (flappyGameOver) {
			gui.fill(left + 18, top + 25, right - 18, bottom - 25, 0xD9000000);
			gui.drawCenteredString(Minecraft.getInstance().font, "ПОПЫТКА ОКОНЧЕНА", x + w / 2, top + 47, 0xFFFF7777);
			gui.drawCenteredString(Minecraft.getInstance().font, "ЛКМ — начать заново", x + w / 2, top + 66, 0xFFFFFFFF);
		} else if (flappyScore >= 20) {
			gui.drawCenteredString(Minecraft.getInstance().font, "ФИКСИРОВАННЫЙ РЕКОРД!", x + w / 2, bottom - 14, 0xFFFFD45C);
		}
	}

	/** Настоящий Screen перехватывает мышь, поэтому Minecraft не захватывает курсор обратно после клика. */
	private static final class TabletScreen extends Screen {
		private TabletScreen() { super(Component.literal("FNaR Tablet")); }

		@Override
		public boolean isPauseScreen() { return false; }

		@Override
		public void render(GuiGraphics gui, int mouseX, int mouseY, float delta) {
			renderTablet(gui, mouseX, mouseY);
		}

		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			if (button != 0 && !(tabletPage == 2 && miniGame == 3 && button == 1)) return super.mouseClicked(mouseX, mouseY, button);
			int panelW = Math.min(260, width - 24);
			int panelH = Math.min(210, height - 24);
			int x = 12;
			int y = (height - panelH) / 2;

			if (mouseY >= y + 19 && mouseY <= y + 38) {
				if (mouseX < x + 88) setTabletPage(0); else if (mouseX < x + 180) setTabletPage(1); else setTabletPage(2);
				return true;
			}
			if (tabletPage == 2) {
				if (mouseY >= y + 42 && mouseY <= y + 62 && mouseX >= x + 5 && mouseX < x + 257) {
					int selected = Math.min(5, (int)(mouseX - (x + 5)) / 42); setMiniGame(selected); return true;
				}
				if (miniGame == 5) {
					if (clickSudoku(mouseX, mouseY, x, y, panelW)) return true;
				}
				if (miniGame == 3 && mouseX >= minesweeperBoardX(x, panelW)
						&& mouseX < minesweeperBoardX(x, panelW) + 96
						&& mouseY >= minesweeperBoardY(y) && mouseY < minesweeperBoardY(y) + 96) {
					clickMinesweeper(mouseX, mouseY, button == 1);
					return true;
				}
				if (mouseX >= miniBoardLeft(x) && mouseX <= miniBoardRight(x, panelW) && mouseY >= miniBoardTop(y) && mouseY <= miniBoardBottom(y, panelH)) {
					if (miniGame == 4) {
						int cupcakeX = x + panelW / 2, cupcakeY = miniBoardTop(y) + 83;
						if (mouseX >= cupcakeX - 32 && mouseX <= cupcakeX + 32 && mouseY >= cupcakeY - 18 && mouseY <= cupcakeY + 40) clickCupcake();
						return true;
					}
					if (miniGame == 0) { if (!flappyStarted || flappyGameOver) startFlappy(x, y, panelW, panelH); else flappyVelocity = -3.8F; }
					else if (miniGame == 1) { if (!pizzaStarted || pizzaGameOver) startPizza(); pizzaMouthOpen = true; pizzaMouthX = mouseX; }
					else if (!snakeStarted || snakeGameOver) startSnake();
				}
				return true;
			}

			if (tabletPage == 0) {
				int cell = getVentCellAtMouse(mouseX, mouseY, width, height);
				if (cell >= 0) {
					ClientPlayNetworking.send(new VentLurePlacePayload(cell));
					ventLureCell = cell;
				}
			} else {
				int by = y + 104;
				if (mouseY >= by && mouseY <= by + 28) {
					if (mouseX >= x + 18 && mouseX <= x + 112) ClientPlayNetworking.send(new ActionPayload(5));
					else if (mouseX >= x + 136 && mouseX <= x + panelW - 18) ClientPlayNetworking.send(new ActionPayload(6));
				}
			}
			return true;
		}

		@Override
		public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
			if (tabletPage == 2 && miniGame == 2 && snakeStarted && !snakeGameOver && isSnakeHovered()) {
				if (keyCode == GLFW.GLFW_KEY_A) { turnSnake(false); return true; }
				if (keyCode == GLFW.GLFW_KEY_D) { turnSnake(true); return true; }
			}
			// Клавиши обрабатываются единым tick-обработчиком, чтобы не отправлять
			// двойные действия и сохранить двери/фонарик при открытом планшете.
			if (tabletPage == 2 && miniGame == 4 && keyCode == GLFW.GLFW_KEY_SPACE) { clickCupcake(); return true; }
			if (tabletPage == 2 && miniGame == 0 && keyCode == GLFW.GLFW_KEY_SPACE) {
				if (!flappyStarted || flappyGameOver) {
					int panelW = Math.min(260, width - 24);
					int panelH = Math.min(210, height - 24);
					startFlappy(12, (height - panelH) / 2, panelW, panelH);
				} else {
					flappyVelocity = -3.8F;
				}
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_S || keyCode == GLFW.GLFW_KEY_ESCAPE
					|| keyCode == GLFW.GLFW_KEY_Q || keyCode == GLFW.GLFW_KEY_E
					|| keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT
					|| keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_D
					|| keyCode == GLFW.GLFW_KEY_Z || keyCode == GLFW.GLFW_KEY_W) {
				return true;
			}
			return super.keyPressed(keyCode, scanCode, modifiers);
		}

		@Override
		public void mouseMoved(double mouseX, double mouseY) {
			tabletMouseX = (int)mouseX; tabletMouseY = (int)mouseY;
			if (tabletPage == 2 && miniGame == 1) pizzaMouthX = mouseX;
		}

		@Override
		public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
			tabletMouseX = (int)mouseX; tabletMouseY = (int)mouseY;
			if (tabletPage == 2 && miniGame == 1) pizzaMouthX = mouseX;
			return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
		}

		@Override
		public boolean mouseReleased(double mouseX, double mouseY, int button) {
			if (button == 0) pizzaMouthOpen = false;
			return super.mouseReleased(mouseX, mouseY, button);
		}

		@Override
		public void onClose() {
			// Закрытие из кода (например, конец ночи) не должно отправлять серверное переключение.
			tabletOpen = false;
		}
	}

	private static final class StoryShopScreen extends Screen {
		private StoryShopScreen() { super(Component.literal("Story Mode Shop")); }
		@Override public boolean isPauseScreen() { return false; }

		@Override
		public void render(GuiGraphics gui, int mouseX, int mouseY, float delta) {
			gui.fill(0, 0, width, height, "guard_select".equals(shopView) ? 0xFF000000 : 0xD9000000);
			int leftX = 18, leftY = height / 2 - 82, leftW = Math.min(190, width / 2 - 24), panelH = 164;
			int rightX = leftX + leftW + 12, rightW = width - rightX - 18;
			gui.fill(leftX, leftY, leftX + leftW, leftY + panelH, 0xEF101A23);
			gui.fill(leftX, leftY, leftX + leftW, leftY + 3, 0xFF55B9D7);
			gui.drawString(font, "guard_select".equals(shopView) ? "ОХРАННИК" : "animatronic_select".equals(shopView) ? "АНИМАТРОНИКИ" : "МАГАЗИН", leftX + 10, leftY + 10, 0xFFFFFFFF, false);
			gui.drawString(font, shopBalance, leftX + 10, leftY + 25, 0xFF80D8A7, false);
			gui.fill(rightX, leftY, rightX + rightW, leftY + panelH, 0xEF17232C);
			gui.fill(rightX, leftY, rightX + rightW, leftY + 3, 0xFFB88B54);
			if ("guard_select".equals(shopView) || "animatronic_select".equals(shopView)) {
				boolean choosingGuards = "guard_select".equals(shopView);
				gui.drawCenteredString(font, choosingGuards ? "ЧЁРНАЯ КОМНАТА" : "ПОДГОТОВКА НОЧИ", rightX + rightW / 2, leftY + 14, 0xFFE0E0E0);
				gui.drawCenteredString(font, choosingGuards ? "ВЫБОР ОХРАННИКА" : "ВЫБОР АНИМАТРОНИКОВ", rightX + rightW / 2, leftY + 38, 0xFF80D8A7);
				String intro = choosingGuards ? "Выбери персонажа для следующей ночи." : shopMessage;
				int textY = leftY + (choosingGuards ? 66 : 65);
				for (var line : font.split(Component.literal(intro), rightW - 18)) {
					gui.drawCenteredString(font, line, rightX + rightW / 2, textY, 0xFFB8D7E5);
					textY += 11;
				}
				String[] rows = shopItems.isEmpty() ? new String[0] : shopItems.split("\\n");
				for (int i = shopScroll; i < Math.min(rows.length, shopScroll + 5); i++) {
					int rowHeight = choosingGuards ? 22 : 18;
					int y = leftY + 42 + (i - shopScroll) * rowHeight;
					boolean hover = mouseX >= leftX + 8 && mouseX <= leftX + leftW - 8 && mouseY >= y && mouseY < y + rowHeight - 2;
					gui.fill(leftX + 8, y, leftX + leftW - 8, y + rowHeight - 2, hover ? 0xFF356477 : 0xFF263B48);
					String[] parts = rows[i].split(" — ", 2);
					String label = parts.length > 1 ? parts[1] : parts[0];
					gui.drawString(font, font.plainSubstrByWidth(label, leftW - 26), leftX + 13, y + (choosingGuards ? 6 : 4), 0xFFFFFFFF, false);
				}
				if (!choosingGuards) {
					gui.fill(leftX + 8, leftY + 138, leftX + leftW - 8, leftY + 161, 0xFF397B91);
					gui.drawCenteredString(font, "ПОДТВЕРДИТЬ СОСТАВ", leftX + leftW / 2, leftY + 145, 0xFFFFFFFF);
				}
				if (rows.length > 5) gui.drawString(font, "Колесо — прокрутка", leftX + 10, leftY + 153, 0xFF9FB5C0);
			} else {
				String vendorName = shopVendor.replace('_', ' ').toUpperCase(java.util.Locale.ROOT);
				gui.drawCenteredString(font, vendorName, rightX + rightW / 2, leftY + 10, 0xFFFFD79A);
				renderVendorPreview(gui, mouseX, mouseY, rightX, rightW, leftY, panelH);
				gui.drawCenteredString(font, "ПРОДАВЕЦ", rightX + rightW / 2, leftY + panelH - 16, 0xFFB8D7E5);
			}
			if ("menu".equals(shopView)) {
				drawShopButton(gui, leftX + 10, leftY + 52, leftW - 20, "МАГАЗИН", mouseX, mouseY);
				drawShopButton(gui, leftX + 10, leftY + 84, leftW - 20, "ПОГОВОРИТЬ", mouseX, mouseY);
				drawShopButton(gui, leftX + 10, leftY + 116, leftW - 20, "УЙТИ", mouseX, mouseY);
				gui.drawCenteredString(font, "Выбери действие", rightX + rightW / 2, leftY + 130, 0xFFB8D7E5);
			} else if ("catalog".equals(shopView)) {
				drawShopButton(gui, leftX + 8, leftY + 40, leftW - 16, "← НАЗАД", mouseX, mouseY);
				String[] rows = shopItems.isEmpty() ? new String[0] : shopItems.split("\\n");
				int rowY = leftY + 62;
				for (int i = shopScroll; i < Math.min(rows.length, shopScroll + 5); i++) {
					int y = rowY + (i - shopScroll) * 18;
					boolean hover = mouseX >= leftX + 8 && mouseX <= leftX + leftW - 8 && mouseY >= y && mouseY < y + 16;
					gui.fill(leftX + 8, y, leftX + leftW - 8, y + 16, hover ? 0xFF356477 : 0xFF263B48);
					String[] parts = rows[i].split(" — ", 2);
					String label = parts[0] + (parts.length > 1 ? "  " + parts[1] : "");
					gui.drawString(font, font.plainSubstrByWidth(label, leftW - 26), leftX + 13, y + 4, 0xFFFFFFFF, false);
				}
				if (rows.length > 5) gui.drawString(font, "Колесо — прокрутка", leftX + 10, leftY + 153, 0xFF9FB5C0, false);
				int hovered = shopHoveredRow(mouseX, mouseY, leftX, leftY, leftW, rows.length);
				if (hovered >= 0) {
					gui.drawCenteredString(font, "ИНФОРМАЦИЯ О ТОВАРЕ", rightX + rightW / 2, leftY + 122, 0xFF80D8A7);
					int ty = leftY + 136;
					for (var line : font.split(Component.literal(rows[hovered]), rightW - 16)) {
						gui.drawString(font, line, rightX + 8, ty, 0xFFE7EEF2, false); ty += 10;
						if (ty > leftY + panelH - 8) break;
					}
				} else gui.drawCenteredString(font, "Наведи на товар, чтобы увидеть свойства", rightX + rightW / 2, leftY + 130, 0xFFB8D7E5);
			} else if ("talk".equals(shopView)) {
				drawShopButton(gui, leftX + 8, leftY + 40, leftW - 16, "← НАЗАД", mouseX, mouseY);
				int ty = leftY + 42;
				for (var line : font.split(Component.literal(shopDialogue), rightW - 18)) {
					gui.drawString(font, line, rightX + 9, ty, 0xFFE7EEF2, false); ty += 11;
				}
			}
			if (!shopMessage.isEmpty()) gui.drawCenteredString(font, font.plainSubstrByWidth(shopMessage, width - 24), width / 2, height - 18, 0xFFFFD18A);
		}

		private void renderVendorPreview(GuiGraphics gui, int mouseX, int mouseY,
				int rightX, int rightW, int topY, int panelH) {
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft.level == null || shopVendor.isEmpty()) return;
			Animatronic kind = switch (shopVendor) {
				case "rockstar_bonnie", "spring_bonnie", "glitchtrap" -> Animatronic.BONNIE;
				case "rockstar_chica", "el_chip" -> Animatronic.CHICA;
				case "rockstar_foxy" -> Animatronic.FOXY;
				case "fazent", "candy_cadet" -> Animatronic.ENDO_01;
				default -> Animatronic.FREDDY;
			};
			if (shopPreviewEntity == null || shopPreviewEntity.level() != minecraft.level) {
				shopPreviewEntity = ModRegistry.ENTITIES.get(kind).create(minecraft.level);
				if (shopPreviewEntity == null) return;
				shopPreviewEntity.setNoAi(true);
				shopPreviewEntity.setInvulnerable(true);
				shopPreviewEntity.setSilent(true);
				shopPreviewEntity.setYRot(180.0F);
				shopPreviewEntity.setYBodyRot(180.0F);
			}
			int centerX = rightX + rightW / 2;
			int top = topY + 25;
			int bottom = topY + panelH - 25;
			InventoryScreen.renderEntityInInventoryFollowsMouse(gui,
					centerX - 42, top, centerX + 42, bottom,
					48, (float) mouseX, (float) mouseY, 0.0F, shopPreviewEntity);
		}

		private int shopHoveredRow(double mx, double my, int x, int y, int w, int count) {
			if (mx < x + 8 || mx > x + w - 8 || my < y + 62 || my >= y + 152) return -1;
			int index = shopScroll + (int)(my - (y + 62)) / 18;
			return index < count && index < shopScroll + 5 ? index : -1;
		}

		private void drawShopButton(GuiGraphics gui, int x, int y, int w, String label, int mx, int my) {
			boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + 26;
			gui.fill(x, y, x + w, y + 26, hover ? 0xFF397B91 : 0xFF263B48);
			gui.drawCenteredString(font, label, x + w / 2, y + 9, 0xFFFFFFFF);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0) return true;
			int leftX = 18, leftY = height / 2 - 82, leftW = Math.min(190, width / 2 - 24);
			if ("guard_select".equals(shopView) || "animatronic_select".equals(shopView)) {
				boolean choosingGuards = "guard_select".equals(shopView);
				String[] rows = shopItems.isEmpty() ? new String[0] : shopItems.split("\\n");
				if (!choosingGuards && mx >= leftX + 8 && mx <= leftX + leftW - 8
						&& my >= leftY + 138 && my <= leftY + 162) {
					ClientPlayNetworking.send(new StoryShopActionPayload("confirm_candidates", ""));
					return true;
				}
				int rowHeight = choosingGuards ? 22 : 18;
				int bottom = choosingGuards ? 152 : 136;
				if (mx >= leftX + 8 && mx <= leftX + leftW - 8 && my >= leftY + 42 && my < leftY + bottom) {
					int index = shopScroll + (int)(my - (leftY + 42)) / rowHeight;
					if (index >= 0 && index < rows.length && index < shopScroll + 5) {
						String id = rows[index].split(" — ", 2)[0].trim();
						ClientPlayNetworking.send(new StoryShopActionPayload(choosingGuards ? "guard" : "candidate", id));
					}
				}
			} else if ("menu".equals(shopView)) {
				if (mx >= leftX + 10 && mx <= leftX + leftW - 10) {
					if (my >= leftY + 52 && my <= leftY + 78) ClientPlayNetworking.send(new StoryShopActionPayload("catalog", ""));
					else if (my >= leftY + 84 && my <= leftY + 110) ClientPlayNetworking.send(new StoryShopActionPayload("talk", ""));
					else if (my >= leftY + 116 && my <= leftY + 142) ClientPlayNetworking.send(new StoryShopActionPayload("leave", ""));
				}
			} else if ("catalog".equals(shopView)) {
				if (my >= leftY + 40 && my <= leftY + 66) { ClientPlayNetworking.send(new StoryShopActionPayload("menu", "")); return true; }
				String[] rows = shopItems.isEmpty() ? new String[0] : shopItems.split("\\n");
				int index = shopHoveredRow(mx, my, leftX, leftY, leftW, rows.length);
				if (index >= 0) {
					String id = rows[index].split(" — ", 2)[0].trim();
					ClientPlayNetworking.send(new StoryShopActionPayload("buy", id));
				}
			} else if ("talk".equals(shopView) && my >= leftY + 40 && my <= leftY + 66) {
				ClientPlayNetworking.send(new StoryShopActionPayload("menu", ""));
			}
			return true;
		}

		@Override
		public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
			if ("catalog".equals(shopView) || "guard_select".equals(shopView) || "animatronic_select".equals(shopView)) {
				int count = shopItems.isEmpty() ? 0 : shopItems.split("\\n").length;
				shopScroll = Math.max(0, Math.min(Math.max(0, count - 5), shopScroll + (vertical < 0 ? 1 : -1)));
			}
			return true;
		}

		@Override
		public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				if ("guard_select".equals(shopView) || "animatronic_select".equals(shopView)) return true;
				if (!"menu".equals(shopView)) ClientPlayNetworking.send(new StoryShopActionPayload("menu", ""));
				return true;
			}
			return super.keyPressed(keyCode, scanCode, modifiers);
		}
	}

	private static void restorePlayerCamera() {
		Minecraft mc = Minecraft.getInstance();
		cameraView = false;
		cameraEntityId = -1;
		if (mc.player != null) mc.setCameraEntity(mc.player);
	}
}
