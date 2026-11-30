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
    private Button filterdrop$filterButton;

    protected InventoryScreenMixin(InventoryMenu menu, RecipeBookComponent<?> recipeBook,
                                   Inventory inventory, Component title) {
        super(menu, recipeBook, inventory, title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void filterdrop$addFilterButton(CallbackInfo ci) {
        filterdrop$filterButton = null;
        if (minecraft.player.hasInfiniteMaterials() || minecraft.player.isSpectator()) {
            return;
        }
        filterdrop$filterButton = addRenderableWidget(
            new FilterButton(button -> {
                if (FilterDropClient.CONFIG.showInventoryButton) {
                    FilterDropClient.filterInventory(minecraft);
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
        int rightAlignedX = leftPos + imageWidth - filterdrop$filterButton.getWidth() - 6;
        filterdrop$filterButton.setPosition(rightAlignedX, getRecipeBookButtonPosition().y());
        // The recipe book covers the inventory below vanilla's 379-pixel layout breakpoint.
        filterdrop$filterButton.visible = FilterDropClient.CONFIG.showInventoryButton && (width >= 379
            || children().stream().noneMatch(child -> child instanceof RecipeBookComponent<?> book && book.isVisible()));
        filterdrop$filterButton.active = filterdrop$filterButton.visible
            && menu.getCarried().isEmpty() && minecraft.player.canDropItems();
    }
}
