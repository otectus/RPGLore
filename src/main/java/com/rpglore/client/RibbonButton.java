package com.rpglore.client;

import com.rpglore.RpgLoreMod;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * A compact crimson bookmark tab anchored behind the Codex's right leather edge.
 * Renders a distinct crisp icon rather than inline text, extends smoothly on
 * hover/focus, shows a gold trim and clasp pip when set to a non-default value,
 * and exposes its full localized label and cycling hint via a hover tooltip.
 */
@OnlyIn(Dist.CLIENT)
public class RibbonButton<T> extends AbstractButton {

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "textures/gui/codex.png");

    public static final int HEIGHT = 17;
    /** Base visible width protruding from the book's right edge at rest. */
    public static final int VISIBLE_WIDTH = 25;
    /** Outward extension (px) when hovered or keyboard-focused. */
    public static final int MAX_EXTEND = 4;
    /** Pixels kept tucked behind the book edge even at full extension. */
    public static final int TUCK = 3;

    // 32x17 swallowtail ribbon sprites in codex.png
    private static final int SPRITE_U = 172;
    private static final int SPRITE_W = 32;
    private static final int SPRITE_H = 17;
    private static final int V_NORMAL = 20;
    private static final int V_HOVER = 40;
    private static final int V_ACTIVE = 60;
    private static final int V_ACTIVE_HOVER = 80;

    // 10x10 (9x9 glyph + 1px drop-shadow) icon sprites
    private static final int ICON_SIZE = 10;
    private static final int ICON_V_DEFAULT = 104;
    private static final int ICON_V_ACTIVE = 118;
    private static final int ICON_OFFSET_X = 6;
    private static final int ICON_OFFSET_Y = 4;

    // Smooth ~90ms slide animation speed (progress units per second)
    private static final float HOVER_SPEED = 11.0f;

    // Spine contact shadows cast by the book cover onto the tucked ribbon edge
    private static final int SHADOW_INNER = 0x701A0403;
    private static final int SHADOW_OUTER = 0x351A0403;

    /** Sprite X offsets in {@code codex.png} for each ribbon icon. */
    public enum RibbonIcon {
        CATEGORY(172),
        FILTER(186),
        SORT(200);

        final int u;

        RibbonIcon(int u) {
            this.u = u;
        }
    }

    private final RibbonIcon icon;
    private final List<T> values;
    private final T defaultValue;
    private final String formatKey;
    private final Function<T, Component> valueLabel;
    private final BiConsumer<RibbonButton<T>, T> onChange;

    private int index;
    private float hoverProgress;
    private long lastFrameMs;

    public RibbonButton(int x, int y, RibbonIcon icon, List<T> values, T initial, T defaultValue,
                        String formatKey, Function<T, Component> valueLabel,
                        BiConsumer<RibbonButton<T>, T> onChange) {
        super(x, y, VISIBLE_WIDTH, HEIGHT,
                Component.translatable(formatKey, valueLabel.apply(initial)));
        this.icon = icon;
        this.values = values;
        this.defaultValue = defaultValue;
        this.formatKey = formatKey;
        this.valueLabel = valueLabel;
        this.onChange = onChange;

        int initialIndex = values.indexOf(initial);
        this.index = initialIndex < 0 ? 0 : initialIndex;
        setMessage(plainLabelOf(getValue()));
        updateRibbonTooltip();
    }

    private Component plainLabelOf(T value) {
        return Component.translatable(formatKey, valueLabel.apply(value));
    }

    public T getValue() {
        return values.get(index);
    }

    /** True when this ribbon is set to any state other than its default value. */
    public boolean isActiveFilter() {
        return !Objects.equals(getValue(), defaultValue);
    }

    private void updateRibbonTooltip() {
        T value = getValue();
        Component styledValue = valueLabel.apply(value).copy()
                .withStyle(isActiveFilter() ? ChatFormatting.YELLOW : ChatFormatting.WHITE);
        var tooltip = Component.translatable(formatKey, styledValue)
                .withStyle(ChatFormatting.GOLD);
        if (values.size() > 1) {
            tooltip = tooltip.append("\n").append(
                    Component.translatable("rpg_lore.codex.ribbon.cycle_hint")
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        setTooltip(Tooltip.create(tooltip, plainLabelOf(value)));
    }

    private void cycle(int step) {
        if (values.size() <= 1) return;
        index = Math.floorMod(index + step, values.size());
        T value = getValue();
        setMessage(plainLabelOf(value));
        updateRibbonTooltip();
        onChange.accept(this, value);
    }

    @Override
    public void onPress() {
        cycle(Screen.hasShiftDown() ? -1 : 1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.active || !this.visible) return false;
        if ((button == 0 || button == 1) && this.clicked(mouseX, mouseY)) {
            if (values.size() > 1) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                int step = (button == 1 || Screen.hasShiftDown()) ? -1 : 1;
                cycle(step);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = lastFrameMs == 0L ? 0.0f : Math.min((now - lastFrameMs) / 1000.0f, 0.1f);
        lastFrameMs = now;

        boolean highlighted = isHoveredOrFocused();
        float target = highlighted ? 1.0f : 0.0f;
        if (hoverProgress < target) {
            hoverProgress = Math.min(target, hoverProgress + dt * HOVER_SPEED);
        } else if (hoverProgress > target) {
            hoverProgress = Math.max(target, hoverProgress - dt * HOVER_SPEED);
        }

        int extendPx = Math.round(hoverProgress * MAX_EXTEND);
        this.width = VISIBLE_WIDTH + extendPx;

        boolean activeFilter = isActiveFilter();
        int v = activeFilter
                ? (highlighted ? V_ACTIVE_HOVER : V_ACTIVE)
                : (highlighted ? V_HOVER : V_NORMAL);

        int drawX = getX() - TUCK - MAX_EXTEND + extendPx;
        graphics.blit(TEX, drawX, getY(), SPRITE_U, v, SPRITE_W, SPRITE_H);

        int iconV = activeFilter ? ICON_V_ACTIVE : ICON_V_DEFAULT;
        graphics.blit(TEX, getX() + ICON_OFFSET_X + extendPx, getY() + ICON_OFFSET_Y,
                icon.u, iconV, ICON_SIZE, ICON_SIZE);

        // Grounded spine contact shadow right along the book cover's edge
        graphics.fill(getX(), getY() + 1, getX() + 1, getY() + HEIGHT - 1, SHADOW_INNER);
        graphics.fill(getX() + 1, getY() + 1, getX() + 2, getY() + HEIGHT - 1, SHADOW_OUTER);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
