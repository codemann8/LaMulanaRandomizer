package lmr.randomizer.randomization;

import lmr.randomizer.DataFromFile;
import lmr.randomizer.FileUtils;
import lmr.randomizer.HolidaySettings;
import lmr.randomizer.Settings;
import lmr.randomizer.Translations;
import lmr.randomizer.node.AccessChecker;
import lmr.randomizer.node.CustomItemPlacement;
import lmr.randomizer.rcd.object.DropType;
import lmr.randomizer.util.ItemConstants;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.*;

/**
 * Created by thezerothcat on 7/10/2017.
 */
public class ItemRandomizer {
    public static final List<String> ALL_SUBWEAPONS = Arrays.asList("Shuriken", "Rolling Shuriken", "Earth Spear", "Flare Gun", "Bomb", "Chakram", "Caltrops", "Pistol");

    private Map<String, String> mapOfItemLocationToItem = new HashMap<>(); // The map we're trying to build.
    private Map<String, Short> mapOfItemLocationToItemGraphicInventoryArg = new HashMap<>();
    private DropType subweaponPotContents = DropType.SHURIKEN_AMMO;

    private List<String> unplacedItems; // Items that haven't been placed yet.

    private List<String> unassignedNonShopItemLocations;

    private ShopRandomizer shopRandomizer;
    private AccessChecker accessChecker;

    // Rebuilt for each guaranteed fill. candidateLocations asks this on every item.
    private Set<String> chestOnlyItems = Collections.emptySet();
    private Set<String> chestOnlyLocations = Collections.emptySet();

    public ItemRandomizer() {
        unplacedItems = new ArrayList<>(DataFromFile.getAllPlaceableItems());
        if(!"Whip".equals(Settings.getCurrentStartingWeapon())) {
            unplacedItems.add("Whip");
            unplacedItems.remove(Settings.getCurrentStartingWeapon());
        }
        if (Settings.isAlternateMotherAnkh()) {
            unplacedItems.add("Ankh Jewel (Extra)");
        }

        unassignedNonShopItemLocations = new ArrayList<>(DataFromFile.getNonShopItemLocations());
    }

    public ItemRandomizer(ItemRandomizer itemRandomizer) {
        unplacedItems = new ArrayList<>(itemRandomizer.unplacedItems);
        unassignedNonShopItemLocations = new ArrayList<>(itemRandomizer.unassignedNonShopItemLocations);
        mapOfItemLocationToItem = new HashMap<>(itemRandomizer.mapOfItemLocationToItem);
    }

    public int getTotalShopItems() {
        return unplacedItems.size() - unassignedNonShopItemLocations.size();
    }

    public String getItem(String location) {
        return mapOfItemLocationToItem.get(location);
    }

    public void removeItemFromUnplacedItems(String originalShopItem) {
        unplacedItems.remove(originalShopItem);
    }

    public void placeNonRandomizedItems() {
        for(String item : DataFromFile.getNonRandomizedItems()) {
            if(!Settings.getStartingItemsIncludingCustom().contains(item)) {
                mapOfItemLocationToItem.put(item, item);
                unassignedNonShopItemLocations.remove(item);
                unplacedItems.remove(item);
            }
        }

        for(CustomItemPlacement customItemPlacement : DataFromFile.getCustomPlacementData().getCustomItemPlacements()) {
            String customLocation = customItemPlacement.getLocation();
            if(customLocation != null && !customLocation.startsWith("Shop ")) {
                mapOfItemLocationToItem.put(customLocation, customItemPlacement.getContents());
                unassignedNonShopItemLocations.remove(customLocation);
                if("Unlit Lamp of Time".equals(customItemPlacement.getContents())) {
                    unplacedItems.remove("Lamp of Time");
                }
                else {
                    unplacedItems.remove(customItemPlacement.getContents());
                }
            }
        }
    }

    public boolean placeNoRequirementItems(List<String> items, Random random) {
        if(DataFromFile.getCustomPlacementData().isCustomOnlyMode()) {
            return true;
        }

        List<String> initialUnassignedNonShopLocations = new ArrayList<>(DataFromFile.getInitialNonShopItemLocations());
        initialUnassignedNonShopLocations.removeAll(Settings.getCurrentCursedChests());
        initialUnassignedNonShopLocations.removeAll(mapOfItemLocationToItem.keySet());

        List<String> initialUnassignedShopItemLocations = shopRandomizer.getInitialUnassignedShopItemLocations();
        int locationIndexIndex;

        List<String> itemsToPlace = new ArrayList<>(items);
        itemsToPlace.removeAll(mapOfItemLocationToItem.values());
        itemsToPlace.removeAll(shopRandomizer.getPlacedShopItems());
        items.removeAll(Settings.getStartingItemsIncludingCustom());

        int size = itemsToPlace.size();
        for(int i = 0; i < size; i++) {
            String item = getRandomItem(itemsToPlace, random);
            int availableLocations = initialUnassignedNonShopLocations.size() + initialUnassignedShopItemLocations.size();
            List<Integer> availableLocationIndices = buildIndices(availableLocations);

            while(true) {
                if(availableLocationIndices.size() == 0) {
                    return false;
                }
                locationIndexIndex = random.nextInt(availableLocationIndices.size());
                int locationIndex = availableLocationIndices.get(locationIndexIndex);
                if(locationIndex < initialUnassignedNonShopLocations.size()) {
                    // todo: check for exceptions
                    String location = initialUnassignedNonShopLocations.get(locationIndex);
                    if(accessChecker.validRequirements(item, location)) {
                        mapOfItemLocationToItem.put(location, item);
                        itemsToPlace.remove(item);
                        initialUnassignedNonShopLocations.remove(location);
                        unassignedNonShopItemLocations.remove(location);
                        unplacedItems.remove(item);
                        break;
                    }
                    else {
                        availableLocationIndices.remove(locationIndexIndex);
                    }
                }
                else {
                    if(shopRandomizer.placeRequiredItem(item, initialUnassignedShopItemLocations, locationIndex - initialUnassignedNonShopLocations.size())) {
                        itemsToPlace.remove(item);
                        unplacedItems.remove(item);
                        break;
                    }
                    else {
                        availableLocationIndices.remove(locationIndexIndex);
                    }
                }
            }
        }
        return true;
    }

