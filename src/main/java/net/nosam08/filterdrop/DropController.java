package net.nosam08.filterdrop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.nosam08.filterdrop.config.DuplicateToolMode;
import net.nosam08.filterdrop.config.FilterDropConfig;
import net.nosam08.filterdrop.config.FilterMode;

/** Tracks ground pickups and drops items from the player's inventory after configured delays. */
public final class DropController {
    private static final long PICKUP_WINDOW_NANOS = 500_000_000L;

    private static final class Pickup {
        final ItemStack stack;
        final long detectedAt = System.nanoTime();
        int remaining;

        Pickup(ItemStack stack, int amount) {
            this.stack = stack.copyWithCount(1);
            this.remaining = amount;
        }
    }

    private static final class SlotState {
        ItemStack stack = ItemStack.EMPTY;
        int pickedUp;
        boolean mergedPickup;
        int queuedCount;
        long queuedAt;
        int manualQueuedCount;
        long manualQueuedAt;
    }

    private final FilterMatcher matcher = new FilterMatcher();
    private final ItemDelays itemDelays = new ItemDelays();
    private final AmountLimits amountLimits = new AmountLimits();
    private final SlotState[] slots = new SlotState[InventoryMenu.SHIELD_SLOT + 1];
    private final List<Pickup> recentPickups = new ArrayList<>();
    private LocalPlayer trackedPlayer;
    private long lastDropNanos;

    public void filterInventory(Minecraft client) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        if (!prepareManualQueue(client)) {
            return;
        }

