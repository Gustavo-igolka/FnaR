package com.gustavo.fnaf;

import java.util.EnumMap;
import java.util.Map;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModRegistry {
	public static final Map<Animatronic, EntityType<AnimatronicEntity>> ENTITIES = new EnumMap<>(Animatronic.class);
	public static Item ROUTE_WAND;
	public static Block GUARD_POST;
	public static Block LEFT_DOOR;
	public static Block RIGHT_DOOR;

	private ModRegistry() {}

	public static void init() {
		for (Animatronic a : Animatronic.values()) {
			EntityType<AnimatronicEntity> type = Registry.register(
					BuiltInRegistries.ENTITY_TYPE,
					FnaR.id(a.id),
					EntityType.Builder.<AnimatronicEntity>of((t, l) -> new AnimatronicEntity(t, l, a), MobCategory.MISC)
							.sized(0.6F, 1.95F)
							.build(a.id));
			FabricDefaultAttributeRegistry.register(type, AnimatronicEntity.createAttributes());
			ENTITIES.put(a, type);
		}

		ROUTE_WAND = Registry.register(
				BuiltInRegistries.ITEM,
				FnaR.id("route_wand"),
				new RouteWandItem(new Item.Properties().stacksTo(1)));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(ROUTE_WAND));

		GUARD_POST = registerBlock("guard_post", new GuardPostBlock(
				BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL)));
		LEFT_DOOR = registerBlock("left_door", new OfficeDoorBlock(true,
				BlockBehaviour.Properties.of().strength(3.0F).sound(SoundType.METAL).noOcclusion()));
		RIGHT_DOOR = registerBlock("right_door", new OfficeDoorBlock(false,
				BlockBehaviour.Properties.of().strength(3.0F).sound(SoundType.METAL).noOcclusion()));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(e -> {
			e.accept(GUARD_POST);
			e.accept(LEFT_DOOR);
			e.accept(RIGHT_DOOR);
		});
	}

	private static Block registerBlock(String name, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, FnaR.id(name), block);
		Registry.register(BuiltInRegistries.ITEM, FnaR.id(name), new BlockItem(block, new Item.Properties()));
		return block;
	}
}