    public boolean placeForbiddenTreasureItem(Random random) {
        if(!mapOfItemLocationToItem.containsKey("Provocative Bathing Suit")) {
            List<String> possibleItems = DataFromFile.getHTItems(unplacedItems);
            String item = possibleItems.get(random.nextInt(possibleItems.size()));
            mapOfItemLocationToItem.put("Provocative Bathing Suit", item);
            unplacedItems.remove(item);
            unassignedNonShopItemLocations.remove("Provocative Bathing Suit");
        }
        return true;
    }

    public boolean placeChestOnlyItems(Random random) {
        List<String> chestOnlyItems = getUnplacedChestOnlyItems();
        if(chestOnlyItems.isEmpty()) {
            return true;
        }

        int locationIndexIndex;

        List<String> possibleLocations = getPossibleChestOnlyItemLocations();
        int size = chestOnlyItems.size();
        for(int i = 0; i < size; i++) {
            String item = getRandomItem(chestOnlyItems, random);
            int availableLocations = possibleLocations.size();
            List<Integer> availableLocationIndices = buildIndices(availableLocations);

            while(true) {
                if(availableLocationIndices.isEmpty()) {
                    return false;
                }
                locationIndexIndex = random.nextInt(availableLocationIndices.size());
                int locationIndex = availableLocationIndices.get(locationIndexIndex);
                String location = possibleLocations.get(locationIndex);
                if(accessChecker.validRequirements(item, location)) {
                    mapOfItemLocationToItem.put(location, item);
                    chestOnlyItems.remove(item);
                    possibleLocations.remove(location);
                    unassignedNonShopItemLocations.remove(location);
                    unplacedItems.remove(item);
                    break;
                }
                else {
                    availableLocationIndices.remove(locationIndexIndex);
                }
            }
        }
        return true;
    }

    private List<String> getUnplacedChestOnlyItems() {
        List<String> items = new ArrayList<>();
        if(Settings.isRandomizeTrapItems()) {
            items.add(DataFromFile.GRAVEYARD_TRAP_CHEST_NAME);
        }
        if(HolidaySettings.isHalloween2021Mode()) {
            items.add("Map (Surface)");
            items.add("Map (Gate of Guidance)");
            items.add("Map (Mausoleum of the Giants)");
            items.add("Map (Temple of the Sun)");
            items.add("Map (Spring in the Sky)");
            items.add("Map (Inferno Cavern)");
            items.add("Map (Chamber of Extinction)");
            items.add("Map (Twin Labyrinths)");
            items.add("Map (Endless Corridor)");
            items.add("Map (Shrine of the Mother)");
            items.add("Map (Gate of Illusion)");
            items.add("Map (Graveyard of the Giants)");
            items.add("Map (Temple of Moonlight)");
            items.add("Map (Tower of the Goddess)");
            items.add("Map (Tower of Ruin)");
            items.add("Map (Chamber of Birth)");
            items.add("Map (Dimensional Corridor)");
        }
        items.removeAll(mapOfItemLocationToItem.values());
        return items;
    }

    private List<String> getPossibleChestOnlyItemLocations() {
        List<String> chests = new ArrayList<>(DataFromFile.ITEM_CHEST_LOCATIONS);
        if(Settings.isRandomizeCoinChests()) {
            chests.addAll(DataFromFile.getAllCoinChests());
        }
        if(Settings.isRandomizeTrapItems()) {
            chests.add(DataFromFile.GRAVEYARD_TRAP_CHEST_NAME);
            chests.add(DataFromFile.EXPLODING_CHEST_NAME);
        }
        if(Settings.isRandomizeEscapeChest()) {
            chests.add(DataFromFile.ESCAPE_CHEST_NAME);
        }
        chests.removeAll(mapOfItemLocationToItem.keySet());
        return chests;
    }

    private String getRandomItem(List<String> items, Random random) {
        return items.get(random.nextInt(items.size()));
    }

