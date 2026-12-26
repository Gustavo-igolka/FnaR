package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Сохраняемые данные мира: маршруты и интеллект аниматроников. */
public class FnafData extends SavedData {
	public final Map<String, List<BlockPos>> routes = new HashMap<>();
	public final Map<String, Integer> ai = new HashMap<>();
	public final List<CameraPoint> cameras = new ArrayList<>();
	/** Точка появления аниматроников у переднего окна. */
	public BlockPos windowSpawn;
	/** Физические точки появления аниматроников из левого и правого выхода вентиляции. */
	public BlockPos leftVentExit;
	public BlockPos rightVentExit;
	/** Отдельно настраиваемая точка игрового автомата для встречи Toy Freddy. */
	public BlockPos toyFreddyArcade;
	/** AI level controls the final-seconds deadline for stopping Toy Freddy. */
	public int toyFreddyAi = 10;

	/** Сохранённая точка наблюдения: координаты и направление взгляда. */
	public record CameraPoint(double x, double y, double z, float yaw, float pitch) {}

	public static final SavedData.Factory<FnafData> FACTORY =
			new SavedData.Factory<>(FnafData::new, FnafData::load, null);

	public static FnafData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "fnaf_data");
	}

	public int getAi(Animatronic a) {
		return ai.getOrDefault(a.id, a.defaultAi);
	}

	public void setAi(Animatronic a, int value) {
		ai.put(a.id, value);
		setDirty();
	}

	/** Маршрут для изменения (создаётся, если ещё нет). */
	public List<BlockPos> routeMutable(String key) {
		setDirty();
		return routes.computeIfAbsent(key, k -> new ArrayList<>());
	}

	public List<BlockPos> route(String key) {
		return routes.getOrDefault(key, List.of());
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag r = new CompoundTag();
		for (Map.Entry<String, List<BlockPos>> e : routes.entrySet()) {
			r.putLongArray(e.getKey(), e.getValue().stream().mapToLong(BlockPos::asLong).toArray());
		}
		tag.put("routes", r);

		CompoundTag a = new CompoundTag();
		for (Map.Entry<String, Integer> e : ai.entrySet()) {
			a.putInt(e.getKey(), e.getValue());
		}
		tag.put("ai", a);

		ListTag cameraList = new ListTag();
		for (CameraPoint point : cameras) {
			CompoundTag c = new CompoundTag();
			c.putDouble("x", point.x());
			c.putDouble("y", point.y());
			c.putDouble("z", point.z());
			c.putFloat("yaw", point.yaw());
			c.putFloat("pitch", point.pitch());
			cameraList.add(c);
		}
		tag.put("cameras", cameraList);
		if (windowSpawn != null) tag.putLong("windowSpawn", windowSpawn.asLong());
		if (leftVentExit != null) tag.putLong("leftVentExit", leftVentExit.asLong());
		if (rightVentExit != null) tag.putLong("rightVentExit", rightVentExit.asLong());
		if (toyFreddyArcade != null) tag.putLong("toyFreddyArcade", toyFreddyArcade.asLong());
		tag.putInt("toyFreddyAi", toyFreddyAi);
		return tag;
	}

	public static FnafData load(CompoundTag tag, HolderLookup.Provider registries) {
		FnafData data = new FnafData();
		CompoundTag r = tag.getCompound("routes");
		for (String key : r.getAllKeys()) {
			List<BlockPos> list = new ArrayList<>();
			for (long l : r.getLongArray(key)) list.add(BlockPos.of(l));
			data.routes.put(key, list);
		}
		CompoundTag a = tag.getCompound("ai");
		for (String key : a.getAllKeys()) data.ai.put(key, a.getInt(key));

		ListTag cameraList = tag.getList("cameras", Tag.TAG_COMPOUND);
		for (int i = 0; i < cameraList.size(); i++) {
			CompoundTag c = cameraList.getCompound(i);
			data.cameras.add(new CameraPoint(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"),
					c.getFloat("yaw"), c.getFloat("pitch")));
		}
		if (tag.contains("windowSpawn")) data.windowSpawn = BlockPos.of(tag.getLong("windowSpawn"));
		if (tag.contains("leftVentExit")) data.leftVentExit = BlockPos.of(tag.getLong("leftVentExit"));
		if (tag.contains("rightVentExit")) data.rightVentExit = BlockPos.of(tag.getLong("rightVentExit"));
		if (tag.contains("toyFreddyArcade")) data.toyFreddyArcade = BlockPos.of(tag.getLong("toyFreddyArcade"));
		data.toyFreddyAi = Math.max(0, Math.min(20, tag.contains("toyFreddyAi") ? tag.getInt("toyFreddyAi") : 10));
		return data;
	}
}
