package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.server.MinecraftServer;

/** Coordinates the server-side Story Mode state machine. */
public final class StoryModeManager {
	private StoryModeManager() {}

	public static StoryModeData data(MinecraftServer server) {
		return StoryModeData.get(server);
	}

	/**
	 * Builds the next offer without repeating animatronics already selected in
	 * this run. Until per-character category modifiers are implemented, every
	 * eligible animatronic has the documented base weight of 1.
	 */
	public static List<Animatronic> generateCandidates(MinecraftServer server) {
		StoryModeData data = data(server);
		if (!data.isRunActive()) throw new IllegalStateException("No active Story Mode run.");
		if (data.getStage() != StoryModeData.Stage.ANIMATRONIC_SELECTION) {
			throw new IllegalStateException("Сначала заверши посещение магазина и выбери охранника.");
		}

		Set<String> alreadySelected = data.getSeenAnimatronics();
		List<Animatronic> pool = new ArrayList<>();
		for (Animatronic animatronic : Animatronic.values()) {
			if (!alreadySelected.contains(animatronic.id)) pool.add(animatronic);
		}

		int requested = data.getRound() == 1 ? 5 : 4;
		if (data.ownsStoryUpgrade("black_market_2")) requested += 3;
		else if (data.ownsStoryUpgrade("black_market_1")) requested += 2;
		else if (data.ownsStoryUpgrade("black_market")) requested += 1;
		int quota = requiredQuota(data);
		if (pool.size() < quota) {
			throw new IllegalStateException("Для квоты " + quota + " не хватает новых реализованных аниматроников: осталось "
					+ pool.size() + ". Нужен полный ростер Story Mode.");
		}

		Collections.shuffle(pool);
		// Пока реализован не весь ростер, предлагаем все оставшиеся варианты,
		// не нарушая правило запрета повторного предложения выбранных персонажей.
		List<Animatronic> candidates = List.copyOf(pool.subList(0, Math.min(requested, pool.size())));
		data.setCandidates(candidates.stream().map(a -> a.id).toList());
		return candidates;
	}

	/**
	 * Launches the configured Story Mode roster using the existing night engine.
	 * The caller supplies the configured guard-post block; the normal route,
	 * camera, vent, door and power setup remains owned by NightManager.
	 */
	public static List<Animatronic> startNight(net.minecraft.server.level.ServerPlayer player,
			net.minecraft.core.BlockPos guardPost) {
		StoryModeData data = data(player.getServer());
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.NIGHT) {
			throw new IllegalStateException("Story Mode is not ready to start a night.");
		}
		if (data.getActiveAnimatronics().isEmpty()) {
			throw new IllegalStateException("No animatronics have been selected for this run.");
		}
		if (NightManager.isRunning()) {
			throw new IllegalStateException("A night is already running.");
		}

		FnafData worldData = FnafData.get(player.getServer());
		if (worldData.toyFreddyAi > 0 && worldData.toyFreddyArcade == null) {
			throw new IllegalStateException("Сначала настрой точку игрового автомата Toy Freddy: /fnaf toy-freddy set.");
		}

		// Rockstar Freddy's Investment line pays once at the beginning of each round.
		if (data.ownsStoryUpgrade("investment_cupcake")) {
			data.addStoryItem("golden_cupcake");
		} else if (data.ownsStoryUpgrade("investment_2")) {
			data.addLocalCoins(15);
		} else if (data.ownsStoryUpgrade("investment_1")) {
			data.addLocalCoins(8);
		} else if (data.ownsStoryUpgrade("investment")) {
			data.addLocalCoins(2);
		}

		// Mini-Reaper removes a random member of the chosen active roster before the night starts.
	int reaperKills = data.ownsStoryUpgrade("mini_reaper_1") ? 2
				: data.ownsStoryUpgrade("mini_reaper") ? 1 : 0;
		List<String> nightRoster = new ArrayList<>(data.getActiveAnimatronics());
		if (reaperKills > 0) {
			Collections.shuffle(nightRoster);
			for (int i = 0; i < Math.min(reaperKills, nightRoster.size()); i++) {
				nightRoster.remove(0);
			}
		}

		return NightManager.start(player.serverLevel(), player, guardPost, Set.copyOf(nightRoster));
	}

	public static int requiredQuota(StoryModeData data) {
		StoryModeData.Difficulty difficulty = data.getDifficulty();
		if (difficulty == null || !data.isRunActive()) return 0;
		return data.getRound() == 1
				? difficulty.firstRoundQuota
				: difficulty.laterRoundQuota;
	}

	public static boolean toggleCandidate(MinecraftServer server, String id) {
		StoryModeData data = data(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.ANIMATRONIC_SELECTION) return false;
		if (data.getCurrentSelection().contains(id)) return data.deselectCandidate(id);
		if (data.getCurrentSelection().size() >= requiredQuota(data)) return false;
		return data.selectCandidate(id);
	}

	public static boolean selectCandidate(MinecraftServer server, String id) {
		StoryModeData data = data(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.ANIMATRONIC_SELECTION) {
			return false;
		}
		if (data.getCurrentSelection().size() >= requiredQuota(data)) return false;
		return data.selectCandidate(id);
	}

	/** Commits the chosen roster only when the exact round quota is satisfied. */
	public static void completeCandidateSelection(MinecraftServer server) {
		StoryModeData data = data(server);
		int required = requiredQuota(data);
		if (required == 0 || data.getCurrentSelection().size() != required) {
			throw new IllegalStateException("Select exactly " + required + " animatronics before continuing.");
		}
		data.completeAnimatronicSelection();
	}
}
