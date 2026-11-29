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
import net.nosam08.filterdrop.config.FilterDropConfig;

/**
 * Watches the local player's inventory each client tick and drops matching items after the
 * configured pickup delay and between-drops cooldown.
 */
public final class DropController {
    private static final long PICKUP_WINDOW_NANOS = 500_000_000L;

    private record TrackedSlot(Item item, long detectedAtNanos) {
    }

    private record SlotSnapshot(Item item, int count) {
    }

    private final FilterMatcher matcher = new FilterMatcher();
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

            if (stack.isEmpty() || !matcher.shouldDrop(stack, cfg.filterMode)) {
                trackedSlots.remove(slotId);
                continue;
            }

            TrackedSlot existing = trackedSlots.get(slotId);
            if (bypassHeld) {
                // In bypassOnlyNewPickups mode, preserve already-tracked slots but do not track new ones.
                if (existing == null || existing.item() != stack.getItem()) {
                    trackedSlots.remove(slotId);
                }
                continue;
            }

            if (cfg.onlyDropPickedUp) {
                if (existing != null && existing.item() == stack.getItem()) {
                    continue;
                }
                if (slotIncreased && recentPickups.containsKey(stack.getItem())) {
                    trackedSlots.put(slotId, new TrackedSlot(stack.getItem(), now));
                } else {
                    trackedSlots.remove(slotId);
                }
            } else if (existing == null || existing.item() != stack.getItem()) {
                trackedSlots.put(slotId, new TrackedSlot(stack.getItem(), now));
            }
        }
    }

    private void dropReadySlots(Minecraft client, LocalPlayer player, FilterDropConfig cfg, long now) {
        long pickupDelayNanos = Math.max(0L, (long) (cfg.pickupDelaySeconds * 1_000_000_000.0));
        long dropCooldownNanos = Math.max(0L, (long) (cfg.dropCooldownSeconds * 1_000_000_000.0));

        if (dropCooldownNanos > 0L && (now - lastDropNanos) < dropCooldownNanos) {
            return;
        }

        for (int slotId = InventoryMenu.INV_SLOT_START; slotId < InventoryMenu.USE_ROW_SLOT_END; slotId++) {
            TrackedSlot tracked = trackedSlots.get(slotId);
            if (tracked == null || (now - tracked.detectedAtNanos()) < pickupDelayNanos) {
                continue;
            }

            Slot slot = player.inventoryMenu.getSlot(slotId);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !matcher.shouldDrop(stack, cfg.filterMode)) {
                trackedSlots.remove(slotId);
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
