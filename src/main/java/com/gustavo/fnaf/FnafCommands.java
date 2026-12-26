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
			SharedSuggestionProvider.suggest(List.of("bonnie", "chica", "freddy", "foxy", "golden_freddy", "endo_01"), builder);

	private FnafCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		d.register(Commands.literal("fnaf")
				.requires(s -> s.hasPermission(2))
				.then(Commands.literal("start").executes(c -> start(c.getSource())))
				.then(Commands.literal("stop").executes(c -> stop(c.getSource())))
				.then(Commands.literal("info").executes(c -> info(c.getSource())))
				.then(Commands.literal("story")
						.then(Commands.literal("begin")
								.then(Commands.argument("guard", StringArgumentType.word())
										.then(Commands.argument("difficulty", StringArgumentType.word())
											.executes(c -> storyBegin(c.getSource(), StringArgumentType.getString(c, "guard"), StringArgumentType.getString(c, "difficulty"))))))
						.then(Commands.literal("locations")
								.then(Commands.literal("hub").executes(c -> storySetHub(c.getSource())))
								.then(Commands.literal("guard-post").executes(c -> storySetGuardPost(c.getSource())))
								.then(Commands.literal("door").then(Commands.argument("slot", IntegerArgumentType.integer(1, 3))
										.executes(c -> storySetDoor(c.getSource(), IntegerArgumentType.getInteger(c, "slot")))))
								.then(Commands.literal("room").then(Commands.argument("vendor", StringArgumentType.word())
										.then(Commands.argument("point", StringArgumentType.word())
												.executes(c -> storySetVendorPoint(c.getSource(),
														StringArgumentType.getString(c, "vendor"),
														StringArgumentType.getString(c, "point"))))))
								.then(Commands.literal("info").executes(c -> storyLocationInfo(c.getSource()))))
						.then(Commands.literal("status").executes(c -> storyStatus(c.getSource())))
						.then(Commands.literal("shops").executes(c -> storyShops(c.getSource())))
						.then(Commands.literal("shop-ui").executes(c -> storyShopUi(c.getSource())))
						.then(Commands.literal("selection-ui").executes(c -> storySelectionUi(c.getSource())))
						.then(Commands.literal("shop")
								.then(Commands.argument("vendor", StringArgumentType.word())
										.executes(c -> storyChooseShop(c.getSource(), StringArgumentType.getString(c, "vendor")))))
						.then(Commands.literal("reroll").executes(c -> storyReroll(c.getSource())))
						.then(Commands.literal("leave-shop").executes(c -> storyLeaveShop(c.getSource())))
						.then(Commands.literal("catalog").executes(c -> storyShopCatalog(c.getSource())))
						.then(Commands.literal("buy")
								.then(Commands.argument("item", StringArgumentType.word())
										.executes(c -> storyShopBuy(c.getSource(), StringArgumentType.getString(c, "item")))))
						.then(Commands.literal("tablet")
								.then(Commands.literal("catalog").executes(c -> storyTabletCatalog(c.getSource())))
								.then(Commands.literal("inventory").executes(c -> storyTabletInventory(c.getSource())))
								.then(Commands.literal("use")
										.then(Commands.argument("slot", IntegerArgumentType.integer(1, 10))
												.executes(c -> storyTabletUse(c, null))
												.then(Commands.argument("target", StringArgumentType.word())
														.executes(c -> storyTabletUse(c, StringArgumentType.getString(c, "target"))))))
								.then(Commands.literal("buy")
										.then(Commands.argument("item", StringArgumentType.word())
												.executes(c -> storyTabletBuy(c.getSource(), StringArgumentType.getString(c, "item"))))))
						.then(Commands.literal("offer").executes(c -> storyOffer(c.getSource())))
						.then(Commands.literal("choose")
								.then(Commands.argument("animatronic", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("bonnie", "chica", "freddy", "foxy", "golden_freddy", "endo_01"), builder))
										.executes(c -> storyChoose(c.getSource(), StringArgumentType.getString(c, "animatronic")))))
						.then(Commands.literal("confirm").executes(c -> storyConfirm(c.getSource())))
						.then(Commands.literal("night").executes(c -> storyNight(c.getSource())))
						.then(Commands.literal("abort").executes(c -> storyAbort(c.getSource()))))
				.then(Commands.literal("toy-freddy")
						.then(Commands.literal("set").executes(c -> setToyFreddyArcade(c.getSource())))
						.then(Commands.literal("ai").then(Commands.argument("value", IntegerArgumentType.integer(1, 20))
								.executes(c -> setToyFreddyAi(c.getSource(), IntegerArgumentType.getInteger(c, "value")))))
						.then(Commands.literal("clear").executes(c -> clearToyFreddyArcade(c.getSource())))
						.then(Commands.literal("info").executes(c -> toyFreddyArcadeInfo(c.getSource()))))
				.then(Commands.literal("debug").executes(c -> debug(c.getSource())))
				.then(Commands.literal("wand").executes(c -> wand(c.getSource())))
				.then(Commands.literal("camera")
						.then(Commands.literal("add").executes(c -> addCamera(c.getSource())))
						.then(Commands.literal("clear").executes(c -> clearCameras(c.getSource())))
						.then(Commands.literal("list").executes(c -> listCameras(c.getSource()))))
				.then(Commands.literal("window")
						.then(Commands.literal("set").executes(c -> setWindow(c.getSource())))
						.then(Commands.literal("clear").executes(c -> clearWindow(c.getSource())))
						.then(Commands.literal("info").executes(c -> windowInfo(c.getSource()))))
				.then(Commands.literal("vent")
						.then(Commands.literal("left")
								.then(Commands.literal("set").executes(c -> setVentExit(c.getSource(), true)))
								.then(Commands.literal("clear").executes(c -> clearVentExit(c.getSource(), true))))
						.then(Commands.literal("right")
								.then(Commands.literal("set").executes(c -> setVentExit(c.getSource(), false)))
								.then(Commands.literal("clear").executes(c -> clearVentExit(c.getSource(), false))))
						.then(Commands.literal("info").executes(c -> ventExitInfo(c.getSource()))))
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
								.then(Commands.argument("value", IntegerArgumentType.integer(0, 20))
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

	private static int storyBegin(CommandSourceStack src, String guard, String difficulty) throws CommandSyntaxException {
		StoryModeData data = StoryModeData.get(src.getServer());
		StoryModeData.Difficulty selectedDifficulty = StoryModeData.Difficulty.byId(difficulty);
		if (selectedDifficulty == null) {
			src.sendFailure(Component.literal("Сложность: easy, normal или hard."));
			return 0;
		}
		if (!data.isGuardUnlocked(guard)) {
			src.sendFailure(Component.literal("Охранник не разблокирован или неизвестен: " + guard));
			return 0;
		}
		if (data.isRunActive()) {
			src.sendFailure(Component.literal("Уже есть активный забег. Используй /fnaf story abort, чтобы сбросить его."));
			return 0;
		}
		try {
			StoryShopWorldManager.validateHub(FnafData.get(src.getServer()));
			ServerPlayer player = src.getPlayerOrException();
			data.beginRun(guard, selectedDifficulty, false);
			List<String> offers = StoryShopManager.generateOffers(src.getServer());
			StoryShopWorldManager.sendToHub(player);
			src.sendSuccess(() -> Component.literal("Story Mode начат. Перед тобой три двери: "
					+ String.join(", ", offers) + ". ПКМ по двери, чтобы войти к продавцу."), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}


	private static int storySetGuardPost(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		StoryShopWorldManager.setGuardPost(player);
		BlockPos point = FnafData.get(src.getServer()).storyGuardPost;
		src.sendSuccess(() -> Component.literal("Пост охраны Story Mode установлен: "
				+ point.getX() + " " + point.getY() + " " + point.getZ()), true);
		return 1;
	}

	private static int storySetHub(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		StoryShopWorldManager.setHub(player);
		src.sendSuccess(() -> Component.literal("Хаб Story Mode установлен на текущей позиции."), true);
		return 1;
	}

	private static int storySetDoor(CommandSourceStack src, int slot) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		try {
			StoryShopWorldManager.setDoor(player, slot);
			src.sendSuccess(() -> Component.literal("Дверь Story Mode №" + slot + " привязана к блоку, на который ты смотришь."), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storySetVendorPoint(CommandSourceStack src, String vendor, String point) throws CommandSyntaxException {
		if (!List.of("rockstar_freddy", "rockstar_bonnie", "rockstar_chica", "rockstar_foxy",
				"spring_bonnie", "fredbear", "nightmare", "fazent", "glitchtrap", "candy_cadet", "el_chip").contains(vendor)) {
			src.sendFailure(Component.literal("Неизвестный продавец: " + vendor));
			return 0;
		}
		if (!point.equals("entry") && !point.equals("exit")) {
			src.sendFailure(Component.literal("Точка должна быть entry или exit."));
			return 0;
		}
		ServerPlayer player = src.getPlayerOrException();
		StoryShopWorldManager.setVendorPoint(player, vendor, point.equals("entry"));
		src.sendSuccess(() -> Component.literal("Точка " + point + " комнаты " + vendor + " сохранена."), true);
		return 1;
	}

	private static int storyLocationInfo(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		src.sendSuccess(() -> Component.literal(StoryShopWorldManager.info(player)), false);
		return 1;
	}

	private static int storySelectionUi(CommandSourceStack src) throws CommandSyntaxException {
		try {
			StoryShopUiManager.openCandidateSelection(src.getPlayerOrException());
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyShopUi(CommandSourceStack src) throws CommandSyntaxException {
		try {
			StoryShopUiManager.open(src.getPlayerOrException());
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyShops(CommandSourceStack src) throws CommandSyntaxException {
		try {
			ServerPlayer player = src.getPlayerOrException();
			StoryShopWorldManager.validateHub(FnafData.get(src.getServer()));
			if (!StoryModeData.get(src.getServer()).getSelectedShop().isEmpty())
				throw new IllegalStateException("Ты уже находишься в выбранном магазине. Сначала выйди из него.");
			List<String> currentOffers = StoryModeData.get(src.getServer()).getShopOffers();
			List<String> offers = currentOffers.isEmpty()
					? StoryShopManager.generateOffers(src.getServer()) : currentOffers;
			StoryShopWorldManager.sendToHub(player);
			src.sendSuccess(() -> Component.literal("Три двери открыты для продавцов: " + String.join(", ", offers)
					+ ". ПКМ по одной из настроенных дверей, чтобы войти."), false);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyChooseShop(CommandSourceStack src, String vendor) throws CommandSyntaxException {
		try {
			ServerPlayer player = src.getPlayerOrException();
			StoryShopManager.choose(src.getServer(), vendor);
			StoryShopUiManager.open(player);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyReroll(CommandSourceStack src) {
		try {
			int cost = StoryShopManager.reroll(src.getServer());
			List<String> offers = StoryShopManager.generateOffers(src.getServer());
			src.sendSuccess(() -> Component.literal("Обновление стоило " + cost + " ЛМ. Новые продавцы: "
					+ String.join(", ", offers)), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyLeaveShop(CommandSourceStack src) throws CommandSyntaxException {
		try {
			StoryShopWorldManager.leaveShop(src.getPlayerOrException());
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}


	private static int storyShopCatalog(CommandSourceStack src) {
		try {
			for (String line : StoryShopManager.catalog(src.getServer())) {
				src.sendSuccess(() -> Component.literal(line), false);
			}
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyShopBuy(CommandSourceStack src, String item) {
		try {
			double cost = StoryShopManager.buy(src.getServer(), item);
			src.sendSuccess(() -> Component.literal("Покупка совершена за "
					+ String.format(java.util.Locale.ROOT, "%.1f", cost) + " ГМ."), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyTabletInventory(CommandSourceStack src) {
		try {
			for (String line : StoryLocalShopManager.inventory(src.getServer())) {
				src.sendSuccess(() -> Component.literal(line), false);
			}
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyTabletUse(CommandContext<CommandSourceStack> context, String target) throws CommandSyntaxException {
		try {
			ServerPlayer player = context.getSource().getPlayerOrException();
			int slot = IntegerArgumentType.getInteger(context, "slot");
			String result = StoryLocalShopManager.use(context.getSource().getServer(), player, slot, target);
			context.getSource().sendSuccess(() -> Component.literal(result), true);
			return 1;
		} catch (IllegalStateException ex) {
			context.getSource().sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyTabletCatalog(CommandSourceStack src) {
		try {
			for (String line : StoryLocalShopManager.catalog(src.getServer())) {
				src.sendSuccess(() -> Component.literal(line), false);
			}
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyTabletBuy(CommandSourceStack src, String item) {
		try {
			int cost = StoryLocalShopManager.buy(src.getServer(), item);
			src.sendSuccess(() -> Component.literal("Товар куплен за " + cost + " ЛМ."), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyStatus(CommandSourceStack src) {
		StoryModeData data = StoryModeData.get(src.getServer());
		if (!data.isRunActive()) {
			src.sendSuccess(() -> Component.literal("Активного забега Story Mode нет."), false);
			return 1;
		}
		String line = "Story Mode | охранник: " + data.getGuardId() + " | сложность: "
				+ data.getDifficulty().id + " | раунд: " + data.getRound() + " | этап: "
				+ data.getStage() + " | ГМ: " + String.format(java.util.Locale.ROOT, "%.1f", data.getGlobalCoins()) + " | ЛМ: " + data.getLocalCoins()
				+ " | жизни: " + data.getLives() + " | квота: " + StoryModeManager.requiredQuota(data)
				+ " | выбрано: " + data.getCurrentSelection().size();
		src.sendSuccess(() -> Component.literal(line), false);
		return 1;
	}

	private static int storyOffer(CommandSourceStack src) {
		try {
			List<Animatronic> candidates = StoryModeManager.generateCandidates(src.getServer());
			String names = String.join(", ", candidates.stream().map(a -> a.id).toList());
			src.sendSuccess(() -> Component.literal("Кандидаты: " + names
					+ ". Выбери " + StoryModeManager.requiredQuota(StoryModeData.get(src.getServer()))
					+ " персонажей командами /fnaf story choose <id>."), false);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyChoose(CommandSourceStack src, String id) {
		if (Animatronic.byId(id) == null) {
			src.sendFailure(Component.literal("Неизвестный аниматроник: " + id));
			return 0;
		}
		if (!StoryModeManager.selectCandidate(src.getServer(), id)) {
			src.sendFailure(Component.literal("Нельзя выбрать этого персонажа: проверь этап, список кандидатов и лимит квоты."));
			return 0;
		}
		src.sendSuccess(() -> Component.literal("Выбран " + id + ". " + StoryModeData.get(src.getServer()).getCurrentSelection().size()
				+ "/" + StoryModeManager.requiredQuota(StoryModeData.get(src.getServer()))), false);
		return 1;
	}

	private static int storyConfirm(CommandSourceStack src) {
		try {
			StoryModeManager.completeCandidateSelection(src.getServer());
			src.sendSuccess(() -> Component.literal("Состав раунда подтверждён: "
					+ String.join(", ", StoryModeData.get(src.getServer()).getActiveAnimatronics())
					+ ". Запусти /fnaf story night, находясь в точке поста охраны."), true);
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyNight(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		try {
			List<Animatronic> missing = StoryModeManager.startNight(player, player.blockPosition());
			if (!missing.isEmpty()) {
				String names = String.join(", ", missing.stream().map(a -> a.id).toList());
				player.sendSystemMessage(Component.literal("Ночь запущена, но не найдены маршруты: " + names));
			}
			player.sendSystemMessage(Component.literal("Ночь Story Mode началась."));
			return 1;
		} catch (IllegalStateException ex) {
			src.sendFailure(Component.literal(ex.getMessage()));
			return 0;
		}
	}

	private static int storyAbort(CommandSourceStack src) {
		StoryModeData data = StoryModeData.get(src.getServer());
		if (!data.isRunActive()) {
			src.sendFailure(Component.literal("Активного забега нет."));
			return 0;
		}
		if (NightManager.isRunning()) NightManager.stop();
		data.endRun();
		src.sendSuccess(() -> Component.literal("Забег Story Mode сброшен."), true);
		return 1;
	}

	private static int setToyFreddyArcade(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer player = src.getPlayerOrException();
		FnafData data = FnafData.get(src.getServer());
		data.toyFreddyArcade = player.blockPosition().immutable();
		data.setDirty();
		BlockPos point = data.toyFreddyArcade;
		src.sendSuccess(() -> Component.literal("Точка игрового автомата Toy Freddy установлена: "
				+ point.getX() + " " + point.getY() + " " + point.getZ()), true);
		return 1;
	}

	private static int setToyFreddyAi(CommandSourceStack src, int value) {
		FnafData data = FnafData.get(src.getServer());
		data.toyFreddyAi = value;
		data.setDirty();
		src.sendSuccess(() -> Component.literal("ИИ Toy Freddy установлен: " + value
				+ ". Срок остановки: " + (value == 0 ? "отключён" : "за " + value + " с до 6 AM") + "."), true);
		return 1;
	}

	private static int clearToyFreddyArcade(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		boolean existed = data.toyFreddyArcade != null;
		data.toyFreddyArcade = null;
		data.setDirty();
		src.sendSuccess(() -> Component.literal(existed ? "Точка игрового автомата Toy Freddy удалена."
				: "Точка игрового автомата Toy Freddy не была задана."), true);
		return existed ? 1 : 0;
	}

	private static int toyFreddyArcadeInfo(CommandSourceStack src) {
		BlockPos point = FnafData.get(src.getServer()).toyFreddyArcade;
		if (point == null) {
			src.sendFailure(Component.literal("Точка игрового автомата Toy Freddy не задана. Встань рядом с автоматом и используй /fnaf toy-freddy set."));
			return 0;
		}
		FnafData data = FnafData.get(src.getServer());
		src.sendSuccess(() -> Component.literal("Точка игрового автомата Toy Freddy: "
				+ point.getX() + " " + point.getY() + " " + point.getZ() + " | ИИ: " + data.toyFreddyAi
				+ " | дедлайн: " + data.toyFreddyAi + " с до 6 AM"), false);
		return 1;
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


	private static int setVentExit(CommandSourceStack src, boolean left) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		BlockPos pos = p.blockPosition().immutable();
		if (!p.level().isEmptyBlock(pos)) {
			src.sendFailure(Component.literal("Выход вентиляции должен находиться в пустом блоке. Встань в блок воздуха и повтори команду."));
			return 0;
		}
		FnafData data = FnafData.get(src.getServer());
		BlockPos otherExit = left ? data.rightVentExit : data.leftVentExit;
		if (pos.equals(otherExit)) {
			src.sendFailure(Component.literal("Левый и правый выходы должны находиться в разных блоках."));
			return 0;
		}
		if (left) data.leftVentExit = pos;
		else data.rightVentExit = pos;
		data.setDirty();
		src.sendSuccess(() -> Component.literal((left ? "Левый" : "Правый") + " выход вентиляции установлен: "
				+ pos.getX() + " " + pos.getY() + " " + pos.getZ()), true);
		return 1;
	}

	private static int clearVentExit(CommandSourceStack src, boolean left) {
		FnafData data = FnafData.get(src.getServer());
		BlockPos old = left ? data.leftVentExit : data.rightVentExit;
		if (left) data.leftVentExit = null;
		else data.rightVentExit = null;
		data.setDirty();
		src.sendSuccess(() -> Component.literal(old == null
				? "Этот выход вентиляции не был задан."
				: (left ? "Левый" : "Правый") + " выход вентиляции удалён."), true);
		return old == null ? 0 : 1;
	}

	private static int ventExitInfo(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		String left = data.leftVentExit == null ? "не задан" : data.leftVentExit.getX() + " " + data.leftVentExit.getY() + " " + data.leftVentExit.getZ();
		String right = data.rightVentExit == null ? "не задан" : data.rightVentExit.getX() + " " + data.rightVentExit.getY() + " " + data.rightVentExit.getZ();
		src.sendSuccess(() -> Component.literal("Левый выход: " + left + " | Правый выход: " + right), false);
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
			c.getSource().sendFailure(Component.literal("Неизвестный аниматроник. Есть: bonnie, chica, freddy, foxy, golden_freddy, endo_01"));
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
		c.getSource().sendSuccess(() -> Component.literal(a.title + ": интеллект " + value + (a.chanceDenominator > 0 ? " (шанс " + value + "/" + a.chanceDenominator + ")" : " (шанс " + value + " из 20)")), true);
		return 1;
	}

	private static int select(CommandContext<CommandSourceStack> c, int route) throws CommandSyntaxException {
		Animatronic a = parse(c);
		if (a == null) return 0;
		if (a.encounterBased) {
			c.getSource().sendFailure(Component.literal(a.title + " не использует маршрут."));
			return 0;
		}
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
		if (a.encounterBased) {
			c.getSource().sendFailure(Component.literal(a.title + " не использует маршрут."));
			return 0;
		}
		FnafData data = FnafData.get(c.getSource().getServer());
		data.routeMutable(a.routeKey(route)).clear();
		c.getSource().sendSuccess(() -> Component.literal("Маршрут очищен: " + a.title), true);
		return 1;
	}

	private static int info(CommandSourceStack src) {
		FnafData data = FnafData.get(src.getServer());
		for (Animatronic a : Animatronic.values()) {
			if (a.encounterBased) {
				String line = a.title + ": ИИ " + data.getAi(a) + ", шанс AI/" + a.chanceDenominator + ", специальная встреча";
				src.sendSuccess(() -> Component.literal(line), false);
				continue;
			}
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
