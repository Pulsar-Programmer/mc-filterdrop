package net.nosam08.filterdrop;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.nosam08.filterdrop.config.DuplicateToolMode;
import net.nosam08.filterdrop.config.FilterDropConfig;
import net.nosam08.filterdrop.config.FilterMode;
import net.nosam08.filterdrop.config.InventoryButtonList;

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
    }

    private final FilterMatcher matcher = new FilterMatcher();
    private final ItemDelays itemDelays = new ItemDelays();
    private final SlotState[] slots = new SlotState[InventoryMenu.SHIELD_SLOT + 1];
    private final List<Pickup> recentPickups = new ArrayList<>();
    private LocalPlayer trackedPlayer;
    private long lastDropNanos;

    public void filterInventory(Minecraft client) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        LocalPlayer player = client.player;
        if (!cfg.showInventoryButton || client.gameMode == null || player == null || !canTrack(player)
            || player.containerMenu != player.inventoryMenu || !canThrowFromInventory(player)) {
            return;
        }

        ensureSnapshot(player);
        FilterMode mode = selectFilter(cfg, cfg.inventoryButtonList == InventoryButtonList.PRIORITY);
        for (int id = InventoryMenu.INV_SLOT_START; id < InventoryMenu.USE_ROW_SLOT_END; id++) {
            Slot slot = player.inventoryMenu.getSlot(id);
            if (matcher.shouldDrop(slot.getItem(), mode)) {
                throwFromSlot(client, player, id, true);
                updateSlot(id, slot.getItem());
            }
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

    public void onClientTick(Minecraft client, boolean priorityHeld, boolean bypassHeld) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        LocalPlayer player = client.player;
        if (client.gameMode == null || client.level == null || player == null) {
            trackedPlayer = null;
            recentPickups.clear();
            return;
        }

        ensureSnapshot(player);
        long now = System.nanoTime();
        boolean cancelDrops = !canTrack(player) || !cfg.enabled || (bypassHeld && !cfg.bypassOnlyNewPickups);
        boolean active = !cancelDrops && player.containerMenu == player.inventoryMenu;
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
        }
        if (!active) {
            return;
        }
        recentPickups.removeIf(pickup -> pickup.remaining == 0);

        boolean usePriority = cfg.priorityEnabled && (priorityHeld != cfg.invertPriorityList);
        FilterMode mode = selectFilter(cfg, usePriority);
        queueDrops(cfg, mode, now, bypassHeld);
        dropReadySlots(client, player, cfg, now);
    }

    private FilterMode selectFilter(FilterDropConfig cfg, boolean usePriority) {
        matcher.updateIfNeeded(usePriority ? cfg.priorityList : cfg.filterList);
        return usePriority ? cfg.priorityMode : cfg.filterMode;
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

        // Check the filter first so a stack slated to disappear cannot serve as the copy we keep.
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            if (eligible(id, cfg) && matcher.shouldDrop(state.stack, mode)) {
                dropCounts[id] = cfg.preserveExistingStack && state.mergedPickup
                    ? state.pickedUp : state.stack.getCount();
            }
        }

        // Prefer existing copies over pickups, then equipped slots over storage slots.
        for (int id = InventoryMenu.INV_SLOT_START; id <= InventoryMenu.SHIELD_SLOT; id++) {
            SlotState state = slots[id];
            if (dropCounts[id] == 0 && eligible(id, cfg) && !state.stack.isEmpty()) {
                DuplicateToolMode duplicateMode = DuplicateTools.modeFor(state.stack, cfg);
                if (duplicateMode != DuplicateToolMode.OFF) {
                    if (state.mergedPickup) {
                        if (cfg.dropMergedDuplicates) {
                            dropCounts[id] = state.pickedUp;
                        }
                    } else if (hasKeptCopy(id, duplicateMode, dropCounts)) {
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

    private boolean eligible(int id, FilterDropConfig cfg) {
        return slots[id].pickedUp > 0 || (!cfg.onlyDropPickedUp && id != InventoryMenu.SHIELD_SLOT);
    }

    private boolean hasKeptCopy(int id, DuplicateToolMode mode, int[] dropCounts) {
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
            if (preferOther && DuplicateTools.isDuplicate(target.stack, other.stack, mode)) {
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
            if (state.queuedCount == 0) {
                continue;
            }
            long delay = toNanos(itemDelays.delaySeconds(state.stack, cfg.pickupDelaySeconds));
            if (now - state.queuedAt < delay) {
                continue;
            }

            Slot slot = player.inventoryMenu.getSlot(id);
            int before = slot.getItem().getCount();
            int queuedCount = state.queuedCount;
            boolean wholeStack = queuedCount == before;
            int clicks = wholeStack ? 1 : queuedCount;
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
