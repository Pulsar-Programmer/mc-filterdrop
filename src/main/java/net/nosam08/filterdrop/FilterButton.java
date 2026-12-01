package net.nosam08.filterdrop;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Icon-only inventory button styled to match the vanilla recipe book button: the same 20x18
 * frame, background and hover highlight, with a FilterDrop icon in place of the green book.
 */
public final class FilterButton extends ImageButton {
    public static final int WIDTH = 20;
    public static final int HEIGHT = 18;

    private static final WidgetSprites FRAME = new WidgetSprites(
        sprite("widget/filter_button"),
        sprite("widget/filter_button_disabled"),
        sprite("widget/filter_button_highlighted"),
        sprite("widget/filter_button_disabled")
    );
    private static final int LOGO_SIZE = 16;
    private static final float DISABLED_LOGO_ALPHA = 0.5F;

    private final Identifier logo;

    private FilterButton(String name, String logo, OnPress onPress) {
        super(0, 0, WIDTH, HEIGHT, FRAME, onPress, Component.translatable("button.filterdrop." + name));
        setTooltip(Tooltip.create(Component.translatable("tooltip.filterdrop." + name)));
        this.logo = sprite("widget/" + logo);
    }

    public static FilterButton filterInventory(OnPress onPress) {
        return new FilterButton("filter_inventory", "filter", onPress);
    }

    public static FilterButton dropDuplicates(OnPress onPress) {
        return new FilterButton("drop_duplicates", "duplicates", onPress);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        int logoX = getX() + (width - LOGO_SIZE) / 2;
        int logoY = getY() + (height - LOGO_SIZE) / 2;
        if (isActive()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, logo, logoX, logoY, LOGO_SIZE, LOGO_SIZE);
        } else {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, logo, logoX, logoY, LOGO_SIZE, LOGO_SIZE,
                DISABLED_LOGO_ALPHA);
        }
    }

    private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath(FilterDropClient.MOD_ID, path);
    }
}
