package net.nosam08.filterdrop;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.nosam08.filterdrop.config.DuplicateToolMode;
import net.nosam08.filterdrop.config.FilterDropConfig;

/**
 * Watches the local player's inventory each client tick and drops matching items (and, optionally,
 * duplicate tools) after the configured per-item or global pickup delay and between-drops cooldown.
 */
public final class DropController {
    private static final long PICKUP_WINDOW_NANOS = 500_000_000L;

    private record TrackedSlot(Item item, long detectedAtNanos, boolean duplicate) {
    }

    private record SlotSnapshot(Item item, int count) {
    }

    private final FilterMatcher matcher = new FilterMatcher();
    private final ItemDelays itemDelays = new ItemDelays();
    private final Map<Integer, TrackedSlot> trackedSlots = new HashMap<>();
    private final Map<Integer, SlotSnapshot> lastKnownSlots = new HashMap<>();
    private final Map<Item, Long> recentPickups = new HashMap<>();
    private boolean hasSnapshot = false;
    private long lastDropNanos = 0L;

    /**
     * Records an item pickup observed from a {@code ClientboundTakeItemEntityPacket} when the mod
     * is currently active (enabled and not bypassed).
     */
    public void onItemPickedUp(Item item) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        if (!cfg.enabled || FilterDropClient.HOLD_BYPASS_KEY.isDown() || !cfg.onlyDropPickedUp) {
            return;
        }
        recentPickups.put(item, System.nanoTime());
    }

    public void onClientTick(Minecraft client, boolean bypassHeld) {
        FilterDropConfig cfg = FilterDropClient.CONFIG;
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null || client.level == null) {
            resetAll();
            return;
        }

        if (!cfg.enabled || player.isCreative()) {
            trackedSlots.clear();
            recentPickups.clear();
            snapshotInventory(player);
            return;
        }

        if (bypassHeld && !cfg.bypassOnlyNewPickups) {
            trackedSlots.clear();
            recentPickups.clear();
            snapshotInventory(player);
            return;
        }

        // Only interact with the player's inventory when no external container screen is open.
        if (player.containerMenu != player.inventoryMenu) {
            recentPickups.clear();
            snapshotInventory(player);
            return;
        }

        long now = System.nanoTime();
        if (bypassHeld) {
            recentPickups.clear();
        } else {
            recentPickups.entrySet().removeIf(entry -> (now - entry.getValue()) > PICKUP_WINDOW_NANOS);
        }
        matcher.updateIfNeeded(cfg.filterList);

        if (!hasSnapshot) {
            snapshotInventory(player);
            if (cfg.onlyDropPickedUp) {
                return;
            }
        }

        scanInventory(player, cfg, now, bypassHeld);
        dropReadySlots(client, player, cfg, now);
    }

    private void scanInventory(LocalPlayer player, FilterDropConfig cfg, long now, boolean bypassHeld) {
        for (int slotId = InventoryMenu.INV_SLOT_START; slotId < InventoryMenu.USE_ROW_SLOT_END; slotId++) {
            Slot slot = player.inventoryMenu.getSlot(slotId);
            ItemStack stack = slot.getItem();

            SlotSnapshot prev = lastKnownSlots.get(slotId);
            boolean slotIncreased = !stack.isEmpty()
                && (prev == null || prev.item() != stack.getItem() || stack.getCount() > prev.count());
            lastKnownSlots.put(slotId, stack.isEmpty() ? null : new SlotSnapshot(stack.getItem(), stack.getCount()));

            if (stack.isEmpty()) {
                trackedSlots.remove(slotId);
                continue;
            }

            boolean filterMatch = matcher.shouldDrop(stack, cfg.filterMode);
            TrackedSlot existing = trackedSlots.get(slotId);
            if (existing != null) {
                // Duplicate entries are re-validated right before dropping.
                if (existing.item() == stack.getItem() && (filterMatch || existing.duplicate())) {
                    continue;
                }
                trackedSlots.remove(slotId);
            }

            if (bypassHeld) {
                // In bypassOnlyNewPickups mode, keep already-tracked slots but do not track new ones.
                continue;
            }

            boolean newlyPickedUp = slotIncreased
                && (!cfg.onlyDropPickedUp || recentPickups.containsKey(stack.getItem()));

            if (filterMatch && (!cfg.onlyDropPickedUp || newlyPickedUp)) {
                trackedSlots.put(slotId, new TrackedSlot(stack.getItem(), now, false));
            } else if (newlyPickedUp && isDuplicateTool(player, cfg, slotId, stack)) {
                trackedSlots.put(slotId, new TrackedSlot(stack.getItem(), now, true));
            }
        }
    }

    private void dropReadySlots(Minecraft client, LocalPlayer player, FilterDropConfig cfg, long now) {
        long dropCooldownNanos = toNanos(cfg.dropCooldownSeconds);

        if (dropCooldownNanos > 0L && (now - lastDropNanos) < dropCooldownNanos) {
            return;
        }

        itemDelays.updateIfNeeded(cfg.itemDelayEntries, cfg.itemDelaySeconds);

        for (int slotId = InventoryMenu.INV_SLOT_START; slotId < InventoryMenu.USE_ROW_SLOT_END; slotId++) {
            TrackedSlot tracked = trackedSlots.get(slotId);
            if (tracked == null) {
                continue;
            }

            Slot slot = player.inventoryMenu.getSlot(slotId);
            ItemStack stack = slot.getItem();
            boolean stillValid = !stack.isEmpty() && stack.getItem() == tracked.item() && (tracked.duplicate()
                ? isDuplicateTool(player, cfg, slotId, stack)
                : matcher.shouldDrop(stack, cfg.filterMode));
            if (!stillValid) {
                trackedSlots.remove(slotId);
                continue;
            }

            long delayNanos = toNanos(itemDelays.delaySeconds(stack, cfg.pickupDelaySeconds));
            if ((now - tracked.detectedAtNanos()) < delayNanos) {
                continue;
            }

            client.gameMode.handleContainerInput(
                player.inventoryMenu.containerId,
                slotId,
                1, // 1 = throw entire stack (Ctrl+Q)
                ContainerInput.THROW,
                player
            );
            trackedSlots.remove(slotId);
            ItemStack after = slot.getItem();
            lastKnownSlots.put(slotId, after.isEmpty() ? null : new SlotSnapshot(after.getItem(), after.getCount()));
            lastDropNanos = now;

            if (dropCooldownNanos > 0L) {
                break;
            }
        }
    }

    /**
     * Returns true when {@code stack} (in {@code slotId}) is a tool and another slot already holds a
     * duplicate that is being kept, i.e. it is not itself queued to be dropped.
     */
    private boolean isDuplicateTool(LocalPlayer player, FilterDropConfig cfg, int slotId, ItemStack stack) {
        if (cfg.duplicateToolMode == DuplicateToolMode.OFF || !DuplicateTools.isTool(stack, cfg.duplicateIncludeWeapons)) {
            return false;
        }
        for (int otherId = InventoryMenu.INV_SLOT_START; otherId <= InventoryMenu.SHIELD_SLOT; otherId++) {
            if (otherId == slotId || trackedSlots.containsKey(otherId)) {
                continue;
            }
            ItemStack other = player.inventoryMenu.getSlot(otherId).getItem();
            if (DuplicateTools.isDuplicate(stack, other, cfg.duplicateToolMode)) {
                return true;
            }
        }
        return false;
    }

    private static long toNanos(double seconds) {
        return Math.max(0L, (long) (seconds * 1_000_000_000.0));
    }

    private void snapshotInventory(LocalPlayer player) {
        for (int slotId = InventoryMenu.INV_SLOT_START; slotId < InventoryMenu.USE_ROW_SLOT_END; slotId++) {
            ItemStack stack = player.inventoryMenu.getSlot(slotId).getItem();
            lastKnownSlots.put(slotId, stack.isEmpty() ? null : new SlotSnapshot(stack.getItem(), stack.getCount()));
        }
        hasSnapshot = true;
    }

    private void resetAll() {
        trackedSlots.clear();
        lastKnownSlots.clear();
        recentPickups.clear();
        hasSnapshot = false;
    }
}
