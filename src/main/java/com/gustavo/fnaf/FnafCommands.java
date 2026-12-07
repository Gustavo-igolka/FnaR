package com.gustavo.fnaf;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.core.BlockPos;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class FnafCommands {
	private static final SuggestionProvider<CommandSourceStack> NAMES = (ctx, builder) ->
			SharedSuggestionProvider.suggest(List.of("bonnie", "chica", "freddy", "foxy"), builder);

	private FnafCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		d.register(Commands.literal("fnaf")
				.requires(s -> s.hasPermission(2))
				.then(Commands.literal("start").executes(c -> start(c.getSource())))
				.then(Commands.literal("stop").executes(c -> stop(c.getSource())))
				.then(Commands.literal("info").executes(c -> info(c.getSource())))
				.then(Commands.literal("debug").executes(c -> debug(c.getSource())))
				.then(Commands.literal("wand").executes(c -> wand(c.getSource())))
				.then(Commands.literal("camera")
						.then(Commands.literal("add").executes(c -> addCamera(c.getSource())))
						.then(Commands.literal("clear").executes(c -> clearCameras(c.getSource())))
						.then(Commands.literal("list").executes(c -> listCameras(c.getSource()))))
				.then(Commands.literal("vent")
						.then(Commands.literal("set")
								.then(Commands.argument("column", IntegerArgumentType.integer(1, 5))
										.then(Commands.argument("row", IntegerArgumentType.integer(1, 3))
											.executes(ctx -> setVentCell(ctx, IntegerArgumentType.getInteger(ctx, "column"), IntegerArgumentType.getInteger(ctx, "row"))))))
						.then(Commands.literal("clear")
								.then(Commands.argument("column", IntegerArgumentType.integer(1, 5))
										.then(Commands.argument("row", IntegerArgumentType.integer(1, 3))
											.executes(ctx -> clearVentCell(ctx, IntegerArgumentType.getInteger(ctx, "column"), IntegerArgumentType.getInteger(ctx, "row"))))))
						.then(Commands.literal("list").executes(ctx -> listVentCells(ctx.getSource()))))
				.then(Commands.literal("window")
						.then(Commands.literal("set").executes(c -> setWindow(c.getSource())))
						.then(Commands.literal("clear").executes(c -> clearWindow(c.getSource())))
						.then(Commands.literal("info").executes(c -> windowInfo(c.getSource()))))
				.then(Commands.literal("hour")
						.then(Commands.argument("seconds", IntegerArgumentType.integer(5, 600))
								.executes(c -> {
									int sec = IntegerArgumentType.getInteger(c, "seconds");
									NightManager.setHourSeconds(sec);
									c.getSource().sendSuccess(() -> Component.literal("Один игровой час = " + sec + " с (ночь = " + sec * 6 + " с)"), true);
									return 1;
								})))
				.then(Commands.literal("ai")
						.then(Commands.argument("name", StringArgumentType.word()).suggests(NAMES)
								.then(Commands.argument("value", IntegerArgumentType.integer(1, 20))
										.executes(c -> setAi(c, IntegerArgumentType.getInteger(c, "value"))))))
				.then(Commands.literal("select")
						.then(Commands.argument("name", StringArgumentType.word()).suggests(NAMES)
								.executes(c -> select(c, 1))
								.then(Commands.argument("route", IntegerArgumentType.integer(1, 9))
										.executes(c -> select(c, IntegerArgumentType.getInteger(c, "route"))))))
				.then(Commands.literal("clear")
						.then(Commands.argument("name", StringArgumentType.word()).suggests(NAMES)
								.executes(c -> clear(c, 1))
								.then(Commands.argument("route", IntegerArgumentType.integer(1, 9))
										.executes(c -> clear(c, IntegerArgumentType.getInteger(c, "route")))))));
	}

	private static int setVentCell(CommandContext<CommandSourceStack> ctx, int column, int row) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		int cell = (row - 1) * 5 + (column - 1);
		FnafData data = FnafData.get(ctx.getSource().getServer());
		BlockPos point = player.blockPosition().immutable();
		data.ventPoints.put(cell, point);
		data.setDirty();
		ctx.getSource().sendSuccess(() -> Component.literal("Ячейка вентиляции " + column + ":" + row
				+ " привязана к координатам " + point.getX() + " " + point.getY() + " " + point.getZ()), true);
		return 1;
	}

	private static int clearVentCell(CommandContext<CommandSourceStack> ctx, int column, int row) {
		int cell = (row - 1) * 5 + (column - 1);
		FnafData data = FnafData.get(ctx.getSource().getServer());
		boolean removed = data.ventPoints.remove(cell) != null;
		data.setDirty();
		ctx.getSource().sendSuccess(() -> Component.literal(removed
				? "Привязка ячейки вентиляции " + column + ":" + row + " удалена."
				: "Ячейка вентиляции " + column + ":" + row + " не была настроена."), true);
		return removed ? 1 : 0;
	}

	private static int listVentCells(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		if (data.ventPoints.isEmpty()) {
			src.sendFailure(Component.literal("Ячейки вентиляции не настроены. Встань в центр ячейки и используй /fnaf vent set <column> <row>."));
			return 0;
		}
		for (int cell = 0; cell < 15; cell++) {
			BlockPos point = data.ventPoints.get(cell);
			if (point == null) continue;
			int column = cell % 5 + 1;
			int row = cell / 5 + 1;
			String line = "Вентиляция " + column + ":" + row + " — "
					+ point.getX() + " " + point.getY() + " " + point.getZ();
			src.sendSuccess(() -> Component.literal(line), false);
		}
		return data.ventPoints.size();
	}

	private static int setWindow(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		FnafData data = FnafData.get(src.getServer());
		data.windowSpawn = p.blockPosition().immutable();
		data.setDirty();
		BlockPos point = data.windowSpawn;
		src.sendSuccess(() -> Component.literal("Точка переднего окна установлена: "
				+ point.getX() + " " + point.getY() + " " + point.getZ()), true);
		return 1;
	}

	private static int clearWindow(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		boolean existed = data.windowSpawn != null;
		data.windowSpawn = null;
		data.setDirty();
		src.sendSuccess(() -> Component.literal(existed ? "Точка переднего окна удалена." : "Точка переднего окна не была задана."), true);
		return existed ? 1 : 0;
	}

	private static int windowInfo(CommandSourceStack src) {
		BlockPos point = FnafData.get(src.getServer()).windowSpawn;
		if (point == null) {
			src.sendFailure(Component.literal("Точка переднего окна не задана. Встань в нужное место и используй /fnaf window set."));
			return 0;
		}
		src.sendSuccess(() -> Component.literal("Точка переднего окна: "
				+ point.getX() + " " + point.getY() + " " + point.getZ()), false);
		return 1;
	}

	private static int addCamera(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		FnafData data = FnafData.get(src.getServer());
		data.cameras.add(new FnafData.CameraPoint(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()));
		data.setDirty();
		int number = data.cameras.size();
		src.sendSuccess(() -> Component.literal("Точка камеры " + number + " сохранена в вашей позиции и направлении взгляда."), true);
		return 1;
	}

	private static int clearCameras(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		int count = data.cameras.size();
		data.cameras.clear();
		data.setDirty();
		src.sendSuccess(() -> Component.literal("Удалено точек камер: " + count), true);
		return 1;
	}

	private static int listCameras(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		if (data.cameras.isEmpty()) {
			src.sendFailure(Component.literal("Точки камер не заданы. Используй /fnaf camera add."));
			return 0;
		}
		for (int i = 0; i < data.cameras.size(); i++) {
			FnafData.CameraPoint p = data.cameras.get(i);
			String line = "Камера " + (i + 1) + ": " + String.format(java.util.Locale.ROOT,
					"%.1f %.1f %.1f (yaw %.1f, pitch %.1f)", p.x(), p.y(), p.z(), p.yaw(), p.pitch());
			src.sendSuccess(() -> Component.literal(line), false);
		}
		return data.cameras.size();
	}

	private static Animatronic parse(CommandContext<CommandSourceStack> c) {
		Animatronic a = Animatronic.byId(StringArgumentType.getString(c, "name"));
		if (a == null) {
			c.getSource().sendFailure(Component.literal("Неизвестный аниматроник. Есть: bonnie, chica, freddy, foxy"));
		}
		return a;
	}

	private static int start(CommandSourceStack src) {
		List<Animatronic> missing = NightManager.start(src.getLevel(), null, null);
		src.sendSuccess(() -> Component.literal("Ночь началась."), true);
		if (!missing.isEmpty()) {
			StringBuilder sb = new StringBuilder("Нет маршрута (нужно минимум 2 точки): ");
			for (Animatronic a : missing) sb.append(a.title).append(" ");
			src.sendFailure(Component.literal(sb.toString()));
		}
		return 1;
	}

	private static int stop(CommandSourceStack src) {
		NightManager.stop();
		src.sendSuccess(() -> Component.literal("Ночь остановлена."), true);
		return 1;
	}

	private static int debug(CommandSourceStack src) {
		boolean on = NightManager.toggleDebug();
		src.sendSuccess(() -> Component.literal("Отладка рулетки: " + (on ? "включена" : "выключена")), false);
		return 1;
	}

	private static int wand(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		p.getInventory().add(new ItemStack(ModRegistry.ROUTE_WAND));
		return 1;
	}

	private static int setAi(CommandContext<CommandSourceStack> c, int value) {
		Animatronic a = parse(c);
		if (a == null) return 0;
		FnafData.get(c.getSource().getServer()).setAi(a, value);
		c.getSource().sendSuccess(() -> Component.literal(a.title + ": интеллект " + value + " (шанс " + value + " из 20)"), true);
		return 1;
	}

	private static int select(CommandContext<CommandSourceStack> c, int route) throws CommandSyntaxException {
		Animatronic a = parse(c);
		if (a == null) return 0;
		int n = a == Animatronic.FREDDY ? route : 1;
		ServerPlayer p = c.getSource().getPlayerOrException();
		NightManager.select(p.getUUID(), new NightManager.Selection(a, n));
		c.getSource().sendSuccess(() -> Component.literal("Выбран: " + a.title
				+ (a == Animatronic.FREDDY ? ", маршрут " + n : "") + ". Теперь жезлом ставь точки."), false);
		return 1;
	}

	private static int clear(CommandContext<CommandSourceStack> c, int route) {
		Animatronic a = parse(c);
		if (a == null) return 0;
		FnafData data = FnafData.get(c.getSource().getServer());
		data.routeMutable(a.routeKey(route)).clear();
		c.getSource().sendSuccess(() -> Component.literal("Маршрут очищен: " + a.title), true);
		return 1;
	}

	private static int info(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		for (Animatronic a : Animatronic.values()) {
			StringBuilder sb = new StringBuilder(a.title + ": ИИ " + data.getAi(a) + ", интервал " + (a.intervalTicks / 20) + " с, точек: ");
			int max = a == Animatronic.FREDDY ? 9 : 1;
			boolean first = true;
			for (int n = 1; n <= max; n++) {
				int size = data.route(a.routeKey(n)).size();
				if (size == 0 && n > 1) continue;
				if (!first) sb.append(" / ");
				sb.append(size);
				first = false;
			}
			String line = sb.toString();
			src.sendSuccess(() -> Component.literal(line), false);
		}
		return 1;
	}
}
