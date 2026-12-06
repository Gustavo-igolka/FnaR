package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Сохраняемые данные мира: маршруты и интеллект аниматроников. */
public class FnafData extends SavedData {
	public final Map<String, List<BlockPos>> routes = new HashMap<>();
	public final Map<String, Integer> ai = new HashMap<>();

	public static final SavedData.Factory<FnafData> FACTORY =
			new SavedData.Factory<>(FnafData::new, FnafData::load, null);

	public static FnafData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "fnaf_data");
	}

	public int getAi(Animatronic a) {
		return ai.getOrDefault(a.id, Animatronic.DEFAULT_AI);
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
		return data;
	}
}
