package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Random;
import java.util.UUID;

import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;
import com.gustavo.fnaf.net.CameraViewPayload;
import com.gustavo.fnaf.net.VentMapPayload;
import com.gustavo.fnaf.net.VannyMaskPayload;
import com.gustavo.fnaf.net.MinigameUnlockPayload;
import com.gustavo.fnaf.net.SudokuBoardPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;

/** Управляет ночью: охранник, двери, время, спавн аниматроников и рулетка. */
public final class NightManager {
	public record Selection(Animatronic animatronic, int route) {}

	private static final int DOOR_SCAN_RADIUS = 16;
	private static final ResourceLocation FREEZE_ID = FnaR.id("guard_freeze");

	private static boolean running = false;
	/** Null means free play; otherwise contains the Story Mode run roster. */
	private static java.util.Set<String> storyRoster = null;
	private static boolean debug = false;
	private static ServerLevel level;
	private static final Map<Animatronic, AnimatronicEntity> entities = new EnumMap<>(Animatronic.class);
	private static final Map<Animatronic, Integer> timers = new EnumMap<>(Animatronic.class);
	private static final Map<UUID, Selection> selections = new HashMap<>();

	// охранник и его состояние
	private static ServerPlayer guard;
	private static BlockPos post;
	private static double gx, gy, gz;
	private static boolean leftOpen = true;
	private static boolean rightOpen = true;
	private static boolean mask = false;
	private static boolean cameras = false;
	private static boolean tabletOpen = false;
	/** 0 — вентиляция, 1 — камеры. */
	private static int tabletPage = 0;
	private static boolean flashlight = false;
	private static boolean quarantineLocked = false;
	private static int laserDoorsTicks = 0;
	private static int vannyMaskTicks = 0;
	private static double power = 100.0;
	private static int nightTicks = 0;
	private static int lastFlappyRewardTick = -1000;
	private static int activeMinigame = 0;
	private static int minesweeperStartTick = -1000;
	private static boolean minesweeperRewarded = false;
	private static String sudokuPuzzle = "";
	private static String sudokuSolution = "";
	private static int sudokuStartTick = -1000;
	private static boolean sudokuRewarded = false;
	private static int flappyScore = 0;
	private static boolean toyFreddyStopped = false;
	private static AnimatronicEntity toyFreddyEntity;
	private static int pizzaScore = 0;
	private static int pizzaCoinProgress = 0;
	private static int lastPizzaEventTick = -1000;
	private static int snakeScore = 0;
	private static int lastSnakeEventTick = -1000;
	private static int cupcakeClicks = 0;
	private static int cupcakeActiveTicks = 0;
	private static int cupcakeLastClickTick = -1000;
	private static int cupcakeLastAcceptedClickTick = -1000;
	private static boolean cupcakeDestroyed = false;
	private static ArmorStand cameraAnchor;
	private static int cameraIndex = 0;
	private static final List<BlockPos> flashlightLights = new ArrayList<>();
	private static int hourSeconds = 60;
	private static int routeVisualizationTicks = 0;

	// Encounter-based FNaF 1 characters.
	private static int goldenFreddyTicks = 0;
	private static int endoRollTicks = 0;
	private static int endoEncounterTicks = -1;
	private static boolean endoWaitingForWindow = false;

	private NightManager() {}

	// ---------- доступ к состоянию (для будущих аниматроников) ----------

	public static boolean isRunning() { return running; }
	public static boolean isLeftOpen() { return leftOpen; }
	public static boolean isRightOpen() { return rightOpen; }
	public static boolean isMaskOn() { return mask; }
	public static boolean isCamerasOn() { return cameras; }
	public static boolean isFlashlightOn() { return flashlight; }
	public static double getPower() { return power; }
	public static ServerPlayer getGuard() { return guard; }

	/** Pays one local coin for a Flappy obstacle, with server-side Story Mode and rate checks. */
	public static void rewardFlappyPoint(ServerPlayer player) {
		if (!running || storyRoster == null || guard == null || level == null || !tabletOpen) return;
		if (!guard.getUUID().equals(player.getUUID()) || tabletPage != 2 || activeMinigame != 0 || nightTicks - lastFlappyRewardTick < 60) return;
		StoryModeData story = StoryModeData.get(level.getServer());
		if (!story.isRunActive() || story.getStage() != StoryModeData.Stage.NIGHT) return;
		lastFlappyRewardTick = nightTicks;
		flappyScore++;
		story.addLocalCoins(1);
		if (flappyScore >= 20) completeToyFreddyTask(player);
		player.displayClientMessage(Component.literal("§a+1 ЛМ §7(Прыжки с шариком)"), true);
	}