    public boolean placeAllItems(Random random) {
        if(!DataFromFile.getCustomPlacementData().isCustomOnlyMode()) {
            while(!unplacedItems.isEmpty()) {
                int availableLocations = unassignedNonShopItemLocations.size() + shopRandomizer.getUnassignedShopItemLocations().size();
                if(!placeItem(getRandomItem(unplacedItems, random), availableLocations, random)) {
                    return false;
                }
            }
        }

        shopRandomizer.updateNeburShop();
        return true;
    }

    /**
     * Assumed fill, in the same sense as LTTP fill_restrictive. Every other
     * unplaced progression item counts as already owned. The item being placed
     * does not. It goes in a random spot the walk can reach without it, so it
     * cannot sit behind itself. Ankh jewels use that rule: the walk stops when
     * it cannot pay for a boss, which keeps a jewel out of a chest that needed
     * that jewel. The Bronze Mirror and the four seals are progression items,
     * because doors and seal walls open from them. Junk fills only spots that
     * walk could already reach. A spot the walk did not reach is a lock-out,
     * so the attempt stops instead of hiding an item there.
     */
    public boolean placeItemsAssumed(Random random, List<String> startingNodes, Collection<String> initiallyAccessible, int attempt) {
        if(DataFromFile.getCustomPlacementData().isCustomOnlyMode()) {
            shopRandomizer.updateNeburShop();
            return true;
        }
        chestOnlyItems = new HashSet<>(getUnplacedChestOnlyItems());
        chestOnlyLocations = new HashSet<>(getPossibleChestOnlyItemLocations());

        Set<String> heldBack = new HashSet<>(initiallyAccessible);
        heldBack.removeAll(Settings.getStartingItemsIncludingCustom());
        heldBack.retainAll(unplacedItems);

        List<String> countItems = new ArrayList<>();
        List<String> progressionItems = new ArrayList<>();
        List<String> junkItems = new ArrayList<>();
        List<String> heldItems = new ArrayList<>();
        for(String item : unplacedItems) {
            if(heldBack.contains(item)) {
                heldItems.add(item);
            }
            else if(item.startsWith("Coin:") || item.startsWith("Trap:") || isJunk(item)) {
                junkItems.add(item);
            }
            else if(isCountGate(item)) {
                countItems.add(item);
            }
            else {
                progressionItems.add(item);
            }
        }
        Collections.shuffle(heldItems, random);
        Collections.shuffle(junkItems, random);

        // Sphere 0 is computed before any randomized item is placed. A later
        // walk would collect items already sitting in those chests and let a
        // requested starting item land deeper in the ruins.
        if(!placeHeldInSphereZero(heldItems, random, startingNodes, attempt)) {
            return false;
        }
        // Sphere 0 items are already in their chests. Later walks clone the
        // starting-node state and pick up anything placed into a spot that
        // snapshot had already reached.
        accessChecker.preparePlacementBase(startingNodes);

        // Jewels and orbs are shuffled in with everything else. Keeping them
        // at the front of this list placed them last, because placement pops
        // from the end, and then several jewels left the assumed set together.
        List<String> logicItems = new ArrayList<>(countItems);
        logicItems.addAll(progressionItems);
        Collections.shuffle(logicItems, random);
        if(!placeByAssumingOthers(logicItems, random, startingNodes, attempt)) {
            return false;
        }

        // Junk does not open chests or shops. Every spot still open has to be
        // reachable with the progression that was just placed.
        Set<String> reachableJunk = reachableSlots(accessChecker.exploreAssuming(startingNodes, Collections.<String>emptyList()));
        if(!openSpotsAreReachable(reachableJunk, attempt)) {
            return false;
        }

        if(!fillNamedSlot(DataFromFile.ESCAPE_CHEST_NAME, junkItems, random, attempt)) {
            return false;
        }
        for(String scan : DataFromFile.SNAPSHOTS_SCAN_LOCATIONS) {
            if(!fillNamedSlot(scan, junkItems, random, attempt)) {
                return false;
            }
        }
        if(!fillNamedSlot("Shop 2 Alt (Surface) Item 1", junkItems, random, attempt)) {
            return false;
        }

        Map<String, Integer> legalCount = new HashMap<>();
        for(String item : junkItems) {
            legalCount.put(item, candidateLocations(item, reachableJunk).size());
        }
        // Shuffle already randomized ties. The sort is stable, so equal counts stay in that order.
        // Fewest reachable legal spots first, so a trap is not left without a chest.
        junkItems.sort(Comparator.comparingInt(legalCount::get));
        if(!placeJunkLayer(junkItems, random, reachableJunk, startingNodes, attempt, "junk")) {
            return false;
        }
        if(!unplacedItems.isEmpty()) {
            FileUtils.logFlush("Attempt " + attempt + ": guaranteed fill finished with unplaced items " + unplacedItems);
            return false;
        }

        shopRandomizer.updateNeburShop();
        FileUtils.logFlush("Attempt " + attempt + ": guaranteed fill placed every item. Checking the seed.");
        return true;
    }

