package com.gustavo.fnaf;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Physical routing for the Story Mode three-door hub and individual vendor rooms. */
public final class StoryShopWorldManager {
	private StoryShopWorldManager() {}

	public static void setHub(ServerPlayer player) {
		requireOverworld(player);
		FnafData data = FnafData.get(player.getServer());
		data.storyShopHub = player.blockPosition();
		data.setDirty();
	}

	public static void setGuardPost(ServerPlayer player) {
		requireOverworld(player);
		FnafData data = FnafData.get(player.getServer());
		data.storyGuardPost = player.blockPosition();
		data.setDirty();
	}

	public static void setDoor(ServerPlayer player, int slot) {
		requireOverworld(player);
		HitResult target = player.pick(8.0D, 0.0F, false);
		if (!(target instanceof BlockHitResult blockHit) || target.getType() != HitResult.Type.BLOCK)
			throw new IllegalStateException("Посмотри прямо на блок двери с расстояния до 8 блоков.");
		FnafData data = FnafData.get(player.getServer());
		BlockPos selected = blockHit.getBlockPos();
		for (int i = 0; i < data.storyShopDoors.length; i++) {
			if (i != slot - 1 && selected.equals(data.storyShopDoors[i]))
				throw new IllegalStateException("Этот блок уже назначен двери №" + (i + 1) + ".");
		}
		data.storyShopDoors[slot - 1] = selected;
		data.setDirty();
	}

	public static void setVendorPoint(ServerPlayer player, String vendor, boolean entry) {
		requireOverworld(player);
		FnafData data = FnafData.get(player.getServer());
		(entry ? data.storyShopEntries : data.storyShopExits).put(vendor, player.blockPosition());
		data.setDirty();
	}

	public static String info(ServerPlayer player) {
		FnafData data = FnafData.get(player.getServer());
		StringBuilder out = new StringBuilder("Story Mode locations:");
		out.append("\nHub: ").append(pos(data.storyShopHub));
		out.append("\nGuard post: ").append(pos(data.storyGuardPost));
		for (int i = 0; i < 3; i++) out.append("\nDoor ").append(i + 1).append(": ").append(pos(data.storyShopDoors[i]));
		for (String vendor : List.of("rockstar_freddy", "rockstar_bonnie", "rockstar_chica",
				"rockstar_foxy", "spring_bonnie", "fredbear", "nightmare", "fazent",
				"glitchtrap", "candy_cadet", "el_chip")) {
			if (data.storyShopEntries.containsKey(vendor) || data.storyShopExits.containsKey(vendor)) {
				out.append("\n").append(vendor).append(" entry=").append(pos(data.storyShopEntries.get(vendor)))
						.append(" exit=").append(pos(data.storyShopExits.get(vendor)));
			}
		}
		return out.toString();
	}

	private static String pos(BlockPos pos) { return pos == null ? "не задана" : pos.getX()+", "+pos.getY()+", "+pos.getZ(); }

	private static void requireOverworld(ServerPlayer player) {
		if (player.level().dimension() != Level.OVERWORLD)
			throw new IllegalStateException("Точки хаба и комнат Story Mode нужно настраивать в обычном мире.");
	}

	public static void teleport(ServerPlayer player, BlockPos pos) {
		player.teleportTo(player.getServer().overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
				Set.of(), player.getYRot(), player.getXRot());
	}

	public static BlockPos requireGuardPost(FnafData data) {
		if (data.storyGuardPost == null)
			throw new IllegalStateException("Не задан пост охраны Story Mode. Встань на пост и выполни /fnaf story locations guard-post.");
		return data.storyGuardPost;
	}

	public static void validateHub(FnafData data) {
		if (data.storyShopHub == null) throw new IllegalStateException("Не задан хаб Story Mode. Используй /fnaf story locations hub.");
		for (int i = 0; i < 3; i++) {
			if (data.storyShopDoors[i] == null)
				throw new IllegalStateException("Не настроена дверь №" + (i + 1) + ". Встань у неё и выполни /fnaf story locations door " + (i + 1) + ".");
		}
	}

	public static void sendToHub(ServerPlayer player) {
		FnafData data = FnafData.get(player.getServer());
		validateHub(data);
		teleport(player, data.storyShopHub);
	}

	/** Called by Fabric's block-use callback; only the three configured blocks are interactive. */
	public static boolean useDoor(ServerPlayer player, BlockPos clicked) {
		if (player.level().dimension() != Level.OVERWORLD) return false;
		StoryModeData story = StoryModeData.get(player.getServer());
		if (!story.isRunActive() || story.getStage() != StoryModeData.Stage.SHOP
				|| !story.getSelectedShop().isEmpty() || story.getShopOffers().size() != 3) return false;
		FnafData world = FnafData.get(player.getServer());
		for (int i = 0; i < world.storyShopDoors.length; i++) {
			BlockPos door = world.storyShopDoors[i];
			if (door == null || !door.equals(clicked)) continue;
			String vendor = story.getShopOffers().get(i);
			BlockPos entry = world.storyShopEntries.get(vendor);
			if (entry == null) {
				player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
						"Не настроен вход в комнату продавца " + vendor + ". Используй /fnaf story locations room " + vendor + " entry."));
				return true;
			}
			try {
				StoryShopManager.choose(player.getServer(), vendor);
				teleport(player, entry);
				StoryShopUiManager.open(player);
			} catch (IllegalStateException ex) {
				player.sendSystemMessage(net.minecraft.network.chat.Component.literal(ex.getMessage()));
			}
			return true;
		}
		return false;
	}

	public static void leaveShop(ServerPlayer player) {
		StoryModeData story = StoryModeData.get(player.getServer());
		String vendor = story.getSelectedShop();
		FnafData world = FnafData.get(player.getServer());
		BlockPos exit = world.storyShopExits.get(vendor);
		if (exit == null) throw new IllegalStateException("Не настроен выход из комнаты " + vendor
				+ ". Используй /fnaf story locations room " + vendor + " exit.");
		StoryShopManager.leave(player.getServer());
		teleport(player, exit);
		StoryShopUiManager.openCandidateSelection(player);
	}

	public static List<String> unlockedGuards(ServerPlayer player) {
		return StoryModeData.get(player.getServer()).getUnlockedGuards().stream().sorted().toList();
	}
}
