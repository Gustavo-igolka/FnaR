package com.gustavo.fnaf;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.gustavo.fnaf.net.ActionPayload;
import com.gustavo.fnaf.net.GuardStatePayload;
import com.gustavo.fnaf.net.MaskStatePayload;
import com.gustavo.fnaf.net.CameraViewPayload;
import com.gustavo.fnaf.net.VentMapPayload;
import com.gustavo.fnaf.net.VentLurePlacePayload;
import com.gustavo.fnaf.net.VannyMaskPayload;
import com.gustavo.fnaf.net.FlappyPointPayload;
import com.gustavo.fnaf.net.MinigameEventPayload;
import com.gustavo.fnaf.net.MinigameUnlockPayload;
import com.gustavo.fnaf.net.SudokuBoardPayload;
import com.gustavo.fnaf.net.SudokuSubmitPayload;
import com.gustavo.fnaf.net.StoryShopActionPayload;

import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FnaR implements ModInitializer {
	public static final String MOD_ID = "fnar";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModRegistry.init();
		PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(VentLurePlacePayload.TYPE, VentLurePlacePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(FlappyPointPayload.TYPE, FlappyPointPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(MinigameEventPayload.TYPE, MinigameEventPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(GuardStatePayload.TYPE, GuardStatePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MaskStatePayload.TYPE, MaskStatePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CameraViewPayload.TYPE, CameraViewPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(VentMapPayload.TYPE, VentMapPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(VannyMaskPayload.TYPE, VannyMaskPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MinigameUnlockPayload.TYPE, MinigameUnlockPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SudokuBoardPayload.TYPE, SudokuBoardPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SudokuSubmitPayload.TYPE, SudokuSubmitPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(StoryShopActionPayload.TYPE, StoryShopActionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.gustavo.fnaf.net.StoryShopStatePayload.TYPE, com.gustavo.fnaf.net.StoryShopStatePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
				(payload, ctx) -> NightManager.handleAction(ctx.player(), payload.action()));
		ServerPlayNetworking.registerGlobalReceiver(VentLurePlacePayload.TYPE,
				(payload, ctx) -> NightManager.placeVentLure(ctx.player(), payload.cell()));
		ServerPlayNetworking.registerGlobalReceiver(FlappyPointPayload.TYPE,
				(payload, ctx) -> NightManager.rewardFlappyPoint(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(MinigameEventPayload.TYPE,
				(payload, ctx) -> NightManager.handleMinigameEvent(ctx.player(), payload.game(), payload.event()));
		ServerPlayNetworking.registerGlobalReceiver(SudokuSubmitPayload.TYPE,
				(payload, ctx) -> NightManager.handleSudokuSubmission(ctx.player(), payload.board()));
		ServerPlayNetworking.registerGlobalReceiver(StoryShopActionPayload.TYPE,
				(payload, ctx) -> StoryShopUiManager.handle(ctx.player(), payload.action(), payload.item()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> NightManager.onDisconnect(handler.player));
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> FnafCommands.register(dispatcher));
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (world.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
			return StoryShopWorldManager.useDoor(serverPlayer, hit.getBlockPos())
					? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(NightManager::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> NightManager.reset());

		LOGGER.info("FNAF mod loaded");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