    private boolean isCountGate(String item) {
        return item.contains("Ankh Jewel") || item.contains("Sacred Orb (");
    }

    /**
     * Places progression items one at a time. The other unplaced progression
     * items are assumed owned. A spot counts only when the walk reaches it
     * without the item being placed. Items the player asked to find at the
     * start are already in Sphere 0, so the walk collects them from there.
     */
    private boolean placeByAssumingOthers(List<String> items, Random random, List<String> startingNodes, int attempt) {
        List<String> remaining = new ArrayList<>(items);
        int placedCount = 0;
        int total = items.size();
        while(!remaining.isEmpty()) {
            int index = remaining.size() - 1;
            String item = remaining.get(index);
            List<String> assumed = assumedExcept(remaining, index);
            AccessChecker.AssumedReach reached = accessChecker.exploreAssuming(startingNodes, assumed);
            Set<String> reachable = reachableSlots(reached);
            List<String> candidates = candidateLocations(item, reachable);
            if(candidates.isEmpty()) {
                logCouldNotPlace(attempt, "logic item " + (placedCount + 1) + " of " + total, item, reachable, reached);
                FileUtils.log("  Items still waiting: " + remaining);
                FileUtils.flush();
                return false;
            }
            placeAt(item, candidates.get(random.nextInt(candidates.size())));
            remaining.remove(index);
            placedCount++;
        }
        return true;
    }

    private List<String> assumedExcept(List<String> remaining, int skip) {
        List<String> assumed = new ArrayList<>(remaining.size());
        for(int i = 0; i < remaining.size(); i++) {
            if(i != skip && grantsAccessWhenFound(remaining.get(i))) {
                assumed.add(remaining.get(i));
            }
        }
        return assumed;
    }

    /**
     * Items the player asked to find with nothing else. The sphere is the
     * locations reachable before any randomized item has been placed, and
     * every one of these items uses that same set.
     */
    private boolean placeHeldInSphereZero(List<String> heldItems, Random random, List<String> startingNodes, int attempt) {
        if(heldItems.isEmpty()) {
            return true;
        }
        AccessChecker.AssumedReach reached = accessChecker.exploreAssuming(startingNodes, Collections.<String>emptyList());
        Set<String> sphere = reachableSlots(reached);
        Set<String> used = new HashSet<>();
        int index = 0;
        for(String item : heldItems) {
            index++;
            List<String> candidates = new ArrayList<>();
            for(String location : candidateLocations(item, sphere)) {
                if(!used.contains(location)) {
                    candidates.add(location);
                }
            }
            if(candidates.isEmpty()) {
                logCouldNotPlace(attempt, "initially accessible item " + index + " of " + heldItems.size(),
                        item, sphere, reached);
                return false;
            }
            String location = candidates.get(random.nextInt(candidates.size()));
            placeAt(item, location);
            used.add(location);
        }
        return true;
    }


    /**
     * True when collecting the item never opens a location and the win condition
     * does not ask for it. Removed items count, because this seed does not give
     * them to the player. Ankh jewels and sacred orbs count as real items even
     * though the graph stores the running total instead of the individual name.
     */
    public boolean isJunk(String item) {
        if(item == null) {
            return false;
        }
        if(item.startsWith("Coin:") || item.startsWith("Trap:")) {
            return true;
        }
        if(!grantsAccessWhenFound(item)) {
            return true;
        }
        if(item.contains("Ankh Jewel") || item.contains("Sacred Orb (")) {
            return false;
        }
        if(DataFromFile.getWinRequirements().contains(item)) {
            return false;
        }
        if(opensDoorsOrSeals(item)) {
            return false;
        }
        // Cursed chests add Mulana Talisman to the live requirement map only.
        // The static lists never name it, so a list-only test treats it as junk
        // and no progression item can be placed in a cursed chest.
        List<String> cursedChests = Settings.getCurrentCursedChests();
        if("Mulana Talisman".equals(item) && cursedChests != null && !cursedChests.isEmpty()) {
            return false;
        }
        Set<String> requirements = DataFromFile.getMapOfRequirementsToNodeNameObject().keySet();
        return !requirements.contains(item);
    }

    /**
     * Backside doors open when the walk sees the Bronze Mirror, and seal walls
     * open when it sees a seal. Those names are not stored on the static
     * requirement lists. AccessChecker.computeAccessibleNodes handles them
     * itself, so a list-only junk test would leave them in an unreached chest.
     */
    private boolean opensDoorsOrSeals(String item) {
        return "Bronze Mirror".equals(item)
                || "Origin Seal".equals(item)
                || "Birth Seal".equals(item)
                || "Life Seal".equals(item)
                || "Death Seal".equals(item);
    }

