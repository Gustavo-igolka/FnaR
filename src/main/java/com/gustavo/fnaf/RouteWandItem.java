package com.gustavo.fnaf;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Жезл маршрутов. ПКМ по блоку добавляет точку (камеру) в выбранный маршрут,
 * Shift+ПКМ по блоку удаляет последнюю точку. Выбор: /fnaf select <имя> [номер].
 */
public class RouteWandItem extends Item {
	public RouteWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		Level level = ctx.getLevel();
		Player player = ctx.getPlayer();
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (player == null || level.getServer() == null) return InteractionResult.PASS;

		NightManager.Selection sel = NightManager.getSelection(player.getUUID());
		if (sel == null) {
			player.displayClientMessage(Component.literal("§cСначала выбери: /fnaf select <bonnie|chica|freddy|foxy>"), true);
			return InteractionResult.CONSUME;
		}

		FnafData data = FnafData.get(level.getServer());
		List<BlockPos> route = data.routeMutable(sel.animatronic().routeKey(sel.route()));
		String name = sel.animatronic().title
				+ (sel.animatronic() == Animatronic.FREDDY ? " (маршрут " + sel.route() + ")" : "");

		if (player.isShiftKeyDown()) {
			if (!route.isEmpty()) route.remove(route.size() - 1);
			player.displayClientMessage(Component.literal("§e" + name + ": точка удалена, осталось " + route.size()), true);
		} else {
			route.add(ctx.getClickedPos().above());
			player.displayClientMessage(Component.literal("§a" + name + ": точка " + route.size() + " добавлена"), true);
		}
		return InteractionResult.CONSUME;
	}
}
