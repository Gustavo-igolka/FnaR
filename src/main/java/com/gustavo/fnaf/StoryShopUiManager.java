package com.gustavo.fnaf;

import java.util.List;

import com.gustavo.fnaf.net.StoryShopStatePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Validates and serves client actions for the inter-round vendor scene. */
public final class StoryShopUiManager {
	private StoryShopUiManager() {}

	public static void open(ServerPlayer player) {
		StoryModeData data = StoryModeData.get(player.getServer());
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP
				|| data.getSelectedShop().isEmpty()) {
			throw new IllegalStateException("Сначала выбери продавца через /fnaf story shop <vendor>.");
		}
		send(player, "menu", "", "");
	}

	public static void openGuardSelection(ServerPlayer player) {
		StoryModeData data = StoryModeData.get(player.getServer());
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.ANIMATRONIC_SELECTION)
			throw new IllegalStateException("Сейчас нельзя выбирать охранника.");
		List<String> guards = StoryShopWorldManager.unlockedGuards(player).stream()
				.map(id -> id + " — " + id.replace('_', ' '))
				.toList();
		ServerPlayNetworking.send(player, new StoryShopStatePayload("guard_select", "",
				String.join("\n", guards), "", "Выбери охранника для этой ночи.",
				String.format(java.util.Locale.ROOT, "%.1f ГМ", data.getGlobalCoins())));
	}

	private static void openCandidateSelection(ServerPlayer player) {
		StoryModeData data = StoryModeData.get(player.getServer());
		if (data.getCurrentCandidates().isEmpty()) StoryModeManager.generateCandidates(player.getServer());
		sendCandidateSelection(player, "");
	}

	private static void sendCandidateSelection(ServerPlayer player, String message) {
		StoryModeData data = StoryModeData.get(player.getServer());
		int quota = StoryModeManager.requiredQuota(data);
		List<String> rows = data.getCurrentCandidates().stream()
				.map(id -> id + " — " + id.replace('_', ' ')
						+ (data.getCurrentSelection().contains(id) ? " [ВЫБРАН]" : ""))
				.toList();
		String progress = "Выбрано: " + data.getCurrentSelection().size() + "/" + quota
				+ ". Нажми на персонажа, чтобы добавить или убрать его из состава.";
		if (message != null && !message.isBlank()) progress += " " + message;
		ServerPlayNetworking.send(player, new StoryShopStatePayload("animatronic_select", "",
				String.join("\n", rows), "", progress,
				String.format(java.util.Locale.ROOT, "%.1f ГМ", data.getGlobalCoins())));
	}

	public static void handle(ServerPlayer player, String action, String item) {
		try {
			StoryModeData data = StoryModeData.get(player.getServer());
			if ("guard".equals(action) && data.isRunActive()
					&& data.getStage() == StoryModeData.Stage.ANIMATRONIC_SELECTION) {
				StoryShopWorldManager.selectGuard(player, item);
				openCandidateSelection(player);
				return;
			}
			if ("candidate".equals(action) && data.isRunActive()
					&& data.getStage() == StoryModeData.Stage.ANIMATRONIC_SELECTION) {
				boolean changed = StoryModeManager.toggleCandidate(player.getServer(), item);
				sendCandidateSelection(player, changed ? "" : "Лимит квоты достигнут или кандидат недоступен.");
				return;
			}
			if ("confirm_candidates".equals(action) && data.isRunActive()
					&& data.getStage() == StoryModeData.Stage.ANIMATRONIC_SELECTION) {
				StoryModeManager.completeCandidateSelection(player.getServer());
				player.sendSystemMessage(Component.literal("Состав ночи подтверждён: "
						+ String.join(", ", data.getActiveAnimatronics())
						+ ". Перейди на пост охраны и запусти /fnaf story night."));
				send(player, "closed", "", "Состав ночи подтверждён.");
				return;
			}
			if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP
					|| data.getSelectedShop().isEmpty()) {
				send(player, "closed", "", "Сейчас магазин недоступен.");
				return;
			}
			switch (action) {
				case "menu" -> send(player, "menu", "", "");
				case "catalog" -> send(player, "catalog", "", "");
				case "talk" -> send(player, "talk", dialogue(data.getSelectedShop()), "");
				case "buy" -> {
					double cost = StoryShopManager.buy(player.getServer(), item);
					send(player, "catalog", "", "Покупка совершена за "
							+ String.format(java.util.Locale.ROOT, "%.1f", cost) + " ГМ.");
				}
				case "leave" -> {
					StoryShopWorldManager.leaveShop(player);
				}
				default -> send(player, "menu", "", "Неизвестное действие.");
			}
		} catch (IllegalStateException ex) {
			StoryModeData data = StoryModeData.get(player.getServer());
			if (data.isRunActive() && data.getStage() == StoryModeData.Stage.ANIMATRONIC_SELECTION) {
				if (!data.getCurrentCandidates().isEmpty()) sendCandidateSelection(player, ex.getMessage());
				else openGuardSelection(player);
			} else {
				send(player, "menu", "", ex.getMessage());
			}
		}
	}

	private static void send(ServerPlayer player, String view, String dialogue, String message) {
		StoryModeData data = StoryModeData.get(player.getServer());
		String vendor = data.getSelectedShop();
		List<String> lines = List.of();
		if ("catalog".equals(view)) {
			try {
				lines = StoryShopManager.catalog(player.getServer());
			} catch (IllegalStateException ex) {
				message = ex.getMessage();
			}
		}
		String balance = String.format(java.util.Locale.ROOT, "%.1f ГМ", data.getGlobalCoins());
		ServerPlayNetworking.send(player, new StoryShopStatePayload(view, vendor,
				String.join("\n", lines), dialogue, message == null ? "" : message, balance));
	}

	private static String dialogue(String vendor) {
		return switch (vendor) {
			case "rockstar_freddy" -> "О-о, у нас гость! Я Rockstar Freddy — звезда сцены и специалист по выгодным вложениям. Я собрал коллекцию пассивных улучшений, которые работают, пока ты занят выживанием. Хороший план должен приносить пользу обеим сторонам. Ну что, какое вложение сделаешь сегодня?";
			case "rockstar_bonnie" -> "Эй, я Rockstar Bonnie! Я всегда любил аркадные игры и собрал собственную коллекцию, чтобы каждый мог испытать ловкость, побить рекорд и открыть что-нибудь новое. Покупай, играй и возвращайся за следующей — мой зал не закрывается после одной покупки!";
			case "rockstar_chica" -> "Привет, я Rockstar Chica! За кулисами я научилась готовиться к неожиданностям. Я собрала активные устройства и способности, которые можно носить с собой и использовать, когда ситуация становится опасной. Только учти: некоторые вещи занимают место. Выбирай с умом!";
			default -> "Продавец пока не подготовил диалог для этой версии магазина.";
		};
	}
}