    /**
     * Junk cannot open a chest or a shop. If any spot is still empty and the
     * walk did not reach it, the player can never enter it.
     */
    private boolean openSpotsAreReachable(Set<String> reachable, int attempt) {
        List<String> locked = new ArrayList<>();
        for(String location : unassignedNonShopItemLocations) {
            if(!reachable.contains(location)) {
                locked.add(location);
            }
        }
        for(String location : shopRandomizer.getUnassignedShopItemLocations()) {
            if(!reachable.contains(location)) {
                locked.add(location);
            }
        }
        if(locked.isEmpty()) {
            return true;
        }
        FileUtils.logFlush("Attempt " + attempt + ": " + locked.size() + " locations are locked after progression. First: " + locked.get(0));
        if(locked.size() > 1) {
            int sample = Math.min(locked.size(), 8);
            FileUtils.log("  Also locked: " + locked.subList(1, sample));
        }
        return false;
    }

    /**
     * A slot that accepts only some of the leftover items. Filled before the
     * general junk pass so a coin cannot take the last chest a trap can use,
     * and so the escape chest still has a legal item when the rest of the
     * junk is placed.
     */
    private boolean fillNamedSlot(String location, List<String> junkItems, Random random, int attempt) {
        boolean open = unassignedNonShopItemLocations.contains(location)
                || shopRandomizer.getUnassignedShopItemLocations().contains(location);
        if(!open) {
            return true;
        }
        List<String> fits = new ArrayList<>();
        for(String item : junkItems) {
            if(accessChecker.validRequirements(item, location)) {
                fits.add(item);
            }
        }
        if(fits.isEmpty()) {
            FileUtils.logFlush("Attempt " + attempt + ": no leftover item can go in " + location + ".");
            return false;
        }
        String item = fits.get(random.nextInt(fits.size()));
        placeAt(item, location);
        junkItems.remove(item);
        return true;
    }

    /**
     * Puts junk into spots the walk reached. {@code prefer} is that set.
     * There is no second pass over spots the walk did not reach.
     */
    private boolean placeJunkLayer(List<String> items, Random random, Set<String> prefer, List<String> startingNodes,
                                   int attempt, String layer) {
        int index = 0;
        for(String item : items) {
            index++;
            if(!placeOneJunk(item, random, prefer, startingNodes, attempt, layer + " " + index + " of " + items.size())) {
                return false;
            }
        }
        return true;
    }

    private boolean placeOneJunk(String item, Random random, Set<String> prefer, List<String> startingNodes,
                                 int attempt, String phase) {
        List<String> candidates = candidateLocations(item, prefer);
        if(candidates.isEmpty()) {
            AccessChecker.AssumedReach reached = accessChecker.exploreAssuming(startingNodes, Collections.<String>emptyList());
            logCouldNotPlace(attempt, phase, item, reachableSlots(reached), reached);
            return false;
        }
        placeAt(item, candidates.get(random.nextInt(candidates.size())));
        return true;
    }

    private void logCouldNotPlace(int attempt, String phase, String item, Set<String> reachable, AccessChecker.AssumedReach reached) {
        int legal = 0;
        int legalUnreached = 0;
        int illegal = 0;
        List<String> unreachedSample = new ArrayList<>();
        List<String> illegalSample = new ArrayList<>();
        List<String> openSpots = new ArrayList<>(unassignedNonShopItemLocations);
        openSpots.addAll(shopRandomizer.getUnassignedShopItemLocations());
        for(String location : openSpots) {
            if(accessChecker.validRequirements(item, location)) {
                legal++;
                if(!reachable.contains(location)) {
                    legalUnreached++;
                    if(unreachedSample.size() < 8) {
                        unreachedSample.add(location);
                    }
                }
            }
            else {
                illegal++;
                if(illegalSample.size() < 8) {
                    illegalSample.add(location);
                }
            }
        }
        FileUtils.logFlush("Attempt " + attempt + ": assumed fill could not place " + item + " during " + phase + ".");
        FileUtils.log("  Open non-shop spots: " + unassignedNonShopItemLocations.size()
                + ". Open shop slots: " + shopRandomizer.getUnassignedShopItemLocations().size()
                + ". Spots this item is allowed in: " + legal
                + ", of which the search did not reach: " + legalUnreached + ".");
        if(!unreachedSample.isEmpty()) {
            FileUtils.log("  Allowed but not reached: " + unreachedSample);
        }
        if(legal == 0 && !illegalSample.isEmpty()) {
            FileUtils.log("  Sample of open spots that reject this item: " + illegalSample);
        }
        FileUtils.log("  Search reached " + reached.emptyItemLocations.size() + " empty item locations and shops " + reached.shops + ".");
        FileUtils.log("  Ankh jewels accessible " + reached.accessibleJewels + ", collected " + reached.collectedJewels
                + ", bosses still waiting " + reached.bossesWaiting
                + ", search stopped on a jewel lock: " + reached.jewelLock + ".");
        FileUtils.flush();
    }

    private boolean grantsAccessWhenFound(String item) {
        if(item.startsWith("Coin:") || item.startsWith("Trap:")) {
            return false;
        }
        if("Whip".equals(item) && !"Whip".equals(Settings.getCurrentStartingWeapon())) {
            return false;
        }
        if(Settings.getCurrentRemovedItems().contains(item) || Settings.getRemovedItems().contains(item)) {
            return false;
        }
        return !isRemovedMap(item);
    }

