package com.gustavo.fnaf;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Аниматроник. Сам ходит по маршруту (список точек-камер) через навигацию Minecraft.
 * Шаг по рулетке запускает NightManager через {@link #onRouletteHit()}.
 */
public class AnimatronicEntity extends PathfinderMob {
	/** Фазы Фокси: 0 стоит, 1 выглядывает, 2 готовится, потом бежит. */
	public static final int FOXY_RUN_PHASE = 3;

	private final Animatronic kind;
	private List<BlockPos> route = List.of();
	private int index = 0;
	private int foxyPhase = 0;
	private boolean running = false;
	private boolean announcedOffice = false;
	private BlockPos target = null;
	/** Конечная точка офиса (позиция охранника), после последней точки маршрута. */
	private BlockPos officeTarget = null;
	private int stuck = 0;
	private boolean ventMode = false;
	private boolean ventAtExit = false;
	private boolean atVentExitWorld = false;
	private boolean leftVentExitWorld = false;
	private List<Integer> ventPath = List.of();
	private int ventPathIndex = 0;

	public AnimatronicEntity(EntityType<? extends PathfinderMob> type, Level level, Animatronic kind) {
		super(type, level);
		this.kind = kind;
		this.setInvulnerable(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.FOLLOW_RANGE, 64.0);
	}

	public Animatronic getKind() {
		return kind;
	}

	public int getRouteIndex() {
		return index;
	}

	public int getFoxyPhase() {
		return foxyPhase;
	}

	public boolean isAtOffice() {
		if (ventMode || atVentExitWorld) return false;
		if (route.isEmpty() || index < route.size() - 1 || target == null) return false;
		if (officeTarget == null) {
			return distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5) < 2.25;
		}
		return target.equals(officeTarget)
				&& distanceToSqr(officeTarget.getX() + 0.5, officeTarget.getY() + 0.5, officeTarget.getZ() + 0.5) < 2.25;
	}

	/** Задаёт позицию охранника как отдельную конечную точку за последней точкой маршрута. */
	public void setOfficePoint(BlockPos point) {
		this.officeTarget = point == null ? null : point.immutable();
	}

	public void setRoute(List<BlockPos> newRoute) {
		SharedMechanics.releaseAll(getUUID());
		ventMode = false;
		ventAtExit = false;
		atVentExitWorld = false;
		leftVentExitWorld = false;
		setPose(Pose.STANDING);
		ventPath = List.of();
		ventPathIndex = 0;
		ventMoveCooldown = 0;
		setInvisible(false);
		this.route = List.copyOf(newRoute);
		this.index = 0;
		this.foxyPhase = 0;
		this.running = false;
		this.announcedOffice = false;
		this.target = route.isEmpty() ? null : route.get(0);
	}

	/**
	 * Запускает индивидуальный для аниматроника маршрут из центральной верхней клетки 1-3.
	 * Выбор левого или правого выхода делает вызывающая механика самого аниматроника.
	 */
	public boolean startVentRoute(boolean leftExit) {
		List<Integer> path = VentNetwork.findPathToExit(leftExit);
		if (path.isEmpty()) return false;
		SharedMechanics.releaseAll(getUUID());
		getNavigation().stop();
		ventPath = path;
		ventPathIndex = 0;
		ventMode = true;
		ventAtExit = false;
		atVentExitWorld = false;
		leftVentExitWorld = false;
		ventMoveCooldown = 0;
		setInvisible(true);
		boolean entered = SharedMechanics.requestVentCell(getUUID(), path.get(0));
		return entered || SharedMechanics.isWaitingForVentCell(getUUID(), path.get(0));
	}

	private int ventMoveCooldown = 0;

	/** Один логический шаг по сетке; координаты сущности Minecraft не меняются. */
	private void tickVentMovement() {
		if (ventPath.isEmpty() || ventAtExit) return;
		int currentCell = ventPath.get(ventPathIndex);
		if (SharedMechanics.getVentCell(getUUID()) != currentCell) {
			SharedMechanics.requestVentCell(getUUID(), currentCell);
			return;
		}
		if (ventMoveCooldown > 0) {
			ventMoveCooldown--;
			return;
		}
		if (ventPathIndex >= ventPath.size() - 1) {
			ventAtExit = true;
			return;
		}
		int nextCell = ventPath.get(ventPathIndex + 1);
		if (SharedMechanics.tryAdvanceVentCell(getUUID(), currentCell, nextCell)) {
			ventPathIndex++;
			ventMoveCooldown = 20;
			if (VentNetwork.isExit(nextCell)) ventAtExit = true;
		}
	}

	public int getVentCell() {
		return ventMode ? SharedMechanics.getVentCell(getUUID()) : -1;
	}

	public boolean isInVentilation() {
		return ventMode;
	}

	/** Аниматроник достиг одной из двух вентиляционных точек выхода. */
	public boolean hasReachedVentExit() {
		return ventMode && ventAtExit;
	}

	/** Клетка выхода: 3-1 или 3-5; -1, если выход ещё не достигнут. */
	public int getVentExitCell() {
		return hasReachedVentExit() ? SharedMechanics.getVentCell(getUUID()) : -1;
	}

	public boolean isAtLeftVentExit() {
		return getVentExitCell() == VentNetwork.LEFT_EXIT;
	}

	public boolean isAtRightVentExit() {
		return getVentExitCell() == VentNetwork.RIGHT_EXIT;
	}

	/**
	 * Переносит аниматроника из виртуального выхода в заданный пустой блок мира.
	 * SWIMMING используется как ванильная низкая поза ползания.
	 */
	public void materializeAtVentExit(BlockPos spawn, boolean leftExit) {
		SharedMechanics.releaseAll(getUUID());
		getNavigation().stop();
		ventMode = false;
		ventAtExit = false;
		ventPath = List.of();
		ventPathIndex = 0;
		ventMoveCooldown = 0;
		route = List.of();
		index = 0;
		target = null;
		officeTarget = null;
		running = false;
		announcedOffice = false;
		atVentExitWorld = true;
		leftVentExitWorld = leftExit;
		setInvisible(false);
		setPose(Pose.SWIMMING);
		moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, getYRot(), 0.0F);
	}

	public boolean isAtVentExitWorld() {
		return atVentExitWorld;
	}

	public boolean isAtLeftVentExitWorld() {
		return atVentExitWorld && leftVentExitWorld;
	}

	public boolean isAtRightVentExitWorld() {
		return atVentExitWorld && !leftVentExitWorld;
	}

	/** Индивидуальная механика аниматроника вызывает это после обработки своего выхода. */
	public void leaveVentilation() {
		SharedMechanics.releaseAll(getUUID());
		ventMode = false;
		ventAtExit = false;
		atVentExitWorld = false;
		leftVentExitWorld = false;
		setPose(Pose.STANDING);
		ventPath = List.of();
		ventPathIndex = 0;
		ventMoveCooldown = 0;
	}


	/** Сила звука аудиоловушки в текущей клетке: 2 — центр, 1 — край области 3×3, 0 — вне неё. */
	public int getVentAudioLureStrength() {
		int ownCell = SharedMechanics.getVentCell(getUUID());
		return ownCell < 0 ? 0 : SharedMechanics.getVentLureStrength(ownCell);
	}

	/** Запрос на общее переднее окно. Пока слот занят, аниматроник остаётся в очереди. */
	public boolean requestFrontWindow() {
		return SharedMechanics.requestWindow(getUUID());
	}

	public boolean isFrontWindowOccupant() {
		return SharedMechanics.isWindowOccupant(getUUID());
	}

	public void releaseFrontWindow() {
		SharedMechanics.releaseWindow(getUUID());
	}

	/** Доступно только персонажам, которым явно разрешена блокировка дверного проёма. */
	public boolean tryOccupyDoor(boolean left) {
		return SharedMechanics.tryBlockDoor(getUUID(),
				left ? SharedMechanics.DoorSide.LEFT : SharedMechanics.DoorSide.RIGHT,
				getKind().canBlockDoor);
	}

	public void releaseDoorOpening() {
		SharedMechanics.releaseDoor(getUUID());
	}

	/** Можно ли сейчас дойти до точки (закрытая дверь на пути = нельзя). */
	private boolean canReach(BlockPos p) {
		Path path = getNavigation().createPath(p, 0);
		return path != null && path.canReach();
	}

	/** Проверяет, пересекает ли отрезок между двумя заданными точками закрытую дверь офиса. */
	private boolean hasDoorObstructionBetween(BlockPos start, BlockPos destination, boolean includeClosedDoor) {
		double x1 = start.getX() + 0.5;
		double y1 = start.getY() + 0.5;
		double z1 = start.getZ() + 0.5;
		double x2 = destination.getX() + 0.5;
		double y2 = destination.getY() + 0.5;
		double z2 = destination.getZ() + 0.5;
		double dx = x2 - x1;
		double dy = y2 - y1;
		double dz = z2 - z1;
		double lengthSq = dx * dx + dy * dy + dz * dz;
		if (lengthSq < 1.0E-6) return false;

		int minX = Math.min(BlockPos.containing(x1, y1, z1).getX(), destination.getX()) - 1;
		int minY = Math.min(BlockPos.containing(x1, y1, z1).getY(), destination.getY()) - 1;
		int minZ = Math.min(BlockPos.containing(x1, y1, z1).getZ(), destination.getZ()) - 1;
		int maxX = Math.max(BlockPos.containing(x1, y1, z1).getX(), destination.getX()) + 1;
		int maxY = Math.max(BlockPos.containing(x1, y1, z1).getY(), destination.getY()) + 1;
		int maxZ = Math.max(BlockPos.containing(x1, y1, z1).getZ(), destination.getZ()) + 1;

		for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
			BlockState state = level().getBlockState(pos);
			if (!(state.getBlock() instanceof OfficeDoorBlock door)) continue;
			SharedMechanics.DoorSide side = door.isLeft()
					? SharedMechanics.DoorSide.LEFT : SharedMechanics.DoorSide.RIGHT;
			boolean obstructed = SharedMechanics.isDoorBlocked(side, getUUID())
					|| (includeClosedDoor && !state.getValue(OfficeDoorBlock.OPEN));
			if (!obstructed) continue;

			double px = pos.getX() + 0.5 - x1;
			double py = pos.getY() + 0.5 - y1;
			double pz = pos.getZ() + 0.5 - z1;
			double t = Math.max(0.0, Math.min(1.0, (px * dx + py * dy + pz * dz) / lengthSq));
			double ex = x1 + t * dx;
			double ey = y1 + t * dy;
			double ez = z1 + t * dz;
			double ddx = pos.getX() + 0.5 - ex;
			double ddy = pos.getY() + 0.5 - ey;
			double ddz = pos.getZ() + 0.5 - ez;
			if (ddx * ddx + ddy * ddy + ddz * ddz <= 1.0) return true;
		}
		return false;
	}

	/** Дверной аниматроник отступает к началу маршрута; Фокси теряет весь прогресс фазы. */
	private void retreatToStart() {
		if (!kind.doorBased || route.isEmpty()) return;
		getNavigation().stop();
		index = 0;
		target = route.get(0);
		foxyPhase = 0;
		running = false;
		announcedOffice = false;
		stuck = 0;
		navigate();
	}

	/** Выпала рулетка: делаем шаг, если путь свободен. */
	public void onRouletteHit() {
		if (route.size() < 2) return;

		if (kind == Animatronic.FOXY) {
			if (running || index >= route.size() - 1) return;
			foxyPhase++;
			if (foxyPhase >= FOXY_RUN_PHASE) running = true; // дальше бежит сам в tick()
		} else if (index < route.size() - 1) {
			BlockPos next = route.get(index + 1);
			if (canReach(next)) {
				stepTo(index + 1);
			}
		}
	}

	private void stepTo(int newIndex) {
		index = newIndex;
		target = route.get(index);
		stuck = 0;
		navigate();
	}

	private void navigate() {
		if (target == null) return;
		double y = target.equals(officeTarget) ? target.getY() + 0.5 : target.getY();
		getNavigation().moveTo(target.getX() + 0.5, y, target.getZ() + 0.5, running ? 1.7 : 1.0);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) return;
		if (ventMode) {
			tickVentMovement();
			return;
		}
		if (target == null) return;

		// Если дверь закрыли уже во время движения, не оставляем аниматроника у неё.
		// Проверяем именно последний отрезок: от последней точки маршрута до охранника.
		// Проверка выполняется и во время движения, чтобы закрытие двери не позволило обойти её.
		if (officeTarget != null && index >= route.size() - 1 && target.equals(officeTarget)
				&& hasDoorObstructionBetween(route.get(route.size() - 1), officeTarget, false)) {
			// Дверной проём занят другим аниматроником: любой другой должен подождать.
			getNavigation().stop();
			return;
		}
		if (kind.doorBased && officeTarget != null && index >= route.size() - 1
				&& target.equals(officeTarget)
				&& hasDoorObstructionBetween(route.get(route.size() - 1), officeTarget, true)) {
			retreatToStart();
			return;
		}

		double targetY = target.equals(officeTarget) ? target.getY() + 0.5 : target.getY();
		double d = distanceToSqr(target.getX() + 0.5, targetY, target.getZ() + 0.5);
		if (d < 2.25) {
			stuck = 0;
			// Фокси бежит по точкам подряд без рулетки; закрытая дверь возвращает его к первой фазе.
			if (running && index < route.size() - 1) {
				BlockPos next = route.get(index + 1);
				if (canReach(next)) {
					stepTo(index + 1);
				}
				return;
			}
			if (index >= route.size() - 1 && officeTarget != null && !target.equals(officeTarget)) {
				// Последняя точка маршрута достигнута: теперь идём к позиции охранника.
				if (kind.doorBased && hasDoorObstructionBetween(route.get(route.size() - 1), officeTarget, true)) {
					retreatToStart();
					return;
				}
				target = officeTarget;
				navigate();
				return;
			}
			if (index >= route.size() - 1 && !announcedOffice) {
				announcedOffice = true;
				for (ServerPlayer p : ((net.minecraft.server.level.ServerLevel) level()).players()) {
					if (p.distanceToSqr(this) < 40 * 40) {
						p.displayClientMessage(Component.literal("§c" + kind.title + " у офиса!"), true);
					}
				}
			}
			return;
		}

		if (tickCount % 10 == 0 && getNavigation().isDone()) navigate();

		// Застрял в углу: переносим на точку, но только если путь реально есть (двери не обойти)
		if (++stuck > 200) {
			stuck = 0;
			if (canReach(target)) teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		SharedMechanics.releaseAll(getUUID());
		super.remove(reason);
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return false;
	}

	/** Аниматроники не сохраняются в мире: каждую ночь создаются заново. */
	public boolean shouldBeSaved() {
		return false;
	}
}