        FilterMode mode = selectFilter(cfg);
        long now = System.nanoTime();
        int[] limitCounts = limitDropCounts(cfg, true);
        for (int id = InventoryMenu.INV_SLOT_START; id < InventoryMenu.USE_ROW_SLOT_END; id++) {
            SlotState state = slots[id];
            int count = limitCounts[id] >= 0 ? limitCounts[id]
                : matcher.shouldDrop(state.stack, mode) ? state.stack.getCount() : 0;
            queueManualDrop(state, count, now);
        }
    }

    /**
     * Queues every inventory and hotbar stack that duplicates another item the player carries,
     * using the duplicate rules. The offhand, armor, then hotbar copies are kept before storage.
     */
    public void dropDuplicates(Minecraft client) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        if (!prepareManualQueue(client)) {
            return;
        }

        List<Integer> order = new ArrayList<>();
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            order.add(id);
        }
        order.sort(Comparator.comparingInt(DropController::retentionOrder));

        long now = System.nanoTime();
        int[] limitCounts = limitDropCounts(cfg, true);
        List<ItemStack> kept = new ArrayList<>();
        for (int id : order) {
            ItemStack stack = slots[id].stack;
            if (stack.isEmpty()) {
                continue;
            }
            // An amount limit rule replaces the duplicate rules for its items.
            DuplicateToolMode mode = limitCounts[id] >= 0 ? DuplicateToolMode.OFF : DuplicateTools.modeFor(stack, cfg);
            boolean droppable = id >= InventoryMenu.INV_SLOT_START && id < InventoryMenu.USE_ROW_SLOT_END;
            if (droppable && mode != DuplicateToolMode.OFF
                && kept.stream().anyMatch(other -> DuplicateTools.isDuplicate(stack, other, mode, cfg))) {
                queueManualDrop(slots[id], stack.getCount(), now);
            } else {
                kept.add(stack);
            }
        }
    }

    private boolean prepareManualQueue(Minecraft client) {
        LocalPlayer player = client.player;
        if (client.gameMode == null || client.level == null || player == null || !canTrack(player)
            || player.containerMenu != player.inventoryMenu || !canThrowFromInventory(player)) {
            return false;
        }
        ensureSnapshot(player);
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            updateSlot(id, player.inventoryMenu.getSlot(id).getItem());
        }
        return true;
    }

    private static void queueManualDrop(SlotState state, int count, long now) {
        if (count > state.manualQueuedCount) {
            state.manualQueuedCount = count;
            state.manualQueuedAt = now;
        }
    }

    public void onItemPickedUp(LocalPlayer player, ItemStack stack, int amount, boolean bypassHeld) {
        if (!FilterDropClient.CONFIG.enabled || bypassHeld || amount <= 0 || player == null
            || !canTrack(player) || player.containerMenu != player.inventoryMenu) {
            return;
        }
        ensureSnapshot(player);
        recentPickups.add(new Pickup(stack, amount));
    }

    public void onClientTick(Minecraft client, boolean bypassHeld) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        LocalPlayer player = client.player;
        if (client.gameMode == null || client.level == null || player == null) {
            trackedPlayer = null;
            recentPickups.clear();
            return;
        }

        ensureSnapshot(player);
        long now = System.nanoTime();
        boolean trackable = canTrack(player);
        boolean cancelDrops = !trackable || !cfg.enabled || (bypassHeld && !cfg.bypassOnlyNewPickups);
        boolean inventoryAvailable = trackable && player.containerMenu == player.inventoryMenu;
        boolean active = !cancelDrops && inventoryAvailable;
        if (!active || bypassHeld) {
            recentPickups.clear();
        } else {
            recentPickups.removeIf(pickup -> now - pickup.detectedAt > PICKUP_WINDOW_NANOS);
        }
        for (int slotId = InventoryMenu.INV_SLOT_START; slotId <= InventoryMenu.SHIELD_SLOT; slotId++) {
            updateSlot(slotId, player.inventoryMenu.getSlot(slotId).getItem());
            if (cancelDrops) {
                slots[slotId].pickedUp = 0;
                slots[slotId].queuedCount = 0;
            }
            if (!trackable) {
                slots[slotId].manualQueuedCount = 0;
            }
        }
        if (active) {
            recentPickups.removeIf(pickup -> pickup.remaining == 0);
            FilterMode mode = selectFilter(cfg);
            queueDrops(cfg, mode, now, bypassHeld);
        }
        if (inventoryAvailable) {
            dropReadySlots(client, player, cfg, now);
        }
    }

    private FilterMode selectFilter(FilterDropConfig cfg) {
        String save = cfg.activeSave();
        matcher.updateIfNeeded(save == null ? List.of() : cfg.listSaveEntries.get(save));
        return cfg.saveMode(save);
    }

    private static boolean canTrack(LocalPlayer player) {
        return !player.isCreative() && !player.isSpectator() && !player.isDeadOrDying();
    }

    private void ensureSnapshot(LocalPlayer player) {
        if (trackedPlayer == player) {
            return;
        }
        trackedPlayer = player;
        lastDropNanos = 0;
        recentPickups.clear();
        for (int slotId = InventoryMenu.INV_SLOT_START; slotId <= InventoryMenu.SHIELD_SLOT; slotId++) {
            SlotState state = new SlotState();
            state.stack = player.inventoryMenu.getSlot(slotId).getItem().copy();
            slots[slotId] = state;
        }
    }

    private void updateSlot(int slotId, ItemStack stack) {
        SlotState state = slots[slotId];
        if (ItemStack.matches(stack, state.stack)) {
            return;
        }

        int previousCount = 0;
        if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, state.stack)) {
            previousCount = state.stack.getCount();
        } else {
            state = new SlotState();
            slots[slotId] = state;
        }

        int increase = stack.getCount() - previousCount;
        if (increase > 0) {
            int added = consumePickup(stack, increase);
            if (added > 0 || state.pickedUp > 0) {
                state.mergedPickup |= previousCount > state.pickedUp || added < increase;
                state.pickedUp += added;
            }
        } else {
            // Treat any removals we did not initiate as removing pending pickups first.
            state.pickedUp = Math.max(0, state.pickedUp + increase);
            state.queuedCount = Math.min(state.queuedCount, stack.getCount());
            state.manualQueuedCount = Math.max(0, state.manualQueuedCount + increase);
        }
        state.stack = stack.copy();
    }

    private int consumePickup(ItemStack stack, int increase) {
        int remaining = increase;
        for (Pickup pickup : recentPickups) {
            if (ItemStack.isSameItemSameComponents(stack, pickup.stack)) {
                int used = Math.min(remaining, pickup.remaining);
                pickup.remaining -= used;
                remaining -= used;
                if (remaining == 0) {
                    break;
                }
            }
        }
        return increase - remaining;
    }

    private void queueDrops(FilterDropConfig cfg, FilterMode mode, long now, boolean bypassHeld) {
        int[] dropCounts = new int[slots.length];
        int[] limitCounts = limitDropCounts(cfg, false);

        // Check amount limits and the filter first so a stack slated to disappear cannot serve as the copy we keep.
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            if (limitCounts[id] >= 0) {
                // An amount limit rule replaces the filter list and duplicate rules for its items.
                dropCounts[id] = limitCounts[id];
            } else if (eligible(id, cfg) && matcher.shouldDrop(state.stack, mode)) {
                dropCounts[id] = cfg.preserveExistingStack && state.mergedPickup
                    ? state.pickedUp : state.stack.getCount();
            }
        }

        // Prefer existing copies over pickups, then equipped slots over storage slots.
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            if (dropCounts[id] == 0 && limitCounts[id] < 0 && eligible(id, cfg) && !state.stack.isEmpty()) {
                DuplicateToolMode duplicateMode = DuplicateTools.modeFor(state.stack, cfg);
                if (duplicateMode != DuplicateToolMode.OFF) {
                    if (state.mergedPickup) {
                        if (cfg.dropMergedDuplicates) {
                            dropCounts[id] = state.pickedUp;
                        }
                    } else if (hasKeptCopy(id, duplicateMode, dropCounts, cfg)) {
                        dropCounts[id] = state.stack.getCount();
                    }
                }
            }
            if (bypassHeld) {
                dropCounts[id] = Math.min(dropCounts[id], state.queuedCount);
            }
        }

        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            if (state.queuedCount == 0 && dropCounts[id] > 0) {
                state.queuedAt = now;
            }
            state.queuedCount = dropCounts[id];
            if (state.queuedCount == 0) {
                state.pickedUp = 0;
            }
        }
    }

    /**
     * Returns how many items each slot should drop under amount limit rules, or -1 for slots no rule covers.
     * Items under a rule are totaled across the inventory. Below the rule's minimum, every droppable copy goes;
     * above its maximum, the excess goes, newly picked up items and storage slots first.
     */
    private int[] limitDropCounts(FilterDropConfig cfg, boolean manual) {
        int[] counts = new int[slots.length];
        Arrays.fill(counts, -1);
        amountLimits.updateIfNeeded(cfg.amountLimitEntries, cfg.amountLimitMinimums, cfg.amountLimitMaximums);
        Map<AmountLimits.Limit, List<Integer>> groups = new LinkedHashMap<>();
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            AmountLimits.Limit limit = amountLimits.limitFor(slots[id].stack);
            if (limit != null) {
                groups.computeIfAbsent(limit, k -> new ArrayList<>()).add(id);
                counts[id] = 0;
            }
        }

        for (Map.Entry<AmountLimits.Limit, List<Integer>> group : groups.entrySet()) {
            AmountLimits.Limit limit = group.getKey();
            List<Integer> ids = group.getValue();
            int total = 0;
            int maxStackSize = 1;
            for (int id : ids) {
                total += slots[id].stack.getCount();
                maxStackSize = Math.max(maxStackSize, slots[id].stack.getMaxStackSize());
            }

            if (total < limit.minItems()) {
                for (int id : ids) {
                    counts[id] = droppable(id, cfg, manual);
                }
                continue;
            }
            if (limit.maxStacks() <= 0) {
                continue;
            }
            int excess = total - (int) Math.floor(limit.maxStacks() * maxStackSize);
            if (excess <= 0) {
                continue;
            }
            ids.sort(Comparator.comparingInt(DropController::retentionOrder).reversed());
            for (int id : ids) {
                int fresh = Math.min(slots[id].pickedUp, droppable(id, cfg, manual));
                int take = Math.min(excess, fresh);
                counts[id] += take;
                excess -= take;
            }
            for (int id : ids) {
                int take = Math.min(excess, droppable(id, cfg, manual) - counts[id]);
                counts[id] += take;
                excess -= take;
            }
        }
        return counts;
    }

    /** How many items in a slot may be dropped automatically, or by Filter Inventory when {@code manual}. */
    private int droppable(int id, FilterDropConfig cfg, boolean manual) {
        SlotState state = slots[id];
        int count = state.stack.getCount();
        if (manual) {
            return id == InventoryMenu.SHIELD_SLOT ? 0 : count;
        }
        if (!cfg.onlyDropPickedUp && id != InventoryMenu.SHIELD_SLOT) {
            return count;
        }
        return Math.min(state.pickedUp, count);
    }

    private boolean eligible(int id, FilterDropConfig cfg) {
        return slots[id].pickedUp > 0 || (!cfg.onlyDropPickedUp && id != InventoryMenu.SHIELD_SLOT);
    }

    private boolean hasKeptCopy(int id, DuplicateToolMode mode, int[] dropCounts, FilterDropConfig cfg) {
        SlotState target = slots[id];
        boolean targetHasOldItems = target.stack.getCount() > target.pickedUp;
        for (int otherId = InventoryMenu.INV_SLOT_START; otherId <= InventoryMenu.SHIELD_SLOT; otherId++) {
            SlotState other = slots[otherId];
            if (otherId == id || other.stack.getCount() <= dropCounts[otherId]) {
                continue;
            }
            boolean otherHasOldItems = other.stack.getCount() > other.pickedUp;
            boolean preferOther = otherHasOldItems != targetHasOldItems ? otherHasOldItems
                : retentionOrder(otherId) < retentionOrder(id);
            if (preferOther && DuplicateTools.isDuplicate(target.stack, other.stack, mode, cfg)) {
                return true;
            }
        }
        return false;
    }

    private static int retentionOrder(int id) {
        if (id == InventoryMenu.SHIELD_SLOT) {
            return 0;
        }
        if (InventoryMenu.isHotbarSlot(id)) {
            return id - InventoryMenu.USE_ROW_SLOT_START + 1;
        }
        return id + InventoryMenu.USE_ROW_SLOT_END - InventoryMenu.USE_ROW_SLOT_START;
    }

    private void dropReadySlots(Minecraft client, LocalPlayer player, FilterDropConfig cfg, long now) {
        if (!canThrowFromInventory(player)) {
            return;
        }
        long cooldown = toNanos(cfg.dropCooldownSeconds);
        if (cooldown > 0 && now - lastDropNanos < cooldown) {
            return;
        }

        itemDelays.updateIfNeeded(cfg.itemDelayEntries, cfg.itemDelaySeconds);
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            int queuedCount = state.queuedCount;
            if (queuedCount == 0 && state.manualQueuedCount == 0) {
                continue;
            }
            long delay = toNanos(itemDelays.delaySeconds(state.stack, cfg.pickupDelaySeconds));
            int readyAutomaticCount = now - state.queuedAt >= delay ? queuedCount : 0;
            int readyManualCount = now - state.manualQueuedAt >= delay ? state.manualQueuedCount : 0;
            int dropCount = Math.max(readyAutomaticCount, readyManualCount);
            if (dropCount == 0) {
                continue;
            }

            Slot slot = player.inventoryMenu.getSlot(id);
            int before = slot.getItem().getCount();
            boolean wholeStack = dropCount == before;
            int clicks = wholeStack ? 1 : dropCount;
            for (int click = 0; click < clicks; click++) {
                int count = slot.getItem().getCount();
                throwFromSlot(client, player, id, wholeStack);
                if (slot.getItem().getCount() >= count) {
                    break;
                }
            }

            int dropped = before - slot.getItem().getCount();
            if (dropped > 0) {
                updateSlot(id, slot.getItem());
                slots[id].queuedCount = Math.max(0, queuedCount - dropped);
                lastDropNanos = now;
                if (cooldown > 0) {
                    break;
                }
            }
        }
    }

    private static boolean canThrowFromInventory(LocalPlayer player) {
        // Vanilla's slot throw action requires an empty cursor, including on the inventory screen.
        return player.inventoryMenu.getCarried().isEmpty() && player.canDropItems();
    }

    private static void throwFromSlot(Minecraft client, LocalPlayer player, int id, boolean wholeStack) {
        client.gameMode.handleContainerInput(player.inventoryMenu.containerId, id,
            wholeStack ? 1 : 0, ContainerInput.THROW, player);
    }

    private static long toNanos(double seconds) {
        return Math.max(0L, (long) (seconds * 1_000_000_000.0));
    }
}
