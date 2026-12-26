package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Persistent Story Mode progress.
 *
 * Permanent unlocks survive run resets. Run-scoped values are cleared when a
 * run ends, while the active run is saved with the world so a server restart
 * does not silently erase it.
 */
public final class StoryModeData extends SavedData {
	public enum Difficulty {
		EASY("easy", 30, 2, 1),
		NORMAL("normal", 40, 3, 2),
		HARD("hard", 45, 4, 3);

		public final String id;
		public final int startingGlobalCoins;
		public final int firstRoundQuota;
		public final int laterRoundQuota;

		Difficulty(String id, int startingGlobalCoins, int firstRoundQuota, int laterRoundQuota) {
			this.id = id;
			this.startingGlobalCoins = startingGlobalCoins;
			this.firstRoundQuota = firstRoundQuota;
			this.laterRoundQuota = laterRoundQuota;
		}

		public static Difficulty byId(String id) {
			for (Difficulty value : values()) {
				if (value.id.equalsIgnoreCase(id)) return value;
			}
			return null;
		}
	}

	public enum Stage {
		INACTIVE,
		GUARD_SELECTION,
		DIFFICULTY_SELECTION,
		SHOP,
		ANIMATRONIC_SELECTION,
		NIGHT,
		ENDING
	}

	private static final String DATA_NAME = "fnar_story_mode";

	private final Set<String> unlockedGuards = new LinkedHashSet<>();
	private final Set<String> unlockedMinigames = new LinkedHashSet<>(List.of("flappy", "pizza", "snake"));
	private final Set<String> seenAnimatronics = new LinkedHashSet<>();
	private final Set<String> activeAnimatronics = new LinkedHashSet<>();
	private final List<String> currentCandidates = new ArrayList<>();
	private final List<String> currentSelection = new ArrayList<>();
	private final List<String> shopOffers = new ArrayList<>();
	private final Set<String> ownedStoryUpgrades = new LinkedHashSet<>();
	private final List<String> storyItems = new ArrayList<>();
	private final List<String> localItemInventory = new ArrayList<>();
	private final List<Integer> localItemValues = new ArrayList<>();
	private final List<Integer> localItemTicks = new ArrayList<>();
	private final List<String> localItemPurchaseHistory = new ArrayList<>();
	private boolean dryShrubJarPurchased;
	private int purchasesThisVisit;
	private String selectedShop = "";
	private int shopRerolls;

	private boolean runActive;
	private boolean partyMode;
	private String guardId = "";
	private String difficultyId = "";
	private String stageId = Stage.INACTIVE.name();
	private int round;
	private double globalCoins;
	private int localCoins;
	private int lives = 3;

	public static final SavedData.Factory<StoryModeData> FACTORY =
			new SavedData.Factory<>(StoryModeData::new, StoryModeData::load, null);

