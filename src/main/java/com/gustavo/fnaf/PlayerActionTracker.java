package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Состояние действий охранника и события переходов между состояниями.
 * Аниматроники могут подписываться на события через addListener().
 */
public final class PlayerActionTracker {
	public enum Action {
		TABLET_OPENED, TABLET_CLOSED, CAMERA_CHANGED,
		MASK_EQUIPPED, MASK_REMOVED,
		FLASHLIGHT_ENABLED, FLASHLIGHT_DISABLED, FLASHLIGHT_TARGET_CHANGED,
		LEFT_DOOR_OPENED, LEFT_DOOR_CLOSED, RIGHT_DOOR_OPENED, RIGHT_DOOR_CLOSED
	}

	public enum TargetType { NONE, LEFT_DOOR, RIGHT_DOOR, FRONT_WINDOW, CAMERA }

	public record Target(TargetType type, int cameraIndex) {
		public static Target none() { return new Target(TargetType.NONE, -1); }
		public static Target camera(int index) { return new Target(TargetType.CAMERA, index); }
	}

	public record Snapshot(boolean tabletOpen, int cameraIndex, boolean maskOn,
			boolean flashlightOn, Target flashlightTarget, boolean leftDoorOpen, boolean rightDoorOpen) {}

	public record Event(UUID playerId, Action action, Snapshot before, Snapshot after) {}

	private static final List<Consumer<Event>> LISTENERS = new ArrayList<>();
	private static Snapshot state = new Snapshot(false, -1, false, false, Target.none(), true, true);

	private PlayerActionTracker() {}

	public static Snapshot getState() { return state; }

	public static void addListener(Consumer<Event> listener) {
		if (listener != null && !LISTENERS.contains(listener)) LISTENERS.add(listener);
	}

	public static void removeListener(Consumer<Event> listener) { LISTENERS.remove(listener); }

	public static void setTabletOpen(UUID player, boolean open) {
		if (state.tabletOpen() == open) return;
		update(player, open ? Action.TABLET_OPENED : Action.TABLET_CLOSED,
				new Snapshot(open, state.cameraIndex(), state.maskOn(), state.flashlightOn(),
						state.flashlightTarget(), state.leftDoorOpen(), state.rightDoorOpen()));
	}

	public static void setCameraIndex(UUID player, int index) {
		if (state.cameraIndex() == index) return;
		update(player, Action.CAMERA_CHANGED,
				new Snapshot(state.tabletOpen(), index, state.maskOn(), state.flashlightOn(),
						state.flashlightTarget(), state.leftDoorOpen(), state.rightDoorOpen()));
	}

	public static void setMask(UUID player, boolean on) {
		if (state.maskOn() == on) return;
		update(player, on ? Action.MASK_EQUIPPED : Action.MASK_REMOVED,
				new Snapshot(state.tabletOpen(), state.cameraIndex(), on, state.flashlightOn(),
						state.flashlightTarget(), state.leftDoorOpen(), state.rightDoorOpen()));
	}

	public static void setFlashlight(UUID player, boolean on) {
		if (state.flashlightOn() == on) return;
		update(player, on ? Action.FLASHLIGHT_ENABLED : Action.FLASHLIGHT_DISABLED,
				new Snapshot(state.tabletOpen(), state.cameraIndex(), state.maskOn(), on,
						on ? state.flashlightTarget() : Target.none(), state.leftDoorOpen(), state.rightDoorOpen()));
	}

	public static void setFlashlightTarget(UUID player, Target target) {
		if (target == null) target = Target.none();
		if (state.flashlightTarget().equals(target)) return;
		update(player, Action.FLASHLIGHT_TARGET_CHANGED,
				new Snapshot(state.tabletOpen(), state.cameraIndex(), state.maskOn(), state.flashlightOn(),
						target, state.leftDoorOpen(), state.rightDoorOpen()));
	}

	public static void setDoor(UUID player, boolean left, boolean open) {
		boolean old = left ? state.leftDoorOpen() : state.rightDoorOpen();
		if (old == open) return;
		update(player, left
						? (open ? Action.LEFT_DOOR_OPENED : Action.LEFT_DOOR_CLOSED)
						: (open ? Action.RIGHT_DOOR_OPENED : Action.RIGHT_DOOR_CLOSED),
				new Snapshot(state.tabletOpen(), state.cameraIndex(), state.maskOn(), state.flashlightOn(),
						state.flashlightTarget(), left ? open : state.leftDoorOpen(),
						left ? state.rightDoorOpen() : open));
	}

	public static void reset() {
		state = new Snapshot(false, -1, false, false, Target.none(), true, true);
	}

	private static void update(UUID player, Action action, Snapshot next) {
		Snapshot before = state;
		state = next;
		Event event = new Event(player, action, before, next);
		for (Consumer<Event> listener : List.copyOf(LISTENERS)) listener.accept(event);
	}
}
