package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;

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
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;

/** Управляет ночью: охранник, двери, время, спавн аниматроников и рулетка. */
public final class NightManager {
	public record Selection(Animatronic animatronic, int route) {}

	private static final int DOOR_SCAN_RADIUS = 16;
	private static final ResourceLocation FREEZE_ID = FnaR.id("guard_freeze");

	private static boolean running = false;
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
	private static boolean flashlight = false;
	private static double power = 100.0;
	private static int nightTicks = 0;
	private static int hourSeconds = 60;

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

	public static void setHourSeconds(int s) { hourSeconds = s; }
	public static int getHourSeconds() { return hourSeconds; }

	public static boolean toggleDebug() {
		debug = !debug;
		return debug;
	}

	public static void select(UUID player, Selection s) { selections.put(player, s); }
	public static Selection getSelection(UUID player) { return selections.get(player); }

	public static void reset() {
		running = false;
		guard = null;
		entities.clear();
		timers.clear();
		level = null;
	}

	// ---------- старт и стоп ----------

	/**
	 * Запуск ночи. guard может быть null (запуск командой без охранника).
	 * Возвращает аниматроников, которые не появились (нет маршрута).
	 */
	public static List<Animatronic> start(ServerLevel lvl, ServerPlayer g, BlockPos postPos) {
		stop();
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
		flashlight = false;
		power = 100.0;
		nightTicks = 0;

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
		running = true;
		return missing;
	}

	public static void stop() {
		for (AnimatronicEntity e : entities.values()) e.discard();
		entities.clear();
		timers.clear();
		if (guard != null) {
			unfreeze(guard);
			ServerPlayNetworking.send(guard, new GuardStatePayload(false));
		}
		guard = null;
		running = false;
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

	/** Действие с клавиши: 0 левая дверь, 1 правая дверь, 2 маска, 3 камеры, 4 фонарик. */
	public static void handleAction(ServerPlayer p, int action) {
		if (!running || guard == null || !guard.getUUID().equals(p.getUUID())) return;
		switch (action) {
			case 0 -> toggleDoor(true);
			case 1 -> toggleDoor(false);
			case 2 -> { mask = !mask; if (mask) cameras = false; }
			case 3 -> { cameras = !cameras; if (cameras) mask = false; }
			case 4 -> flashlight = !flashlight;
			default -> { }
		}
		ServerPlayNetworking.send(p, new MaskStatePayload(mask));
	}

	private static void toggleDoor(boolean left) {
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

	/** Общий заряд: закрытые двери, камеры и фонарик расходуют энергию. */
	private static void tickPower() {
		double drainPerSecond = (flashlight ? 0.8 : 0.0)
				+ (cameras ? 0.35 : 0.0)
				+ (!leftOpen ? 0.15 : 0.0)
				+ (!rightOpen ? 0.15 : 0.0);
		if (drainPerSecond <= 0.0 || power <= 0.0) return;
		power = Math.max(0.0, power - drainPerSecond / 20.0);
		if (power <= 0.0) {
			flashlight = false;
			cameras = false;
			leftOpen = true;
			rightOpen = true;
			setDoors(true, true);
			setDoors(false, true);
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
				+ "  §7[S] Кам: " + (cameras ? "§aвкл" : "§8выкл")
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
		stop();
		showTitle(g, "§a6 AM", "§fТы пережил ночь");
	}

	private static void scare(AnimatronicEntity e) {
		ServerPlayer g = guard;
		String name = e.getKind().title;
		stop();
		g.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.MASTER, 1.0F, 0.6F);
		showTitle(g, "§4§l" + name, "§cТы проиграл");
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

	public static void tick(MinecraftServer server) {
		if (!running || level == null) return;
		FnafData data = FnafData.get(server);

		if (guard != null) {
			if (guard.isRemoved() || !guard.isAlive() || guard.level() != level) {
				stop();
				return;
			}
			nightTicks++;
			lockGuard();
			tickPower();
			if (nightTicks % 5 == 0) showStatus();
			if (nightTicks >= 6 * hourSeconds * 20) {
				win();
				return;
			}
		}

		for (Animatronic a : Animatronic.values()) {
			AnimatronicEntity e = entities.get(a);
			if (e == null || !e.isAlive()) continue;

			int t = timers.merge(a, 1, Integer::sum);
			if (t < a.intervalTicks) continue;
			timers.put(a, 0);

			int ai = data.getAi(a);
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
				if (e.isAlive() && e.isAtOffice() && e.distanceToSqr(guard) < 36.0) {
					scare(e);
					return;
				}
			}
		}
	}
}