	public static StoryModeData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
	}

	public StoryModeData() {
		// The three basic guards are available in every new world.
		unlockedGuards.add("mike_schmidt");
		unlockedGuards.add("jeremy_fitzgerald");
		unlockedGuards.add("fritz_smith");
	}

	public boolean isRunActive() { return runActive; }
	public boolean isPartyMode() { return partyMode; }
	public String getGuardId() { return guardId; }
	public boolean setGuardForNight(String id) {
		if (!runActive || getStage() != Stage.ANIMATRONIC_SELECTION || !unlockedGuards.contains(id)) return false;
		guardId = id;
		setDirty();
		return true;
	}
	public Difficulty getDifficulty() { return Difficulty.byId(difficultyId); }
	public Stage getStage() {
		try {
			return Stage.valueOf(stageId);
		} catch (IllegalArgumentException ex) {
			return Stage.INACTIVE;
		}
	}
	public int getRound() { return round; }
	public double getGlobalCoins() { return globalCoins; }
	public int getLocalCoins() { return localCoins; }
	public int getLives() { return lives; }
	public Set<String> getUnlockedGuards() { return Set.copyOf(unlockedGuards); }
	public Set<String> getUnlockedMinigames() { return Set.copyOf(unlockedMinigames); }
	public boolean isMinigameUnlocked(String id) { return unlockedMinigames.contains(id); }
	public boolean unlockMinigame(String id) { boolean changed = unlockedMinigames.add(id); if (changed) setDirty(); return changed; }
	public Set<String> getSeenAnimatronics() { return Set.copyOf(seenAnimatronics); }
	public Set<String> getActiveAnimatronics() { return Set.copyOf(activeAnimatronics); }
	public List<String> getCurrentCandidates() { return List.copyOf(currentCandidates); }
	public List<String> getCurrentSelection() { return List.copyOf(currentSelection); }
	public List<String> getShopOffers() { return List.copyOf(shopOffers); }
	public String getSelectedShop() { return selectedShop; }
	public int getShopRerolls() { return shopRerolls; }
	public Set<String> getOwnedStoryUpgrades() { return Set.copyOf(ownedStoryUpgrades); }
	public List<String> getStoryItems() { return List.copyOf(storyItems); }
	public int getPurchasesThisVisit() { return purchasesThisVisit; }
	public List<String> getLocalItemInventory() { return List.copyOf(localItemInventory); }
	public List<String> getLocalItemPurchaseHistory() { return List.copyOf(localItemPurchaseHistory); }
	public boolean hasPurchasedDryShrubJar() { return dryShrubJarPurchased; }
	public int getLocalItemPurchaseCount(String id) { return (int) localItemPurchaseHistory.stream().filter(id::equals).count(); }
	public int getLocalItemValue(int index) { return index >= 0 && index < localItemValues.size() ? localItemValues.get(index) : 0; }
	public void addLocalItem(String id) { localItemInventory.add(id); localItemValues.add(id.equals("golden_cupcake") ? 8 : 0); localItemTicks.add(0); localItemPurchaseHistory.add(id); setDirty(); }
	public void recordLocalItemPurchase(String id) { localItemPurchaseHistory.add(id); setDirty(); }
	public void tickLocalItems() {
		boolean changed = false;
		for (int i = 0; i < localItemInventory.size(); i++) {
			if (!localItemInventory.get(i).equals("golden_cupcake")) continue;
			int ticks = localItemTicks.get(i) + 1;
			if (ticks >= 60) { localItemValues.set(i, localItemValues.get(i) + 1); ticks = 0; }
			localItemTicks.set(i, ticks);
			changed = true;
		}
		if (changed) setDirty();
	}
	public void clearLocalItemInventory() { localItemInventory.clear(); localItemValues.clear(); localItemTicks.clear(); setDirty(); }
	public void removeLocalItem(int index) { if (index >= 0 && index < localItemInventory.size()) { localItemInventory.remove(index); if (index < localItemValues.size()) localItemValues.remove(index); if (index < localItemTicks.size()) localItemTicks.remove(index); setDirty(); } }
	public void markDryShrubJarPurchased() { dryShrubJarPurchased = true; setDirty(); }

	public boolean ownsStoryUpgrade(String id) { return ownedStoryUpgrades.contains(id); }
	public void addStoryUpgrade(String id) { if (ownedStoryUpgrades.add(id)) setDirty(); }
	public void replaceStoryUpgrade(String oldId, String newId) { ownedStoryUpgrades.remove(oldId); ownedStoryUpgrades.add(newId); setDirty(); }
	public void addStoryItem(String id) { storyItems.add(id); setDirty(); }
	public void countVisitPurchase() { purchasesThisVisit++; setDirty(); }

	public boolean isGuardUnlocked(String id) {
		return unlockedGuards.contains(id);
	}

	public void unlockGuard(String id) {
		if (id != null && !id.isBlank() && unlockedGuards.add(id)) setDirty();
	}

	/** Starts a fresh solo or party run after guard and difficulty have been chosen. */
	public void beginRun(String guard, Difficulty difficulty, boolean party) {
		if (guard == null || difficulty == null || !isGuardUnlocked(guard)) {
			throw new IllegalArgumentException("Guard must be unlocked and difficulty must be selected.");
		}
		clearRun();
		runActive = true;
		partyMode = party;
		guardId = guard;
		difficultyId = difficulty.id;
		stageId = Stage.SHOP.name();
		round = 1;
		globalCoins = difficulty.startingGlobalCoins;
		lives = party ? 1 : 3;
		setDirty();
	}

	public void setShopOffers(List<String> offers) {
		shopOffers.clear();
		if (offers != null) shopOffers.addAll(offers);
		selectedShop = "";
		setDirty();
	}

	public boolean chooseShop(String id) {
		if (id == null || !shopOffers.contains(id) || !selectedShop.isEmpty()) return false;
		selectedShop = id;
		setDirty();
		return true;
	}

	public void clearShopVisit() {
		shopOffers.clear();
		selectedShop = "";
		shopRerolls = 0;
		setDirty();
	}

	public int nextShopRerollCost() { return 2 * (shopRerolls + 1); }
	public void incrementShopRerolls() { shopRerolls++; setDirty(); }

	public void setStage(Stage stage) {
		stageId = stage == null ? Stage.INACTIVE.name() : stage.name();
		setDirty();
	}

	public void setRound(int value) {
		round = Math.max(1, Math.min(10, value));
		setDirty();
	}

	public void setGlobalCoins(double value) {
		globalCoins = Math.max(0, value);
		setDirty();
	}

	public void addGlobalCoins(double amount) {
		setGlobalCoins(globalCoins + amount);
	}

	public void setLocalCoins(int value) {
		int minimum = ownsStoryUpgrade("felix_loan_2") ? Integer.MIN_VALUE
				: ownsStoryUpgrade("felix_loan_1") ? -14
				: ownsStoryUpgrade("felix_loan") ? -8 : 0;
		localCoins = Math.max(minimum, value);
		setDirty();
	}

	public void addLocalCoins(int amount) {
		setLocalCoins(localCoins + amount);
	}

	public void setLives(int value) {
		lives = Math.max(0, Math.min(partyMode ? 1 : 3, value));
		setDirty();
	}

	public void setCandidates(List<String> candidates) {
		currentCandidates.clear();
		if (candidates != null) currentCandidates.addAll(candidates);
		currentSelection.clear();
		stageId = Stage.ANIMATRONIC_SELECTION.name();
		setDirty();
	}

	public boolean selectCandidate(String id) {
		if (id == null || !currentCandidates.contains(id) || currentSelection.contains(id)) return false;
		currentSelection.add(id);
		setDirty();
		return true;
	}

	public boolean deselectCandidate(String id) {
		if (id == null || !currentSelection.remove(id)) return false;
		setDirty();
		return true;
	}

	public void completeAnimatronicSelection() {
		for (String id : currentSelection) {
			activeAnimatronics.add(id);
			seenAnimatronics.add(id);
		}
		currentCandidates.clear();
		currentSelection.clear();
		stageId = Stage.NIGHT.name();
		setDirty();
	}

	public void markNightComplete() {
		localCoins = 0;
		localItemInventory.clear();
		localItemValues.clear();
		localItemTicks.clear();
		localItemPurchaseHistory.clear();
		if (round >= 10) {
			stageId = Stage.ENDING.name();
		} else {
			round++;
			stageId = Stage.SHOP.name();
		}
		setDirty();
	}

	/** Ends a run without touching permanent unlocks or seen-character history. */
	public void endRun() {
		clearRun();
		setDirty();
	}

	private void clearRun() {
		runActive = false;
		partyMode = false;
		guardId = "";
		difficultyId = "";
		stageId = Stage.INACTIVE.name();
		round = 0;
		globalCoins = 0;
		localCoins = 0;
		lives = 3;
		activeAnimatronics.clear();
		seenAnimatronics.clear();
		currentCandidates.clear();
		currentSelection.clear();
		ownedStoryUpgrades.clear();
		storyItems.clear();
		localItemInventory.clear();
		localItemValues.clear();
		localItemTicks.clear();
		localItemPurchaseHistory.clear();
		purchasesThisVisit = 0;
		shopOffers.clear();
		selectedShop = "";
		shopRerolls = 0;
	}

	@Override
	public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		tag.putBoolean("runActive", runActive);
		tag.putBoolean("partyMode", partyMode);
		tag.putString("guardId", guardId);
		tag.putString("difficultyId", difficultyId);
		tag.putString("stageId", stageId);
		tag.putInt("round", round);
		tag.putDouble("globalCoins", globalCoins);
		tag.putInt("localCoins", localCoins);
		tag.putInt("lives", lives);
		tag.putString("selectedShop", selectedShop);
		tag.putInt("shopRerolls", shopRerolls);
		writeStrings(tag, "shopOffers", shopOffers);
		writeStrings(tag, "ownedStoryUpgrades", ownedStoryUpgrades);
		writeStrings(tag, "storyItems", storyItems);
		writeStrings(tag, "localItemInventory", localItemInventory);
		ListTag itemTicks = new ListTag();
		for (int value : localItemTicks) itemTicks.add(net.minecraft.nbt.IntTag.valueOf(value));
		tag.put("localItemTicks", itemTicks);
		ListTag itemValues = new ListTag();
		for (int value : localItemValues) itemValues.add(net.minecraft.nbt.IntTag.valueOf(value));
		tag.put("localItemValues", itemValues);
		writeStrings(tag, "localItemPurchaseHistory", localItemPurchaseHistory);
		tag.putBoolean("dryShrubJarPurchased", dryShrubJarPurchased);
		tag.putInt("purchasesThisVisit", purchasesThisVisit);
		writeStrings(tag, "unlockedGuards", unlockedGuards);
		writeStrings(tag, "unlockedMinigames", unlockedMinigames);
		writeStrings(tag, "seenAnimatronics", seenAnimatronics);
		writeStrings(tag, "activeAnimatronics", activeAnimatronics);
		writeStrings(tag, "currentCandidates", currentCandidates);
		writeStrings(tag, "currentSelection", currentSelection);
		return tag;
	}

	private static void writeStrings(CompoundTag tag, String key, Iterable<String> values) {
		ListTag list = new ListTag();
		for (String value : values) list.add(net.minecraft.nbt.StringTag.valueOf(value));
		tag.put(key, list);
	}

	private static void readStrings(CompoundTag tag, String key, java.util.Collection<String> target) {
		ListTag list = tag.getList(key, Tag.TAG_STRING);
		for (int i = 0; i < list.size(); i++) target.add(list.getString(i));
	}

	public static StoryModeData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		StoryModeData data = new StoryModeData();
		data.runActive = tag.getBoolean("runActive");
		data.partyMode = tag.getBoolean("partyMode");
		data.guardId = tag.getString("guardId");
		data.difficultyId = tag.getString("difficultyId");
		data.stageId = tag.getString("stageId");
		data.round = Math.max(0, Math.min(10, tag.getInt("round")));
		data.globalCoins = Math.max(0.0, tag.contains("globalCoins", Tag.TAG_DOUBLE) ? tag.getDouble("globalCoins") : tag.getInt("globalCoins"));
		
		data.lives = Math.max(0, Math.min(data.partyMode ? 1 : 3, tag.getInt("lives")));
		data.selectedShop = tag.getString("selectedShop");
		data.shopRerolls = Math.max(0, tag.getInt("shopRerolls"));
		readStrings(tag, "shopOffers", data.shopOffers);
		readStrings(tag, "ownedStoryUpgrades", data.ownedStoryUpgrades);
		data.setLocalCoins(tag.getInt("localCoins"));
		readStrings(tag, "storyItems", data.storyItems);
		readStrings(tag, "localItemInventory", data.localItemInventory);
		ListTag itemValues = tag.getList("localItemValues", Tag.TAG_INT);
		for (int i = 0; i < itemValues.size(); i++) data.localItemValues.add(Math.max(0, itemValues.getInt(i)));
		while (data.localItemValues.size() < data.localItemInventory.size()) {
			int i = data.localItemValues.size();
			data.localItemValues.add(data.localItemInventory.get(i).equals("golden_cupcake") ? 8 : 0);
		}
		while (data.localItemValues.size() > data.localItemInventory.size()) data.localItemValues.remove(data.localItemValues.size() - 1);
		ListTag itemTicks = tag.getList("localItemTicks", Tag.TAG_INT);
		for (int i = 0; i < itemTicks.size(); i++) data.localItemTicks.add(Math.max(0, Math.min(59, itemTicks.getInt(i))));
		while (data.localItemTicks.size() < data.localItemInventory.size()) data.localItemTicks.add(0);
		while (data.localItemTicks.size() > data.localItemInventory.size()) data.localItemTicks.remove(data.localItemTicks.size() - 1);
		readStrings(tag, "localItemPurchaseHistory", data.localItemPurchaseHistory);
		data.dryShrubJarPurchased = tag.getBoolean("dryShrubJarPurchased");
		data.purchasesThisVisit = Math.max(0, tag.getInt("purchasesThisVisit"));
		readStrings(tag, "unlockedGuards", data.unlockedGuards);
		readStrings(tag, "unlockedMinigames", data.unlockedMinigames);
		readStrings(tag, "seenAnimatronics", data.seenAnimatronics);
		readStrings(tag, "activeAnimatronics", data.activeAnimatronics);
		readStrings(tag, "currentCandidates", data.currentCandidates);
		readStrings(tag, "currentSelection", data.currentSelection);
		return data;
	}
}