    private Set<String> reachableSlots(AccessChecker.AssumedReach reach) {
        Set<String> slots = new HashSet<>(reach.emptyItemLocations);
        for(String slot : shopRandomizer.getUnassignedShopItemLocations()) {
            int end = slot.indexOf(')');
            if(end >= 0 && reach.shops.contains(slot.substring(0, end + 1))) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private List<String> candidateLocations(String item, Set<String> allowed) {
        List<String> candidates = new ArrayList<>();
        boolean chestOnly = chestOnlyItems.contains(item);
        for(String location : unassignedNonShopItemLocations) {
            if(allowed != null && !allowed.contains(location)) {
                continue;
            }
            if(chestOnly && !chestOnlyLocations.contains(location)) {
                continue;
            }
            if(accessChecker.validRequirements(item, location)) {
                candidates.add(location);
            }
        }
        if(!chestOnly) {
            for(String location : shopRandomizer.getUnassignedShopItemLocations()) {
                if(allowed != null && !allowed.contains(location)) {
                    continue;
                }
                if(accessChecker.validRequirements(item, location)) {
                    candidates.add(location);
                }
            }
        }
        return candidates;
    }

    private void placeAt(String item, String location) {
        if(location.contains(" Item ")) {
            shopRandomizer.placeItemAt(item, location);
        }
        else {
            mapOfItemLocationToItem.put(location, item);
            unassignedNonShopItemLocations.remove(location);
        }
        unplacedItems.remove(item);
        chestOnlyItems.remove(item);
        chestOnlyLocations.remove(location);
    }

    public void placeSubweaponPotContents(Random random) {
        List<String> availableSubweapons = new ArrayList<>(ItemRandomizer.ALL_SUBWEAPONS);
        availableSubweapons.removeAll(Settings.getRemovedItems());
        availableSubweapons.removeAll(Settings.getCurrentRemovedItems());
        subweaponPotContents = getPotContents(availableSubweapons.isEmpty() ? null : availableSubweapons.get(random.nextInt(availableSubweapons.size())));
    }

    private DropType getPotContents(String weapon) {
        if(weapon == null) {
            return DropType.WEIGHTS;
        }
        else if("Shuriken".equals(weapon)) {
            return DropType.SHURIKEN_AMMO;
        }
        else if("Rolling Shuriken".equals(weapon)) {
            return DropType.ROLLING_SHURIKEN_AMMO;
        }
        else if("Earth Spear".equals(weapon)) {
            return DropType.EARTH_SPEAR_AMMO;
        }
        else if("Flare Gun".equals(weapon)) {
            return DropType.FLARE_GUN_AMMO;
        }
        else if("Bomb".equals(weapon)) {
            return DropType.BOMB_AMMO;
        }
        else if("Chakram".equals(weapon)) {
            return DropType.CHAKRAM_AMMO;
        }
        else if("Caltrops".equals(weapon)) {
            return DropType.CALTROPS_AMMO;
        }
        else if("Pistol".equals(weapon)) {
            return DropType.PISTOL_AMMO;
        }
        return DropType.WEIGHTS;
    }

    private boolean placeItem(String item, int availableLocations, Random random) {
        List<Integer> availableLocationIndices = buildIndices(availableLocations);
        int locationIndexIndex;

        while(true) {
            if(availableLocationIndices.size() == 0) {
                return false;
            }
            locationIndexIndex = random.nextInt(availableLocationIndices.size());
            int locationIndex = availableLocationIndices.get(locationIndexIndex);
            if(locationIndex < unassignedNonShopItemLocations.size()) {
                String location = unassignedNonShopItemLocations.get(locationIndex);
                if (accessChecker.validRequirements(item, location)) {
                    mapOfItemLocationToItem.put(location, item);
                    unassignedNonShopItemLocations.remove(location);
                    unplacedItems.remove(item);
                    return true;
                }
                else {
                    availableLocationIndices.remove(locationIndexIndex);
                }
            }
            else {
                if(shopRandomizer.placeItem(item, locationIndex - unassignedNonShopItemLocations .size())) {
                    unplacedItems.remove(item);
                    return true;
                }
                else {
                    availableLocationIndices.remove(locationIndexIndex);
                }
            }
        }
    }

    private List<Integer> buildIndices(int size) {
        List<Integer> indices = new ArrayList<>(size);
        for(int i = 0; i < size; i++) {
            indices.add(i);
        }
        return indices;
    }

    public void outputLocations(BufferedWriter writer, int attemptNumber) throws IOException {
        writer.write(Translations.getText("section.items"));
        writer.newLine();

        Comparator<String> itemNameComparator = new Comparator<String>() {
            @Override
            public int compare(String itemName1, String itemName2) {
                if(itemName1.startsWith("Coin:") && itemName2.startsWith("Coin:")) {
                    int coinCount1 = DataFromFile.getMapOfItemToUsefulIdentifyingRcdData().get(itemName1).getInventoryArg();
                    int coinCount2 = DataFromFile.getMapOfItemToUsefulIdentifyingRcdData().get(itemName2).getInventoryArg();
                    return Integer.compare(coinCount1, coinCount2);
                }
                String translatedItem1 = Translations.getItemText(Settings.getUpdatedContents(itemName1), false);
                String translatedItem2 = Translations.getItemText(Settings.getUpdatedContents(itemName2), false);
                return translatedItem1.compareToIgnoreCase(translatedItem2);
            }
        };

        writer.write(Translations.getItemText(Settings.getCurrentStartingWeapon(), false) + ": starting weapon");
        writer.newLine();

        List<String> sortedStartingItems = new ArrayList<>(Settings.getStartingItemsIncludingCustom());
        Collections.sort(sortedStartingItems, itemNameComparator);

        for(String itemName : sortedStartingItems) {
            writer.write(Translations.getItemText(itemName, false) + ": starting item");
            writer.newLine();
        }
        writer.newLine();

        Map<String, String> mapOfItemToLocation = buildReverseMap(mapOfItemLocationToItem);
        List<String> itemNames = new ArrayList<>(mapOfItemToLocation.keySet());
        Collections.sort(itemNames, itemNameComparator);

        String newContents;
        for (String itemName : itemNames) {
            boolean isRemoved = Settings.getCurrentRemovedItems().contains(itemName)
                    || Settings.getRemovedItems().contains(itemName)
                    || Settings.getStartingItemsIncludingCustom().contains(itemName);
            String location = mapOfItemToLocation.get(itemName);
            newContents = Settings.getUpdatedContents(itemName);
            itemName = Translations.getItemText(Settings.getUpdatedContents(itemName), isRemoved);
            location = Translations.getLocationText(location, isCursedChestLocation(location, newContents));
            writer.write(itemName + ": " + location);
            writer.newLine();
        }
    }

    private Map<String, String> buildReverseMap(Map<String, String> originalMap) {
        Map<String, String> reverseMap = new HashMap<>();
        for(String key : originalMap.keySet()) {
            reverseMap.put(originalMap.get(key), key);
        }
        return reverseMap;
    }

    public void setShopRandomizer(ShopRandomizer shopRandomizer) {
        this.shopRandomizer = shopRandomizer;
    }

    public void setAccessChecker(AccessChecker accessChecker) {
        this.accessChecker = accessChecker;
    }

    public Set<String> getItemLocations() {
        Set<String> itemLocations = new HashSet<>(mapOfItemLocationToItem.keySet());
        itemLocations.add("Mobile Super X2"); // Not a traditional item, but it needs to be shuffled with rcd.
        if(!Settings.isRandomizeTrapItems()) {
            itemLocations.removeAll(DataFromFile.TRAP_ITEMS);
        }
        return itemLocations;
    }

    public DropType getSubweaponPotContents() {
        return subweaponPotContents;
    }

    public String getNewContents(String itemLocation) {
        if("Mobile Super X2".equals(itemLocation)) {
            return shopRandomizer.getShopItems(ShopRandomizer.MSX_SHOP_NAME).get(0);
        }
        return Settings.getUpdatedContents(mapOfItemLocationToItem.get(itemLocation));
    }

    public Short getGraphic(String itemLocation) {
        return mapOfItemLocationToItemGraphicInventoryArg.get(itemLocation);
    }

    public void assignRandomGraphics(int availableFlags, Random random) {
        if(availableFlags < 1) {
            return;
        }
        assignCustomGraphics();
        availableFlags -= getTotalRemovedItems();
        availableFlags -= mapOfItemLocationToItemGraphicInventoryArg.size();
        if(availableFlags < 1) {
            return;
        }

        String newContents;
        for(String itemLocation : getShuffledItemLocations(random)) {
            if(isLocationRelatedToBlock(itemLocation)) {
                continue;
            }
            if(isSnapshotsScan(itemLocation)) {
                continue;
            }
            if(isItemGraphicCustom(itemLocation)) {
                continue;
            }
            if("Maternity Statue".equals(itemLocation)) {
                continue;
            }
            newContents = Settings.getUpdatedContents(mapOfItemLocationToItem.get(itemLocation));
            if(isRemovedItem(newContents)) {
                continue;
            }
            if(isCoinChest(newContents)) {
                continue;
            }
            if(isTrapItem(newContents) && !isExplodingChest(newContents)) {
                if(DataFromFile.FLOATING_ITEM_LOCATIONS.contains(itemLocation)) {
                    mapOfItemLocationToItemGraphicInventoryArg.put(itemLocation, getRandomItemGraphic(random));
                }
                continue;
            }
            if(Settings.isRandomizeGraphics() && random.nextBoolean()) {
                mapOfItemLocationToItemGraphicInventoryArg.put(itemLocation, getRandomItemGraphic(random));
                availableFlags -= 1;
            }
            if(availableFlags < 1) {
                return;
            }
        }
    }

    private List<String> getShuffledItemLocations(Random random) {
        // Randomize the order in which locations are assigned, to avoid bias for which items
        // will be fake if item graphics are randomized
        List<String> itemLocations = new ArrayList<>(mapOfItemLocationToItem.keySet());
        itemLocations.removeAll(mapOfItemLocationToItemGraphicInventoryArg.keySet());
        List<String> shuffledLocations = new ArrayList<>(itemLocations.size());
        String location;
        while(!itemLocations.isEmpty()) {
            location = itemLocations.get(random.nextInt(itemLocations.size()));
            shuffledLocations.add(location);
            itemLocations.remove(location);
        }
        return shuffledLocations;
    }

    private static short getRandomItemGraphic(Random random) {
        int itemGraphicListSize = DataFromFile.RANDOM_ITEM_GRAPHICS.size();
        if(Settings.isRandomizeForbiddenTreasure()) {
            itemGraphicListSize += 1;
        }
        int itemArgIndex = random.nextInt(itemGraphicListSize);
        if(itemArgIndex == DataFromFile.RANDOM_ITEM_GRAPHICS.size()) {
            return ItemConstants.PROVOCATIVE_BATHING_SUIT;
        }
        return DataFromFile.RANDOM_ITEM_GRAPHICS.get(itemArgIndex).shortValue();
    }


    private boolean isLocationRelatedToBlock(String itemLocation) {
        return DataFromFile.LOCATIONS_RELATED_TO_BLOCKS.contains(itemLocation);
    }

    private boolean isSnapshotsScan(String itemLocation) {
        return DataFromFile.SNAPSHOTS_SCAN_LOCATIONS.contains(itemLocation);
    }

    private boolean isItemGraphicCustom(String itemLocation) {
        return mapOfItemLocationToItemGraphicInventoryArg.containsKey(itemLocation);
    }

    public boolean isRemovedItem(String newContents) {
        return isRemovedMap(newContents)
                || Settings.getCurrentRemovedItems().contains(newContents)
                || Settings.getRemovedItems().contains(newContents)
                || Settings.getStartingItemsIncludingCustom().contains(newContents);
    }

    private boolean isRemovedMap(String newContents) {
        return Settings.isReplaceMapsWithWeights() && newContents.startsWith("Map (") && !newContents.equals("Map (Shrine of the Mother)");
    }

    public boolean isCoinChest(String newContents) {
        return newContents.startsWith("Coin:");
    }

    public boolean isTrapItem(String newContents) {
        return Settings.isRandomizeTrapItems() && newContents.startsWith("Trap:");
    }

    public boolean isExplodingChest(String newContents) {
        return  newContents.equals(DataFromFile.EXPLODING_CHEST_NAME);
    }

    public boolean isChestLocation(String itemLocation) {
        return DataFromFile.ITEM_CHEST_LOCATIONS.contains(itemLocation) || itemLocation.startsWith("Coin:")
                || DataFromFile.GRAVEYARD_TRAP_CHEST_NAME.equals(itemLocation) || DataFromFile.EXPLODING_CHEST_NAME.equals(itemLocation);
    }

    public boolean isCursedChestLocation(String itemLocation, String itemContents) {
        if(HolidaySettings.isHalloween2021Mode()) {
            return isChestLocation(itemLocation)
                    && !"Shell Horn".equals(itemLocation)
                    && !"Birth Seal".equals(itemLocation)
                    && !"Feather".equals(itemLocation)
                    && !"Sacred Orb (Surface)".equals(itemLocation)
                    && !"Coin: Surface (Waterfall)".equals(itemLocation)
                    && !"Coin: Surface (Seal)".equals(itemLocation)
                    && !"Coin: Surface (Ruin Path)".equals(itemLocation)
                    && !itemContents.startsWith("Coin:")
                    && !itemContents.startsWith("Trap:")
                    && !itemContents.startsWith("Map (")
                    && !"Mulana Talisman".equals(itemContents);
        }
        return Settings.getCurrentCursedChests().contains(itemLocation);
    }

    private void assignCustomGraphics() {
        for(CustomItemPlacement customItemPlacement : DataFromFile.getCustomPlacementData().getCustomItemPlacements()) {
            if(customItemPlacement.getItemGraphic() != null) {
                mapOfItemLocationToItemGraphicInventoryArg.put(customItemPlacement.getLocation(),
                        DataFromFile.getMapOfItemToUsefulIdentifyingRcdData().get(customItemPlacement.getItemGraphic()).getInventoryArg());
            }
        }
    }

    private int getTotalRemovedItems() {
        int totalRemovedItems = 0;
        for(String itemLocation : mapOfItemLocationToItem.keySet()) {
            if(isRemovedItem(Settings.getUpdatedContents(mapOfItemLocationToItem.get(itemLocation)))) {
                totalRemovedItems += 1;
            }
        }
        return totalRemovedItems;
    }

    public String findNameOfNodeContainingItem(String itemToLookFor) {
        if(!mapOfItemLocationToItem.containsValue(itemToLookFor)) {
            return shopRandomizer.findNameOfShopNodeContainingItem(itemToLookFor);
        }
        for(Map.Entry<String, String> itemLocationAndContents : mapOfItemLocationToItem.entrySet()) {
            if(itemLocationAndContents.getValue().equals(itemToLookFor)) {
                return itemLocationAndContents.getKey();
            }
        }
        return null;
    }
}
