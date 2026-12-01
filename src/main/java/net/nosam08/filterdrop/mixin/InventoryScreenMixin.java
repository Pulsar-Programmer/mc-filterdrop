package net.nosam08.filterdrop.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.nosam08.filterdrop.FilterButton;
import net.nosam08.filterdrop.FilterDropClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
    @Unique
    private static final int FILTERDROP$BUTTON_GAP = 2;

    @Unique
    private Button filterdrop$filterButton;

    @Unique
    private Button filterdrop$duplicatesButton;

    protected InventoryScreenMixin(InventoryMenu menu, RecipeBookComponent<?> recipeBook,
                                   Inventory inventory, Component title) {
        super(menu, recipeBook, inventory, title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void filterdrop$addFilterButton(CallbackInfo ci) {
        filterdrop$filterButton = null;
        filterdrop$duplicatesButton = null;
        if (minecraft.player.hasInfiniteMaterials() || minecraft.player.isSpectator()) {
            return;
        }
        filterdrop$filterButton = addRenderableWidget(
            FilterButton.filterInventory(button -> {
                if (FilterDropClient.CONFIG.showInventoryButton) {
                    FilterDropClient.filterInventory(minecraft);
                }
            })
        );
        filterdrop$duplicatesButton = addRenderableWidget(
            FilterButton.dropDuplicates(button -> {
                if (FilterDropClient.CONFIG.showDuplicatesButton) {
                    FilterDropClient.dropDuplicates(minecraft);
                }
            })
        );
        filterdrop$positionFilterButton();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void filterdrop$updateFilterButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                               float partialTick, CallbackInfo ci) {
        filterdrop$positionFilterButton();
    }

    @Unique
    private void filterdrop$positionFilterButton() {
        if (filterdrop$filterButton == null) {
            return;
        }
        // The recipe book covers the inventory below vanilla's 379-pixel layout breakpoint.
        boolean uncovered = width >= 379
            || children().stream().noneMatch(child -> child instanceof RecipeBookComponent<?> book && book.isVisible());
        boolean usable = menu.getCarried().isEmpty() && minecraft.player.canDropItems();
        int y = getRecipeBookButtonPosition().y();
        int x = leftPos + imageWidth - 6;
        x = filterdrop$placeButton(filterdrop$filterButton,
            uncovered && FilterDropClient.CONFIG.showInventoryButton, usable, x, y);
        filterdrop$placeButton(filterdrop$duplicatesButton,
            uncovered && FilterDropClient.CONFIG.showDuplicatesButton, usable, x, y);
    }

    /** Right-aligns the button to {@code rightEdge} and returns the edge for the next button. */
    @Unique
    private static int filterdrop$placeButton(Button button, boolean visible, boolean usable, int rightEdge, int y) {
        button.visible = visible;
        button.active = visible && usable;
        if (!visible) {
            return rightEdge;
        }
        button.setPosition(rightEdge - button.getWidth(), y);
        return rightEdge - button.getWidth() - FILTERDROP$BUTTON_GAP;
    }
}