	/** Generates a randomized, uniquely solvable Sudoku and sends only its clues to the client. */
	private static void generateSudoku(ServerPlayer player) {
		int[] solved = new int[81];
		List<Integer> digits = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9));
		List<Integer> bands = new ArrayList<>(List.of(0, 1, 2));
		List<Integer> stacks = new ArrayList<>(List.of(0, 1, 2));
		Collections.shuffle(digits);
		Collections.shuffle(bands);
		Collections.shuffle(stacks);
		List<Integer> rows = new ArrayList<>(), columns = new ArrayList<>();
		for (int band : bands) {
			List<Integer> within = new ArrayList<>(List.of(0, 1, 2));
			Collections.shuffle(within);
			for (int row : within) rows.add(band * 3 + row);
		}
		for (int stack : stacks) {
			List<Integer> within = new ArrayList<>(List.of(0, 1, 2));
			Collections.shuffle(within);
			for (int col : within) columns.add(stack * 3 + col);
		}
		boolean transpose = new Random().nextBoolean();
		for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) {
			int sourceRow = transpose ? rows.get(c) : rows.get(r);
			int sourceCol = transpose ? columns.get(r) : columns.get(c);
			int value = (sourceRow * 3 + sourceRow / 3 + sourceCol) % 9;
			solved[r * 9 + c] = digits.get(value);
		}
		int[] puzzle = solved.clone();
		List<Integer> cells = new ArrayList<>();
		for (int i = 0; i < 81; i++) cells.add(i);
		Collections.shuffle(cells);
		int removed = 0;
		for (int cell : cells) {
			int previous = puzzle[cell];
			puzzle[cell] = 0;
			if (countSudokuSolutions(puzzle.clone(), 2) == 1) {
				removed++;
				if (removed >= 40) break;
			} else puzzle[cell] = previous;
		}
		StringBuilder puzzleText = new StringBuilder(81);
		StringBuilder solutionText = new StringBuilder(81);
		for (int i = 0; i < 81; i++) {
			puzzleText.append((char)('0' + puzzle[i]));
			solutionText.append((char)('0' + solved[i]));
		}
		sudokuPuzzle = puzzleText.toString();
		sudokuSolution = solutionText.toString();
		sudokuStartTick = nightTicks;
		sudokuRewarded = false;
		ServerPlayNetworking.send(player, new SudokuBoardPayload(sudokuPuzzle));
	}

	private static int countSudokuSolutions(int[] board, int limit) {
		int bestCell = -1;
		int bestCount = 10;
		for (int cell = 0; cell < 81; cell++) {
			if (board[cell] != 0) continue;
			int count = 0;
			for (int value = 1; value <= 9; value++) if (isSudokuValueAllowed(board, cell, value)) count++;
			if (count == 0) return 0;
			if (count < bestCount) { bestCount = count; bestCell = cell; }
			if (bestCount == 1) break;
		}
		if (bestCell < 0) return 1;
		int solutions = 0;
		for (int value = 1; value <= 9; value++) {
			if (!isSudokuValueAllowed(board, bestCell, value)) continue;
			board[bestCell] = value;
			solutions += countSudokuSolutions(board, limit - solutions);
			board[bestCell] = 0;
			if (solutions >= limit) return solutions;
		}
		return solutions;
	}

	private static boolean isSudokuValueAllowed(int[] board, int cell, int value) {
		int row = cell / 9, col = cell % 9;
		for (int i = 0; i < 9; i++) {
			if (board[row * 9 + i] == value || board[i * 9 + col] == value) return false;
		}
		int boxRow = row / 3 * 3, boxCol = col / 3 * 3;
		for (int r = boxRow; r < boxRow + 3; r++) for (int c = boxCol; c < boxCol + 3; c++) {
			if (board[r * 9 + c] == value) return false;
		}
		return true;
	}

	/** Verifies the submitted full grid against the server-generated solution. */
	public static void handleSudokuSubmission(ServerPlayer player, String board) {
		if (!running || storyRoster == null || guard == null || level == null || !tabletOpen || tabletPage != 2
				|| activeMinigame != 5 || !guard.getUUID().equals(player.getUUID())) return;
		StoryModeData story = StoryModeData.get(level.getServer());
		if (!story.isRunActive() || story.getStage() != StoryModeData.Stage.NIGHT
				|| !story.isMinigameUnlocked("sudoku") || sudokuRewarded
				|| nightTicks - sudokuStartTick < 20) return;
		if (board == null || board.length() != 81 || !board.equals(sudokuSolution)) {
			player.displayClientMessage(Component.literal("§cСудоку решено неверно. Проверь заполненные клетки."), true);
			return;
		}
		sudokuRewarded = true;
		completeToyFreddyTask(player);
		story.addLocalCoins(20);
		player.displayClientMessage(Component.literal("§a+20 ЛМ §7(Судоку — правильное решение)"), true);
	}

	/** Handles minigame events on the server; clients report events, never currency amounts. */
	public static void handleMinigameEvent(ServerPlayer player, int game, int event) {
		if (!running || storyRoster == null || guard == null || level == null || !tabletOpen || tabletPage != 2
				|| !guard.getUUID().equals(player.getUUID())) return;
		StoryModeData story = StoryModeData.get(level.getServer());
		if (!story.isRunActive() || story.getStage() != StoryModeData.Stage.NIGHT) return;

		if (event == 3) {
			if (game < 0 || game > 5) return;
			activeMinigame = game;
			pizzaScore = 0; pizzaCoinProgress = 0; snakeScore = 0; flappyScore = 0;
			lastPizzaEventTick = nightTicks; lastSnakeEventTick = nightTicks;
			minesweeperStartTick = nightTicks; minesweeperRewarded = false;
			int unlockedMask = 0;
			String[] minigameIds = {"flappy", "pizza", "snake", "minesweeper", "cupcake"};
			for (int i = 0; i < minigameIds.length; i++) {
				if (story.isMinigameUnlocked(minigameIds[i])) unlockedMask |= 1 << i;
			}
			if (cupcakeDestroyed) unlockedMask |= 1 << 8;
			if (story.isMinigameUnlocked("sudoku")) unlockedMask |= 1 << 5;
			ServerPlayNetworking.send(player, new MinigameUnlockPayload(unlockedMask));
			if (game == 5 && story.isMinigameUnlocked("sudoku")) generateSudoku(player);
			return;
		}
		if (game != activeMinigame) return;
		if (game == 5) {
			if (event == 0 && story.isMinigameUnlocked("sudoku")) generateSudoku(player);
			return;
		}
		if (game == 4) {
			if (event != 1 || !story.isMinigameUnlocked("cupcake") || cupcakeDestroyed) return;
			if (nightTicks - cupcakeLastAcceptedClickTick < 2) return;
			if (cupcakeLastClickTick >= 0) {
				int idleTicks = cupcakeActiveTicks - cupcakeLastClickTick;
				if (idleTicks > 60) cupcakeClicks = Math.max(0, cupcakeClicks - (idleTicks - 60) / 20);
			}
			cupcakeLastClickTick = cupcakeActiveTicks;
			cupcakeLastAcceptedClickTick = nightTicks;
			cupcakeClicks++;
			if (cupcakeClicks % 3 == 0) {
				story.addLocalCoins(1);
				player.displayClientMessage(Component.literal("§a+1 ЛМ §7(Кекс)"), true);
			}
			if (cupcakeClicks >= 27) {
				cupcakeDestroyed = true;
				completeToyFreddyTask(player);
				int unlockedMask = 0;
				String[] minigameIds = {"flappy", "pizza", "snake", "minesweeper", "cupcake"};
				for (int i = 0; i < minigameIds.length; i++) {
					if (story.isMinigameUnlocked(minigameIds[i])) unlockedMask |= 1 << i;
				}
				unlockedMask |= 1 << 8;
				if (story.isMinigameUnlocked("sudoku")) unlockedMask |= 1 << 5;
				ServerPlayNetworking.send(player, new MinigameUnlockPayload(unlockedMask));
				player.displayClientMessage(Component.literal("§cКекс взорвался и уничтожен до конца ночи!"), false);
			}
			return;
		}
		if (game == 3) {
			if (event == 0) {
				minesweeperStartTick = nightTicks;
				minesweeperRewarded = false;
				return;
			}
			if (event != 4 || minesweeperRewarded || !story.isMinigameUnlocked("minesweeper")
					|| nightTicks - minesweeperStartTick < 20) return;
			minesweeperRewarded = true;
			completeToyFreddyTask(player);
			story.addLocalCoins(20);
			player.displayClientMessage(Component.literal("§a+20 ЛМ §7(Сапёр — победа)"), true);
			return;
		}
		if (game == 1) {
			if (event == 0) {
				pizzaScore = 0;
				pizzaCoinProgress = 0;
				lastPizzaEventTick = nightTicks;
				return;
			}
			if (event == 2) {
				pizzaScore = 0;
				pizzaCoinProgress = 0;
				lastPizzaEventTick = nightTicks;
				return;
			}
			if (event != 1 || nightTicks - lastPizzaEventTick < 18) return;
			lastPizzaEventTick = nightTicks;
			int points = pizzaScore >= 50 ? 2 : 1;
			pizzaScore += points;
			if (pizzaScore >= 50) completeToyFreddyTask(player);
			pizzaCoinProgress += points;
			int coins = 0;
			while (pizzaCoinProgress >= 5) {
				pizzaCoinProgress -= 5;
				coins++;
			}
			if (coins > 0) {
				story.addLocalCoins(coins);
				player.displayClientMessage(Component.literal("§a+" + coins + " ЛМ §7(Поедание пиццы)"), true);
			}
		} else if (game == 2) {
			if (event == 0) {
				snakeScore = 0;
				lastSnakeEventTick = nightTicks;
				return;
			}
			if (event != 1 || nightTicks - lastSnakeEventTick < 6) return;
			lastSnakeEventTick = nightTicks;
			int points = snakeScore >= 7 ? 2 : 1;
			snakeScore += points;
			if (snakeScore >= 7) completeToyFreddyTask(player);
			story.addLocalCoins(points);
			player.displayClientMessage(Component.literal("§a+" + points + " ЛМ §7(Змейка)"), true);
		}
	}

	/** A qualifying minigame victory/record permanently stops Toy Freddy for this night. */
	private static void completeToyFreddyTask(ServerPlayer player) {
		if (storyRoster == null || toyFreddyStopped) return;
		toyFreddyStopped = true;
		if (toyFreddyEntity != null) {
			toyFreddyEntity.discard();
			toyFreddyEntity = null;
		}
		player.displayClientMessage(Component.literal("§aToy Freddy остановлен!"), true);
	}

	private static void spawnToyFreddy(FnafData data) {
		toyFreddyStopped = false;
		toyFreddyEntity = null;
		if (storyRoster == null || data.toyFreddyAi <= 0 || data.toyFreddyArcade == null) return;
		EntityType<AnimatronicEntity> type = ModRegistry.ENTITIES.get(Animatronic.FREDDY);
		AnimatronicEntity entity = type == null ? null : type.create(level);
		if (entity == null) return;
		BlockPos arcade = data.toyFreddyArcade;
		entity.moveTo(arcade.getX() + 0.5, arcade.getY(), arcade.getZ() + 0.5, 180.0F, 0.0F);
		entity.setNoAi(true);
		entity.setCustomName(Component.literal("Toy Freddy"));
		entity.setCustomNameVisible(true);
		level.addFreshEntity(entity);
		toyFreddyEntity = entity;
	}

	private static void tickToyFreddy(FnafData data) {
		if (storyRoster == null || toyFreddyStopped || data.toyFreddyAi <= 0) return;
		int deadline = 6 * hourSeconds * 20 - data.toyFreddyAi * 20;
		if (nightTicks >= deadline) {
			ServerPlayer player = guard;
			stop();
			if (player != null) {
				player.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.MASTER, 1.0F, 0.6F);
				showTitle(player, "§4§lToy Freddy", "§cТы не успел остановить его до 6 AM");
			}
		}
	}

	public static void setHourSeconds(int s) { hourSeconds = s; }
	public static int getHourSeconds() { return hourSeconds; }
	public static void rewindOneHour() {
		if (running) nightTicks -= hourSeconds * 20;
	}

	public static void skipOneHour() {
		if (!running) return;
		nightTicks += hourSeconds * 20;
		if (nightTicks >= 6 * hourSeconds * 20) win();
	}

	public static void restoreBatteryTenPercent() {
		if (running) power = Math.min(100.0, power + 10.0);
	}

	public static boolean activateVannyMask(ServerPlayer player) {
		if (!running || guard == null || !guard.getUUID().equals(player.getUUID()) || vannyMaskTicks > 0) return false;
		vannyMaskTicks = 15 * 20;
		ServerPlayNetworking.send(player, new VannyMaskPayload(true));
		player.displayClientMessage(Component.literal("§dМаска V.A.N.N.Y активирована на 15 секунд."), true);
		return true;
	}

	public static boolean activateLaserDoors(ServerPlayer player) {
		if (!running || guard == null || !guard.getUUID().equals(player.getUUID()) || laserDoorsTicks > 0) return false;
		laserDoorsTicks = 15 * 20;
		leftOpen = false;
		rightOpen = false;
		setDoors(true, false);
		setDoors(false, false);
		PlayerActionTracker.setDoor(player.getUUID(), true, false);
		PlayerActionTracker.setDoor(player.getUUID(), false, false);
		player.displayClientMessage(Component.literal("§bЛазерные двери заблокированы на 15 секунд."), true);
		return true;
	}

	public static boolean useDeadcoin(ServerPlayer player, String animatronicId) {
		if (!running || guard == null || !guard.getUUID().equals(player.getUUID())) return false;
		Animatronic animatronic = Animatronic.byId(animatronicId);
		if (animatronic == null) return false;
		AnimatronicEntity entity = entities.get(animatronic);
		if (entity == null || !entity.isAlive() || entity.isAtOffice()) return false;
		entities.remove(animatronic);
		timers.remove(animatronic);
		SharedMechanics.releaseAll(entity.getUUID());
		entity.discard();
		player.displayClientMessage(Component.literal("§6Дедкоин уничтожил " + animatronic.title + " до конца этой ночи."), true);
		return true;
	}


	public static boolean toggleDebug() {
		debug = !debug;
		return debug;
	}

	public static void select(UUID player, Selection s) { selections.put(player, s); }
	public static Selection getSelection(UUID player) { return selections.get(player); }

	public static void reset() {
		if (toyFreddyEntity != null) { toyFreddyEntity.discard(); toyFreddyEntity = null; }
		toyFreddyStopped = false;
		clearFlashlightLights();
		if (guard != null) ServerPlayNetworking.send(guard, new VannyMaskPayload(false));
		laserDoorsTicks = 0;
		vannyMaskTicks = 0;
		running = false;
		guard = null;
		entities.clear();
		timers.clear();
		goldenFreddyTicks = 0;
		endoRollTicks = 0;
		endoEncounterTicks = -1;
		endoWaitingForWindow = false;
		level = null;
		PlayerActionTracker.reset();
		SharedMechanics.reset();
	}

	// ---------- старт и стоп ----------

	/**
	 * Запуск ночи. guard может быть null (запуск командой без охранника).
	 * Возвращает аниматроников, которые не появились (нет маршрута).
	 */
	public static List<Animatronic> start(ServerLevel lvl, ServerPlayer g, BlockPos postPos) {
		return start(lvl, g, postPos, null);
	}

	/**
	 * Starts a night with a restricted Story Mode roster.
	 * A null roster preserves the normal free-play behaviour.
	 */
	public static List<Animatronic> start(ServerLevel lvl, ServerPlayer g, BlockPos postPos,
			java.util.Set<String> allowedAnimatronicIds) {
		stop();
		storyRoster = allowedAnimatronicIds == null ? null : java.util.Set.copyOf(allowedAnimatronicIds);
		level = lvl;
		FnafData data = FnafData.get(lvl.getServer());

		List<Entity> old = new ArrayList<>();
		lvl.getAllEntities().forEach(old::add);
		for (Entity e : old) {
			if (e instanceof AnimatronicEntity) e.discard();
		}

		guard = g;
		post = postPos;
		leftOpen = true;
		rightOpen = true;
		mask = false;
		cameras = false;
		tabletOpen = false;
		tabletPage = 0;
		flashlight = false;
		quarantineLocked = false;
		StoryModeData storyUpgrades = allowedAnimatronicIds == null ? null : StoryModeData.get(lvl.getServer());
		power = storyUpgrades != null && storyUpgrades.ownsStoryUpgrade("generator_1") ? 125.0
				: storyUpgrades != null && storyUpgrades.ownsStoryUpgrade("generator") ? 110.0 : 100.0;
		cameraIndex = 0;
		nightTicks = 0;
		lastFlappyRewardTick = -1000;
		activeMinigame = 0;
		cupcakeClicks = 0;
		cupcakeActiveTicks = 0;
		cupcakeLastClickTick = -1000;
		cupcakeLastAcceptedClickTick = -1000;
		cupcakeDestroyed = false;
		sudokuPuzzle = "";
		sudokuSolution = "";
		sudokuStartTick = -1000;
		sudokuRewarded = false;
		flappyScore = 0;
		toyFreddyStopped = false;
		if (toyFreddyEntity != null) { toyFreddyEntity.discard(); toyFreddyEntity = null; }
		pizzaScore = 0;
		pizzaCoinProgress = 0;
		lastPizzaEventTick = -1000;
		snakeScore = 0;
		lastSnakeEventTick = -1000;
		cupcakeClicks = 0;
		cupcakeActiveTicks = 0;
		cupcakeLastClickTick = -1000;
		cupcakeLastAcceptedClickTick = -1000;
		cupcakeDestroyed = false;
		laserDoorsTicks = 0;
		vannyMaskTicks = 0;
		PlayerActionTracker.reset();
		goldenFreddyTicks = 0;
		endoRollTicks = 0;
		endoEncounterTicks = -1;
		endoWaitingForWindow = false;

		if (guard != null && post != null) {
			gx = post.getX() + 0.5;
			gy = post.getY() + 0.15;
			gz = post.getZ() + 0.5;
			setDoors(true, true);
			setDoors(false, true);
			freeze(guard);
			guard.teleportTo(lvl, gx, gy, gz, guard.getYRot(), guard.getXRot());
			ServerPlayNetworking.send(guard, new GuardStatePayload(true));
		} else {
			guard = null;
		}

		List<Animatronic> missing = new ArrayList<>();
		for (Animatronic a : Animatronic.values()) {
			if (a.encounterBased) continue;
			if (allowedAnimatronicIds != null && !allowedAnimatronicIds.contains(a.id)) continue;
			List<net.minecraft.core.BlockPos> route = pickRoute(data, a, lvl);
			if (route == null) {
				missing.add(a);
				continue;
			}
			AnimatronicEntity e = ModRegistry.ENTITIES.get(a).create(lvl);
			if (e == null) continue;
			BlockPos p = route.get(0);
			e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.0F, 0.0F);
			e.setRoute(route);
			if (postPos != null) e.setOfficePoint(postPos);
			lvl.addFreshEntity(e);
			entities.put(a, e);
			timers.put(a, 0);
		}
		spawnToyFreddy(data);
		running = true;
		return missing;
	}

	public static void stop() {
		if (toyFreddyEntity != null) { toyFreddyEntity.discard(); toyFreddyEntity = null; }
		toyFreddyStopped = false;
		for (AnimatronicEntity e : entities.values()) e.discard();
		entities.clear();
		timers.clear();
		goldenFreddyTicks = 0;
		endoRollTicks = 0;
		endoEncounterTicks = -1;
		endoWaitingForWindow = false;
		if (guard != null) {
			unfreeze(guard);
			ServerPlayNetworking.send(guard, new GuardStatePayload(false));
			ServerPlayNetworking.send(guard, new MaskStatePayload(false));
			ServerPlayNetworking.send(guard, new VannyMaskPayload(false));
			ServerPlayNetworking.send(guard, new CameraViewPayload(false, -1));
		}
		clearFlashlightLights();
		if (cameraAnchor != null) { cameraAnchor.discard(); cameraAnchor = null; }
		PlayerActionTracker.setTabletOpen(guard == null ? null : guard.getUUID(), false);
		PlayerActionTracker.setMask(guard == null ? null : guard.getUUID(), false);
		PlayerActionTracker.setFlashlight(guard == null ? null : guard.getUUID(), false);
		PlayerActionTracker.setFlashlightTarget(guard == null ? null : guard.getUUID(), PlayerActionTracker.Target.none());
		mask = false;
		cameras = false;
		tabletOpen = false;
		tabletPage = 0;
		flashlight = false;
		guard = null;
		running = false;
		storyRoster = null;
		quarantineLocked = false;
		laserDoorsTicks = 0;
		vannyMaskTicks = 0;
		sudokuPuzzle = "";
		sudokuSolution = "";
		sudokuStartTick = -1000;
		sudokuRewarded = false;
		PlayerActionTracker.reset();
		SharedMechanics.reset();
	}

	public static void onDisconnect(ServerPlayer p) {
		if (guard != null && guard.getUUID().equals(p.getUUID())) {
			unfreeze(p);
			guard = null;
			stop();
		}
	}

	// ---------- охранник ----------

	private static void freeze(ServerPlayer p) {
		AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (a != null && a.getModifier(FREEZE_ID) == null) {
			a.addTransientModifier(new AttributeModifier(FREEZE_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void unfreeze(ServerPlayer p) {
		AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (a != null) a.removeModifier(FREEZE_ID);
	}

	private static void lockGuard() {
		double dx = guard.getX() - gx;
		double dz = guard.getZ() - gz;
		if (dx * dx + dz * dz > 0.25) {
			guard.connection.teleport(gx, guard.getY(), gz, 0.0F, 0.0F,
					EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
		}
	}

	/** Действие: 0 A-дверь, 1 D-дверь, 2 W-маска, 3 E-камера, 4 Z-фонарик, 7 S-планшет, 8 Q-вентиляция. */
	public static void handleAction(ServerPlayer p, int action) {
		if (!running || guard == null || !guard.getUUID().equals(p.getUUID())) return;
		switch (action) {
			case 0 -> toggleDoor(true);
			case 1 -> toggleDoor(false);
			case 2 -> {
				if (!tabletOpen) {
					mask = !mask;
					if (mask) {
						disableCameras();
						removeGoldenFreddy();
					}
					PlayerActionTracker.setMask(p.getUUID(), mask);
				}
			}
			case 3 -> showCamerasPage();
			case 4 -> {
				if (power > 0.0) {
					flashlight = !flashlight;
					PlayerActionTracker.setFlashlight(p.getUUID(), flashlight);
					if (!flashlight) PlayerActionTracker.setFlashlightTarget(p.getUUID(), PlayerActionTracker.Target.none());
				} else p.displayClientMessage(Component.literal("§cНет энергии для фонарика."), true);
			}
			case 5 -> cycleCamera(-1);
			case 6 -> cycleCamera(1);
			case 7 -> toggleTablet();
			case 8 -> showVentilationPage();
			case 9 -> showCamerasPage();
			case 10 -> showMinigamesPage();
			default -> { }
		}
		ServerPlayNetworking.send(p, new MaskStatePayload(mask));
	}

	private static void toggleDoor(boolean left) {
		if (quarantineLocked || laserDoorsTicks > 0) return;
		// При нулевом заряде двери нельзя закрыть повторно.
		if (power <= 0.0 && (left ? leftOpen : rightOpen)) return;
		boolean open;
		if (left) {
			leftOpen = !leftOpen;
			open = leftOpen;
		} else {
			rightOpen = !rightOpen;
			open = rightOpen;
		}
		setDoors(left, open);
		PlayerActionTracker.setDoor(guard == null ? null : guard.getUUID(), left, open);
		level.playSound(null, post, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
				SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** Открывает или закрывает все двери нужной стороны рядом с постом. */
	private static void setDoors(boolean left, boolean open) {
		int r = DOOR_SCAN_RADIUS;
		for (BlockPos pos : BlockPos.betweenClosed(post.offset(-r, -4, -r), post.offset(r, 8, r))) {
			BlockState st = level.getBlockState(pos);
			if (st.getBlock() instanceof OfficeDoorBlock d && d.isLeft() == left && st.getValue(OfficeDoorBlock.OPEN) != open) {
				level.setBlock(pos, st.setValue(OfficeDoorBlock.OPEN, open), 3);
			}
		}
	}

	private static void toggleTablet() {
		if (!tabletOpen && mask) return;
		if (tabletOpen) {
			tabletOpen = false;
			disableCameras();
			PlayerActionTracker.setTabletOpen(guard.getUUID(), false);
			trySpawnGoldenFreddy();
		} else {
			AnimatronicEntity golden = entities.get(Animatronic.GOLDEN_FREDDY);
			if (golden != null && golden.isAlive()) {
				scare(golden);
				return;
			}
			tabletOpen = true;
			tabletPage = 0;
			PlayerActionTracker.setTabletOpen(guard.getUUID(), true);
			sendVentMap();
		}
	}

	private static void showVentilationPage() {
		if (!tabletOpen) return;
		tabletPage = 0;
		disableCameras();
		sendVentMap();
	}

	private static void showMinigamesPage() {
		if (!tabletOpen) return;
		tabletPage = 2;
		activeMinigame = 0;
		pizzaScore = 0; pizzaCoinProgress = 0; snakeScore = 0;
		disableCameras();
	}

	private static void sendVentMap() {
		if (guard == null || !tabletOpen || level == null) return;
		int configured = VentNetwork.ALL_CELLS_MASK;
		int occupied = 0;
		StringBuilder icons = new StringBuilder("---------------");
		for (int cell = 0; cell < 15; cell++) {
			UUID occupant = SharedMechanics.getVentCellOccupant(cell);
			if (occupant == null) continue;
			occupied |= (1 << cell);
			for (AnimatronicEntity entity : entities.values()) {
				if (!entity.getUUID().equals(occupant)) continue;
				char icon = switch (entity.getKind()) {
					case BONNIE -> 'B';
					case CHICA -> 'C';
					case FREDDY -> 'F';
					case FOXY -> 'X';
					case GOLDEN_FREDDY -> 'G';
					case ENDO_01 -> 'E';
				};
				icons.setCharAt(cell, icon);
				break;
			}
		}
		ServerPlayNetworking.send(guard, new VentMapPayload(configured, occupied, icons.toString(), SharedMechanics.getActiveVentLureCell()));
	}

	/** Устанавливает/перемещает единственную аудиоловушку по команде с планшета. */
	public static void placeVentLure(ServerPlayer player, int cell) {
		if (!running || guard == null || !guard.getUUID().equals(player.getUUID())
				|| !tabletOpen || tabletPage != 0) return;
		if (!SharedMechanics.placeVentLure(cell)) return;
		player.displayClientMessage(Component.literal("§bАудиоловушка установлена: клетка "
				+ VentNetwork.label(cell)
				+ ". Предыдущая ловушка удалена."), true);
		sendVentMap();
	}

	private static void showCamerasPage() {
		if (!tabletOpen) return;
		tabletPage = 1;
		if (cameras) return;
		if (power <= 0.0) {
			if (guard != null) guard.displayClientMessage(Component.literal("§cНет энергии для камер."), true);
			return;
		}
		FnafData data = FnafData.get(level.getServer());
		if (data.cameras.isEmpty()) {
			guard.displayClientMessage(Component.literal("§cКамеры не настроены. Используй /fnaf camera add."), true);
			return;
		}
		mask = false;
		PlayerActionTracker.setMask(guard.getUUID(), false);
		cameras = true;
		cameraIndex = 0;
		PlayerActionTracker.setCameraIndex(guard.getUUID(), cameraIndex);
		showCamera();
	}

	private static void disableCameras() {
		cameras = false;
		if (cameraAnchor != null) {
			cameraAnchor.discard();
			cameraAnchor = null;
		}
		if (guard != null) ServerPlayNetworking.send(guard, new CameraViewPayload(false, -1));
	}

	private static void cycleCamera(int direction) {
		if (!cameras || guard == null) return;
		List<FnafData.CameraPoint> points = FnafData.get(guard.getServer()).cameras;
		if (points.isEmpty()) {
			disableCameras();
			return;
		}
		cameraIndex = Math.floorMod(cameraIndex + direction, points.size());
		PlayerActionTracker.setCameraIndex(guard.getUUID(), cameraIndex);
		showCamera();
	}

	private static void showCamera() {
		if (!cameras || guard == null) return;
		List<FnafData.CameraPoint> points = FnafData.get(guard.getServer()).cameras;
		if (points.isEmpty()) return;
		FnafData.CameraPoint point = points.get(cameraIndex);
		if (cameraAnchor == null || cameraAnchor.isRemoved()) {
			cameraAnchor = new ArmorStand(EntityType.ARMOR_STAND, level);
			cameraAnchor.setInvisible(true);
			cameraAnchor.setNoGravity(true);
			cameraAnchor.setInvulnerable(true);
			cameraAnchor.setSilent(true);
			level.addFreshEntity(cameraAnchor);
		}
		cameraAnchor.setPos(point.x(), point.y(), point.z());
		cameraAnchor.setYRot(point.yaw());
		cameraAnchor.setXRot(point.pitch());
		cameraAnchor.setYHeadRot(point.yaw());
		ServerPlayNetworking.send(guard, new CameraViewPayload(true, cameraAnchor.getId()));
		guard.displayClientMessage(Component.literal("§bКамера " + (cameraIndex + 1) + "/" + points.size()
				+ " §7(← / → — переключение)"), true);
	}

	/** Rockstar Freddy flashlight upgrades scale beam reach and block-light strength. */
	private static double flashlightRange() {
		if (storyRoster == null) return 12.0;
		StoryModeData story = StoryModeData.get(level.getServer());
		if (story.ownsStoryUpgrade("super_flashlight_1")) return 15.0;
		if (story.ownsStoryUpgrade("super_flashlight")) return 13.2;
		return 12.0;
	}

	private static int flashlightLightLevel() {
		if (storyRoster == null) return 12;
		StoryModeData story = StoryModeData.get(level.getServer());
		if (story.ownsStoryUpgrade("super_flashlight_1")) return 15;
		if (story.ownsStoryUpgrade("super_flashlight")) return 13;
		return 12;
	}

	/** Определяет, на какую игровую цель направлен фонарик в текущем виде игрока. */
	private static PlayerActionTracker.Target findFlashlightTarget(Entity view) {
		if (cameras) return PlayerActionTracker.Target.camera(cameraIndex);

		Vec3 origin = view.getEyePosition();
		Vec3 direction = view.getLookAngle().normalize();
		double range = flashlightRange();
		Vec3 end = origin.add(direction.scale(range));
		BlockHitResult hit = level.clip(new ClipContext(origin, end,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, view));
		double obstructionDistance = hit.getType() == HitResult.Type.BLOCK
				? hit.getLocation().distanceTo(origin) : range;

		FnafData data = FnafData.get(level.getServer());
		if (data.windowSpawn != null) {
			Vec3 window = Vec3.atCenterOf(data.windowSpawn);
			double along = window.subtract(origin).dot(direction);
			if (along >= 0.0 && along <= range) {
				Vec3 nearest = origin.add(direction.scale(along));
				double distance = window.distanceTo(nearest);
				if (distance <= 1.25 && along <= obstructionDistance + 0.05) {
					return new PlayerActionTracker.Target(PlayerActionTracker.TargetType.FRONT_WINDOW, -1);
				}
			}
		}

		if (hit.getType() == HitResult.Type.BLOCK) {
			BlockState hitState = level.getBlockState(hit.getBlockPos());
			if (hitState.getBlock() instanceof OfficeDoorBlock door) {
				return new PlayerActionTracker.Target(door.isLeft()
						? PlayerActionTracker.TargetType.LEFT_DOOR
						: PlayerActionTracker.TargetType.RIGHT_DOOR, -1);
			}
		}
		return PlayerActionTracker.Target.none();
	}

	/** Обновляет направленный луч фонарика временными невидимыми источниками света. */
	private static void tickFlashlight() {
		clearFlashlightLights();
		if (!flashlight || guard == null || level == null || power <= 0.0) return;
		Entity view = cameras && cameraAnchor != null ? cameraAnchor : guard;
		PlayerActionTracker.setFlashlightTarget(guard.getUUID(), findFlashlightTarget(view));
		Vec3 origin = view.getEyePosition();
		Vec3 direction = view.getLookAngle().normalize();
		java.util.Set<BlockPos> placed = new java.util.HashSet<>();
		double range = flashlightRange();
		int lightLevel = flashlightLightLevel();
		for (double distance = 0.8; distance <= range; distance += 0.65) {
			Vec3 point = origin.add(direction.scale(distance));
			BlockPos pos = BlockPos.containing(point);
			if (!placed.add(pos)) continue;
			if (!level.hasChunkAt(pos)) break;
			if (!level.isEmptyBlock(pos)) break;
			BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel);
			level.setBlock(pos, light, 3);
			flashlightLights.add(pos.immutable());
			if (distance % 1.3 < 0.4) {
				level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0, 0, 0, 0);
			}
		}
	}

	private static void clearFlashlightLights() {
		if (level != null) {
			for (BlockPos pos : flashlightLights) {
				if (level.getBlockState(pos).is(Blocks.LIGHT)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
				}
			}
		}
		flashlightLights.clear();
	}

	/** Rockstar Freddy: quarantine forces both office doors shut for the final seconds of the night. */
	private static void tickQuarantine() {
		if (storyRoster == null || quarantineLocked) return;
		StoryModeData story = StoryModeData.get(level.getServer());
		int seconds = story.ownsStoryUpgrade("quarantine_2") ? 30
				: story.ownsStoryUpgrade("quarantine_1") ? 15
				: story.ownsStoryUpgrade("quarantine") ? 8 : 0;
		if (seconds == 0) return;
		int nightDuration = 6 * hourSeconds * 20;
		if (nightTicks < nightDuration - seconds * 20) return;

		quarantineLocked = true;
		leftOpen = false;
		rightOpen = false;
		setDoors(true, false);
		setDoors(false, false);
		PlayerActionTracker.setDoor(guard == null ? null : guard.getUUID(), true, false);
		PlayerActionTracker.setDoor(guard == null ? null : guard.getUUID(), false, false);
		if (guard != null) guard.displayClientMessage(
				Component.literal("§cКарантин: двери заблокированы до конца ночи."), true);
	}

	/** Общий заряд: закрытые двери, камеры и фонарик расходуют энергию. */
	private static void tickPower() {
		if (storyRoster != null && nightTicks < hourSeconds * 10) {
			StoryModeData story = StoryModeData.get(level.getServer());
			if (story.ownsStoryUpgrade("half_hour_generator")) return;
		}
		double drainPerSecond = (flashlight ? 0.8 : 0.0)
				+ (cameras ? 0.35 : 0.0)
				+ (!leftOpen ? 0.15 : 0.0)
				+ (!rightOpen ? 0.15 : 0.0);
		if (drainPerSecond <= 0.0 || power <= 0.0) return;
		power = Math.max(0.0, power - drainPerSecond / 20.0);
		if (power <= 0.0) {
			flashlight = false;
			PlayerActionTracker.setFlashlight(guard == null ? null : guard.getUUID(), false);
			PlayerActionTracker.setFlashlightTarget(guard == null ? null : guard.getUUID(), PlayerActionTracker.Target.none());
			disableCameras();
			mask = false;
			PlayerActionTracker.setMask(guard == null ? null : guard.getUUID(), false);
			if (guard != null) ServerPlayNetworking.send(guard, new MaskStatePayload(false));
			leftOpen = true;
			rightOpen = true;
			setDoors(true, true);
			setDoors(false, true);
			PlayerActionTracker.setDoor(guard == null ? null : guard.getUUID(), true, true);
			PlayerActionTracker.setDoor(guard == null ? null : guard.getUUID(), false, true);
			if (guard != null) guard.displayClientMessage(Component.literal("§cЭнергия закончилась! Двери открыты, электричество отключено."), true);
		}
	}

	private static void showStatus() {
		int hour = Math.min(5, nightTicks / (hourSeconds * 20));
		String time = hour == 0 ? "12 AM" : hour + " AM";
		String text = "§f" + time
				+ "  §7[A] Лев: " + (leftOpen ? "§aоткр" : "§cзакр")
				+ "  §7[D] Прав: " + (rightOpen ? "§aоткр" : "§cзакр")
				+ "  §7[W] Маска: " + (mask ? "§aвкл" : "§8выкл")
				+ "  §7[S] Планшет: " + (tabletOpen ? "§aвкл" : "§8выкл")
				+ "  §7[Z] Фонарь: " + (flashlight ? "§aвкл" : "§8выкл")
				+ "  §7Энергия: " + String.format(java.util.Locale.ROOT, "%.1f%%", power);
		guard.displayClientMessage(Component.literal(text), true);
	}

	private static void showTitle(ServerPlayer p, String title, String subtitle) {
		p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 60, 20));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
	}

	private static void win() {
		ServerPlayer g = guard;
		boolean storyNight = storyRoster != null;
		MinecraftServer server = level == null ? null : level.getServer();
		stop();
		if (storyNight && server != null) {
			StoryModeData story = StoryModeData.get(server);
			if (story.isRunActive() && story.getStage() == StoryModeData.Stage.NIGHT) {
				story.markNightComplete();
				if (story.getStage() == StoryModeData.Stage.SHOP && g != null) {
					try {
						StoryShopManager.generateOffers(server);
						StoryShopWorldManager.sendToHub(g);
						g.sendSystemMessage(Component.literal("§eНочь завершена. В хабе тебя ждут три новых магазина."));
					} catch (IllegalStateException ex) {
						g.sendSystemMessage(Component.literal("§cНе удалось открыть хаб магазинов: " + ex.getMessage()));
					}
				}
			}
		}
		if (g != null) showTitle(g, "§a6 AM", "§fТы пережил ночь");
	}

	private static void scare(AnimatronicEntity e) {
		ServerPlayer g = guard;
		String name = e.getKind().title;
		if (storyRoster != null && g != null) {
			StoryModeData story = StoryModeData.get(level.getServer());
			int trapIndex = story.getLocalItemInventory().indexOf("trap");
			if (trapIndex >= 0) {
				story.removeLocalItem(trapIndex);
				entities.remove(e.getKind());
				timers.remove(e.getKind());
				SharedMechanics.releaseAll(e.getUUID());
				e.discard();
				g.displayClientMessage(Component.literal("§aКапкан сработал! " + name + " отступил."), true);
				return;
			}
		}
		stop();
		g.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.MASTER, 1.0F, 0.6F);
		showTitle(g, "§4§l" + name, "§cТы проиграл");
	}

	// ---------- encounter-based аниматроники ----------

	/** Проверка Golden Freddy выполняется при каждом закрытии планшета. */
	private static void trySpawnGoldenFreddy() {
		if (guard == null || post == null || entities.containsKey(Animatronic.GOLDEN_FREDDY)) return;
		FnafData data = FnafData.get(guard.getServer());
		int ai = effectiveAi(Animatronic.GOLDEN_FREDDY, data);
		int roll = level.random.nextInt(Animatronic.GOLDEN_FREDDY.chanceDenominator) + 1;
		boolean hit = ai > 0 && roll <= ai;
		if (debug) {
			guard.displayClientMessage(Component.literal("§7[FNAF] Golden Freddy: выпало " + roll
					+ " (ИИ " + ai + "/40) — " + (hit ? "§aпоявление" : "§cнет появления")), false);
		}
		if (!hit) return;

		AnimatronicEntity entity = ModRegistry.ENTITIES.get(Animatronic.GOLDEN_FREDDY).create(level);
		if (entity == null) return;
		Vec3 look = guard.getLookAngle();
		entity.moveTo(guard.getX() + look.x * 1.35, guard.getY(), guard.getZ() + look.z * 1.35,
				guard.getYRot(), 0.0F);
		level.addFreshEntity(entity);
		entities.put(Animatronic.GOLDEN_FREDDY, entity);
		goldenFreddyTicks = 3 * 20;
	}

	private static void removeGoldenFreddy() {
		AnimatronicEntity entity = entities.remove(Animatronic.GOLDEN_FREDDY);
		goldenFreddyTicks = 0;
		if (entity != null) entity.discard();
	}

	/** Endo-01 делает попытку появления каждые 10 секунд и сохраняет место в очереди окна. */
	private static void trySpawnEndo(FnafData data) {
		if (guard == null) return;
		int ai = effectiveAi(Animatronic.ENDO_01, data);
		int roll = level.random.nextInt(Animatronic.ENDO_01.chanceDenominator) + 1;
		boolean hit = ai > 0 && roll <= ai;
		if (debug) {
			guard.displayClientMessage(Component.literal("§7[FNAF] Endo-01: выпало " + roll
					+ " (ИИ " + ai + "/30) — " + (hit ? "§aпоявление" : "§cнет появления")), false);
		}
		if (!hit || entities.containsKey(Animatronic.ENDO_01) || data.windowSpawn == null) return;

		AnimatronicEntity entity = ModRegistry.ENTITIES.get(Animatronic.ENDO_01).create(level);
		if (entity == null) return;
		entity.moveTo(data.windowSpawn.getX() + 0.5, data.windowSpawn.getY(),
				data.windowSpawn.getZ() + 0.5, 0.0F, 0.0F);
		entity.setPose(Pose.CROUCHING);
		level.addFreshEntity(entity);
		entities.put(Animatronic.ENDO_01, entity);
		endoEncounterTicks = -1;
		endoWaitingForWindow = !entity.requestFrontWindow();
		if (endoWaitingForWindow) {
			entity.setInvisible(true);
		} else {
			entity.setInvisible(false);
			endoEncounterTicks = 0;
		}
	}

	/** Ожидание окна не расходует время встречи: 2 секунды опущенной головы + 5 секунд угрозы. */
	private static boolean tickEndo() {
		AnimatronicEntity entity = entities.get(Animatronic.ENDO_01);
		if (entity == null || !entity.isAlive()) return false;
		if (endoWaitingForWindow) {
			if (!entity.isFrontWindowOccupant()) return false;
			endoWaitingForWindow = false;
			endoEncounterTicks = 0;
			entity.setInvisible(false);
			entity.setPose(Pose.CROUCHING);
		}
		if (endoEncounterTicks < 0) return false;
		endoEncounterTicks++;
		if (endoEncounterTicks >= 2 * 20) {
			entity.setPose(Pose.STANDING);
			PlayerActionTracker.Snapshot state = PlayerActionTracker.getState();
			if (state.flashlightOn()
					&& state.flashlightTarget().type() == PlayerActionTracker.TargetType.FRONT_WINDOW) {
				scare(entity);
				return true;
			}
		}
		if (endoEncounterTicks >= 7 * 20) {
			entities.remove(Animatronic.ENDO_01);
			entity.discard();
			endoEncounterTicks = -1;
			endoWaitingForWindow = false;
		}
		return false;
	}

	private static int effectiveAi(Animatronic animatronic, FnafData data) {
		if (storyRoster == null) return data.getAi(animatronic);
		StoryModeData story = StoryModeData.get(level.getServer());
		if (story.ownsStoryUpgrade("delayed_start_1") && nightTicks < 15 * 20) return 0;
		if (story.ownsStoryUpgrade("delayed_start") && nightTicks < 8 * 20) return 0;
		return storyRoster.contains(animatronic.id) ? 7 : 0;
	}

	private static boolean tickEncounters(FnafData data) {
		if (storyRoster != null) {
			if (!storyRoster.contains(Animatronic.GOLDEN_FREDDY.id)
					&& !storyRoster.contains(Animatronic.ENDO_01.id)) return false;
		}
		AnimatronicEntity golden = entities.get(Animatronic.GOLDEN_FREDDY);
		if (golden != null && golden.isAlive()) {
			if (mask) {
				removeGoldenFreddy();
			} else if (--goldenFreddyTicks <= 0) {
				scare(golden);
				return true;
			}
		}

		endoRollTicks++;
		if (endoRollTicks >= 10 * 20) {
			endoRollTicks = 0;
			trySpawnEndo(data);
		}
		return tickEndo();
	}

	// ---------- аниматроники ----------

	/** Для Фредди выбирается случайный из заданных маршрутов. */
	private static List<BlockPos> pickRoute(FnafData data, Animatronic a, ServerLevel lvl) {
		List<List<BlockPos>> options = new ArrayList<>();
		int max = a == Animatronic.FREDDY ? 9 : 1;
		for (int n = 1; n <= max; n++) {
			List<BlockPos> r = data.route(a.routeKey(n));
			if (r.size() >= 2) options.add(r);
		}
		if (options.isEmpty()) return null;
		return options.get(lvl.random.nextInt(options.size()));
	}

	/** Показывает отладочный маршрут только игроку, который держит жезл маршрутов. */
	private static void tickRouteVisualization(MinecraftServer server) {
		if (++routeVisualizationTicks % 5 != 0) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.getMainHandItem().is(ModRegistry.ROUTE_WAND)
					&& !player.getOffhandItem().is(ModRegistry.ROUTE_WAND)) continue;

			Selection selection = getSelection(player.getUUID());
			if (selection == null || !(player.level() instanceof ServerLevel playerLevel)) continue;

			FnafData data = FnafData.get(server);
			List<BlockPos> route = data.route(selection.animatronic().routeKey(selection.route()));
			if (route.isEmpty()) continue;

			// Маркеры точек и короткие частицы между ними формируют видимую линию маршрута.
			for (int i = 0; i < route.size(); i++) {
				BlockPos point = route.get(i);
				playerLevel.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true,
						point.getX() + 0.5, point.getY() + 0.15, point.getZ() + 0.5,
						2, 0.12, 0.08, 0.12, 0.0);

				if (i == 0) continue;
				BlockPos previous = route.get(i - 1);
				double x1 = previous.getX() + 0.5;
				double y1 = previous.getY() + 0.15;
				double z1 = previous.getZ() + 0.5;
				double dx = point.getX() - previous.getX();
				double dy = point.getY() - previous.getY();
				double dz = point.getZ() - previous.getZ();
				double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
				int steps = Math.max(1, (int) Math.ceil(distance * 2.0));
				for (int step = 1; step < steps; step++) {
					double t = step / (double) steps;
					playerLevel.sendParticles(player, ParticleTypes.END_ROD, true,
							x1 + dx * t, y1 + dy * t, z1 + dz * t,
							1, 0.0, 0.0, 0.0, 0.0);
				}
			}
		}
	}

	public static void tick(MinecraftServer server) {
		tickRouteVisualization(server);
		if (!running || level == null) return;
		SharedMechanics.tick();
		FnafData data = FnafData.get(server);

		if (guard != null) {
			if (guard.isRemoved() || !guard.isAlive() || guard.level() != level) {
				stop();
				return;
			}
			nightTicks++;
			tickToyFreddy(data);
			if (!running) return;

			if (tabletOpen && tabletPage == 2) cupcakeActiveTicks++;
			if (storyRoster != null) StoryModeData.get(server).tickLocalItems();
			if (vannyMaskTicks > 0 && --vannyMaskTicks == 0) {
				ServerPlayNetworking.send(guard, new VannyMaskPayload(false));
				guard.displayClientMessage(Component.literal("§7Маска V.A.N.N.Y закончила действие."), true);
			}
			if (laserDoorsTicks > 0 && --laserDoorsTicks == 0) {
				guard.displayClientMessage(Component.literal("§7Блокировка лазерных дверей снята."), true);
			}
			lockGuard();
			tickPower();
			if (nightTicks % 5 == 0) {
				showStatus();
				if (tabletOpen && tabletPage == 0) sendVentMap();
			}
			if (nightTicks % 4 == 0) tickFlashlight();
			tickQuarantine();
			if (nightTicks >= 6 * hourSeconds * 20) {
				win();
				return;
			}
		}

		if (guard != null && tickEncounters(data)) return;

		for (Animatronic a : Animatronic.values()) {
			if (a.encounterBased) continue;
			AnimatronicEntity e = entities.get(a);
			if (e == null || !e.isAlive()) continue;

			// Виртуальная вентиляция заканчивается физическим появлением в настроенном пустом блоке.
			if (e.hasReachedVentExit()) {
				boolean leftExit = e.isAtLeftVentExit();
				BlockPos spawn = leftExit ? data.leftVentExit : data.rightVentExit;
				if (spawn != null && level.isEmptyBlock(spawn)) {
					e.materializeAtVentExit(spawn, leftExit);
					continue;
				}
			}
			// Пока персонаж находится у вентиляционного выхода, его дальнейшее поведение
			// принадлежит индивидуальной механике этого аниматроника.
			if (e.isAtVentExitWorld()) continue;

			int t = timers.merge(a, 1, Integer::sum);
			if (t < a.intervalTicks) continue;
			timers.put(a, 0);

			int ai = effectiveAi(a, data);
			int roll = level.random.nextInt(20) + 1;
			boolean hit = roll <= ai;
			if (debug) {
				server.getPlayerList().broadcastSystemMessage(Component.literal(
						"§7[FNAF] " + a.title + ": выпало " + roll + " (ИИ " + ai + ") — "
								+ (hit ? "§aшаг" : "§cстоит")), false);
			}
			if (hit) e.onRouletteHit();
		}

		// скример: аниматроник дошёл до офиса, а дверь была открыта
		if (guard != null) {
			for (AnimatronicEntity e : entities.values()) {
				if (e.isAlive() && e.isAtOffice() && e.distanceToSqr(guard) < 36.0
						&& !SharedMechanics.isGuardProtected()) {
					scare(e);
					return;
				}
			}
		}
	}
}
