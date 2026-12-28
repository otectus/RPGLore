package com.rpglore.lore;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rpglore.codex.CodexColorUtil;
import com.rpglore.codex.LoreCodexClientHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Custom book screen that prepends an auto-generated title page before the
 * book's actual content pages. The title page displays the book's title
 * (scaled up, bold, colored) and author (normal size, bold, colored),
 * both centered horizontally and vertically on the page.
 *
 * <p>All content pages are offset by +1 so that the title page is page 0
 * and the first real content page is page 1. Navigation, page numbering,
 * and caching all work transparently via a {@link TitlePageBookAccess}
 * wrapper that intercepts the vanilla {@link BookAccess} interface.
 */
@OnlyIn(Dist.CLIENT)
public class LoreBookScreen extends BookViewScreen {

    // Custom book GUI texture (replaces vanilla's textures/gui/book.png)
    private static final ResourceLocation LORE_BOOK_TEXTURE =
            new ResourceLocation("rpg_lore", "textures/gui/book.png");

    // These constants are sourced from BookViewScreen.java (1.20.1 official mappings).
    // They are private in vanilla and cannot be referenced directly.
    // If porting to a new Minecraft version, verify these values against the
    // decompiled BookViewScreen source.
    private static final int TEXT_WIDTH = 114;
    private static final int TEXT_HEIGHT = 128;
    private static final int IMAGE_WIDTH = 192;
    private static final int PAGE_TEXT_X_OFFSET = 36;
    private static final int PAGE_TEXT_Y_OFFSET = 30;

    // --- Title page layout ---
    private static final float TITLE_SCALE = 1.5f;
    private static final String ELLIPSIS = "...";

    // --- Page button sprite UVs in LORE_BOOK_TEXTURE ---
    private static final int PAGE_BTN_W = 23;
    private static final int PAGE_BTN_H = 13;
    private static final int PAGE_BTN_FWD_V = 192;
    private static final int PAGE_BTN_BACK_V = 205;

    // --- Deep manuscript ink & ornamental accent palette ---
    private static final int COLOR_PAGE_INK = 0xFF1A110B;
    private static final int COLOR_PAGE_NUMBER = 0xFF2A1D14;
    private static final int COLOR_FRAME_OUTER = 0x424A3420;
    private static final int COLOR_FRAME_CORNER = 0x854A3420;
    private static final int COLOR_FRAME_GOLD = 0xA09A6B1C;
    private static final int COLOR_RULE = 0x405A4028;
    private static final int COLOR_LINK_HOVER_BG = 0x1A6B4C2A;
    private static final int COLOR_LINK_ACCENT = 0xA026445E;

    // --- Book metadata (extracted from NBT) ---
    private final String bookTitle;
    private final String bookAuthor;
    private final int titleColorRgb;
    private final int authorColorRgb;
    private final BookViewScreen.BookAccess wrappedAccess;

    // Shadow of the private super.currentPage field, kept in sync via
    // overrides of pageForward(), pageBack(), and forcePage().
    // FRAGILE: if Mojang adds new navigation methods that modify currentPage
    // in a future version, this shadow will desync. Verify on version upgrades.
    private int trackedPage;

    // Local page cache (mirrors vanilla's private cache for content pages)
    private List<FormattedCharSequence> cachedLines = Collections.emptyList();
    private int localCachedPage = -1;

    public LoreBookScreen(ItemStack stack) {
        this(stack, new TitlePageBookAccess(new LoreBookAccess(stack)));
    }

    private LoreBookScreen(ItemStack stack, BookViewScreen.BookAccess access) {
        super(access);
        this.wrappedAccess = access;

        CompoundTag tag = stack.getTag();
        if (tag != null) {
            this.bookTitle = tag.getString("title");
            this.bookAuthor = tag.getString("author");
            int rawTitleRgb = parseHexColor(
                    tag.contains("lore_title_color") ? tag.getString("lore_title_color") : null,
                    ChatFormatting.YELLOW);
            int rawAuthorRgb = parseHexColor(
                    tag.contains("lore_author_color") ? tag.getString("lore_author_color") : null,
                    ChatFormatting.DARK_GRAY);
            this.titleColorRgb = CodexColorUtil.ensureParchmentContrast(rawTitleRgb);
            this.authorColorRgb = CodexColorUtil.ensureParchmentContrast(rawAuthorRgb);
        } else {
            this.bookTitle = "";
            this.bookAuthor = "";
            this.titleColorRgb = CodexColorUtil.ensureParchmentContrast(0xFFFF55);
            this.authorColorRgb = CodexColorUtil.ensureParchmentContrast(0x555555);
        }
    }

    // ------------------------------------------------------------------
    // Page tracking — keep our shadow field in sync with the private super field
    // ------------------------------------------------------------------

    @Override
    protected void pageForward() {
        if (trackedPage < wrappedAccess.getPageCount() - 1) {
            super.pageForward();
            trackedPage++;
        }
    }

    @Override
    protected void pageBack() {
        if (trackedPage > 0) {
            super.pageBack();
            trackedPage--;
        }
    }

    @Override
    protected boolean forcePage(int page) {
        boolean result = super.forcePage(page);
        if (result) trackedPage = page;
        return result;
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    /**
     * Full render override so that ALL pages (title and content) use our custom
     * book texture instead of the vanilla one. The vanilla super.render() hardcodes
     * {@link BookViewScreen#BOOK_LOCATION} which cannot be overridden, so we
     * replicate its rendering logic here with {@link #LORE_BOOK_TEXTURE}.
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        int bookLeft = (this.width - IMAGE_WIDTH) / 2;
        int bookTop = 2;

        // Draw our custom book texture for all pages
        graphics.blit(LORE_BOOK_TEXTURE, bookLeft, bookTop, 0, 0, IMAGE_WIDTH, IMAGE_WIDTH);

        Style hoveredStyle = null;
        int hoveredLine = -1;
        if (trackedPage == 0) {
            renderTitlePage(graphics, bookLeft, bookTop);
        } else {
            ensurePageCache();
            hoveredLine = getLineIndexAt(mouseX, mouseY);
            hoveredStyle = getClickedComponentStyleAt(mouseX, mouseY);
            renderContentPage(graphics, bookLeft, bookTop, hoveredStyle, hoveredLine);
        }

        // Render widgets (custom dark-ink page arrows, vanilla Done button) on top
        for (Renderable widget : this.renderables) {
            if (widget instanceof PageButton pageBtn) {
                if (pageBtn.visible) {
                    boolean hovered = pageBtn.isFocused()
                            || (mouseX >= pageBtn.getX() && mouseX < pageBtn.getX() + pageBtn.getWidth()
                            && mouseY >= pageBtn.getY() && mouseY < pageBtn.getY() + pageBtn.getHeight());
                    boolean forward = pageBtn.getX() > bookLeft + IMAGE_WIDTH / 2;
                    int u = hovered ? PAGE_BTN_W : 0;
                    int v = forward ? PAGE_BTN_FWD_V : PAGE_BTN_BACK_V;
                    graphics.blit(LORE_BOOK_TEXTURE, pageBtn.getX(), pageBtn.getY(),
                            u, v, PAGE_BTN_W, PAGE_BTN_H);
                }
            } else {
                widget.render(graphics, mouseX, mouseY, partialTick);
            }
        }

        // Hover tooltips rendered last so they never clip behind widgets
        if (trackedPage > 0 && hoveredStyle != null) {
            if (hoveredStyle.getHoverEvent() != null) {
                graphics.renderComponentHoverEffect(this.font, hoveredStyle, mouseX, mouseY);
            } else if (hoveredStyle.getClickEvent() != null
                    && hoveredStyle.getClickEvent().getAction() == ClickEvent.Action.CHANGE_PAGE) {
                int target = BookTextLayout.changePageTarget(
                        hoveredStyle.getClickEvent().getValue(), wrappedAccess.getPageCount());
                if (target > 0) {
                    int totalContentPages = Math.max(wrappedAccess.getPageCount() - 1, 1);
                    graphics.renderTooltip(this.font,
                            Component.translatable("book.pageIndicator", target, totalContentPages)
                                    .withStyle(ChatFormatting.GOLD),
                            mouseX, mouseY);
                }
            }
        }
    }

    private void renderTitlePage(GuiGraphics graphics, int bookLeft, int bookTop) {
        int textX = bookLeft + PAGE_TEXT_X_OFFSET;
        int textY = bookTop + PAGE_TEXT_Y_OFFSET;
        int textCenterX = textX + TEXT_WIDTH / 2;
        int textCenterY = textY + TEXT_HEIGHT / 2;

        // Delicate ornamental bookplate frame
        int frameLeft = bookLeft + 32;
        int frameRight = bookLeft + 154;
        int frameTop = bookTop + 14;
        int frameBottom = bookTop + 151;
        graphics.fill(frameLeft, frameTop, frameRight, frameTop + 1, COLOR_FRAME_OUTER);
        graphics.fill(frameLeft, frameBottom - 1, frameRight, frameBottom, COLOR_FRAME_OUTER);
        graphics.fill(frameLeft, frameTop + 1, frameLeft + 1, frameBottom - 1, COLOR_FRAME_OUTER);
        graphics.fill(frameRight - 1, frameTop + 1, frameRight, frameBottom - 1, COLOR_FRAME_OUTER);
        drawCornerBracket(graphics, frameLeft + 2, frameTop + 2, 1, 1);
        drawCornerBracket(graphics, frameRight - 3, frameTop + 2, -1, 1);
        drawCornerBracket(graphics, frameLeft + 2, frameBottom - 3, 1, -1);
        drawCornerBracket(graphics, frameRight - 3, frameBottom - 3, -1, -1);

        PoseStack pose = graphics.pose();

        // --- Title (scaled up, bold, centered, at most two lines) ---
        if (!bookTitle.isEmpty()) {
            Style titleStyle = Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(titleColorRgb));

            // Largest scale step at which the title wraps to two lines or fewer
            float scaleStep = BookTextLayout.chooseTitleScale(TEXT_WIDTH, TITLE_SCALE,
                    wrapWidth -> this.font.getSplitter().splitLines(bookTitle, wrapWidth, titleStyle).size());
            int wrapWidth = BookTextLayout.titleWrapWidth(TEXT_WIDTH, TITLE_SCALE, scaleStep);

            List<FormattedText> split = this.font.getSplitter().splitLines(bookTitle, wrapWidth, titleStyle);
            List<String> lines = new ArrayList<>(BookTextLayout.MAX_TITLE_LINES);
            for (int i = 0; i < Math.min(split.size(), BookTextLayout.MAX_TITLE_LINES); i++) {
                lines.add(split.get(i).getString());
            }
            if (lines.isEmpty()) lines.add(bookTitle);

            // Still too long at the smallest scale: ellipsize the last drawn line
            // rather than shrinking the title into illegibility.
            if (split.size() > BookTextLayout.MAX_TITLE_LINES) {
                int last = lines.size() - 1;
                int room = Math.max(wrapWidth - this.font.width(ELLIPSIS), 0);
                lines.set(last, this.font.plainSubstrByWidth(lines.get(last), room) + ELLIPSIS);
            }

            float effectiveScale = TITLE_SCALE * scaleStep;
            float lineHeight = 9 * effectiveScale;
            // The last line keeps the vertical position a single-line title has
            // always used, so the ornament and author below stay put.
            float firstLineY = (textCenterY - 22) - (lines.size() - 1) * lineHeight;

            int opaqueTitleColor = 0xFF000000 | titleColorRgb;
            for (int i = 0; i < lines.size(); i++) {
                Component lineComp = Component.literal(lines.get(i)).withStyle(titleStyle);
                float lineWidth = this.font.width(lineComp) * effectiveScale;

                pose.pushPose();
                pose.translate(textCenterX - lineWidth / 2.0f, firstLineY + i * lineHeight, 0);
                pose.scale(effectiveScale, effectiveScale, 1.0f);
                graphics.drawString(this.font, lineComp, 0, 0, opaqueTitleColor, false);
                pose.popPose();
            }
        }

        // --- Ornamental diamond fleuron divider ---
        int ornamentY = textCenterY + 2;
        int divY = ornamentY + 4;
        graphics.fill(textCenterX - 34, divY, textCenterX - 22, divY + 1, 0x384A3420);
        graphics.fill(textCenterX - 22, divY, textCenterX - 5, divY + 1, 0x784A3420);
        graphics.fill(textCenterX + 6, divY, textCenterX + 23, divY + 1, 0x784A3420);
        graphics.fill(textCenterX + 23, divY, textCenterX + 35, divY + 1, 0x384A3420);
        graphics.fill(textCenterX - 9, divY, textCenterX - 8, divY + 1, COLOR_FRAME_CORNER);
        graphics.fill(textCenterX + 9, divY, textCenterX + 10, divY + 1, COLOR_FRAME_CORNER);
        for (int dy = -2; dy <= 2; dy++) {
            int span = 2 - Math.abs(dy);
            graphics.fill(textCenterX - span, divY + dy, textCenterX + span + 1, divY + dy + 1, 0xB84A3420);
        }
        graphics.fill(textCenterX, divY, textCenterX + 1, divY + 1, 0xD0A67828);

        // --- Author (regular weight, centered, deep sepia ink) ---
        if (!bookAuthor.isEmpty()) {
            Style authorStyle = Style.EMPTY.withColor(TextColor.fromRgb(authorColorRgb));
            Component authorComp = Component.translatable("book.byAuthor", bookAuthor).withStyle(authorStyle);

            int authorY = ornamentY + 14;
            // Never draw below the page frame
            int maxAuthorLines = Math.max((frameBottom - 6 - authorY) / this.font.lineHeight, 1);

            List<FormattedText> split = this.font.getSplitter().splitLines(authorComp, TEXT_WIDTH, authorStyle);
            List<String> lines = new ArrayList<>(maxAuthorLines);
            for (int i = 0; i < Math.min(split.size(), maxAuthorLines); i++) {
                lines.add(split.get(i).getString());
            }
            if (lines.isEmpty()) lines.add(authorComp.getString());

            // Too long for the remaining space: ellipsize the last drawn line
            if (split.size() > maxAuthorLines) {
                int last = lines.size() - 1;
                int room = Math.max(TEXT_WIDTH - this.font.width(ELLIPSIS), 0);
                lines.set(last, this.font.plainSubstrByWidth(lines.get(last), room) + ELLIPSIS);
            }

            int opaqueAuthorColor = 0xFF000000 | authorColorRgb;
            for (int i = 0; i < lines.size(); i++) {
                Component lineComp = Component.literal(lines.get(i)).withStyle(authorStyle);
                int lineWidth = this.font.width(lineComp);
                graphics.drawString(this.font, lineComp,
                        textCenterX - lineWidth / 2, authorY + i * this.font.lineHeight, opaqueAuthorColor, false);
            }
        }
    }

    private void drawCornerBracket(GuiGraphics graphics, int x, int y, int sx, int sy) {
        for (int k = 0; k < 5; k++) {
            int px = x + k * sx;
            int py = y + k * sy;
            graphics.fill(px, y, px + 1, y + 1, COLOR_FRAME_CORNER);
            graphics.fill(x, py, x + 1, py + 1, COLOR_FRAME_CORNER);
        }
        graphics.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, COLOR_FRAME_GOLD);
    }

    private void ensurePageCache() {
        if (localCachedPage != trackedPage) {
            FormattedText pageText = wrappedAccess.getPage(trackedPage);
            List<FormattedCharSequence> rawLines = this.font.split(pageText, TEXT_WIDTH);
            cachedLines = remapPageLines(rawLines);
            localCachedPage = trackedPage;
        }
    }

    private static List<FormattedCharSequence> remapPageLines(List<FormattedCharSequence> rawLines) {
        if (rawLines.isEmpty()) return Collections.emptyList();
        Map<Style, Style> styleCache = new HashMap<>();
        List<FormattedCharSequence> mapped = new ArrayList<>(rawLines.size());
        for (FormattedCharSequence raw : rawLines) {
            mapped.add(remapLine(raw, styleCache));
        }
        return mapped;
    }

    private static FormattedCharSequence remapLine(FormattedCharSequence raw, Map<Style, Style> styleCache) {
        List<FormattedCharSequence> runs = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        Style[] currentStyle = new Style[1];

        raw.accept((index, style, codePoint) -> {
            if (currentStyle[0] != null && !Objects.equals(style, currentStyle[0]) && buf.length() > 0) {
                runs.add(FormattedCharSequence.forward(buf.toString(), parchmentStyle(currentStyle[0], styleCache)));
                buf.setLength(0);
            }
            currentStyle[0] = style;
            buf.appendCodePoint(codePoint);
            return true;
        });

        if (buf.length() > 0 && currentStyle[0] != null) {
            runs.add(FormattedCharSequence.forward(buf.toString(), parchmentStyle(currentStyle[0], styleCache)));
        }
        return runs.isEmpty() ? FormattedCharSequence.EMPTY : FormattedCharSequence.composite(runs);
    }

    private static Style parchmentStyle(Style style, Map<Style, Style> styleCache) {
        TextColor tc = style.getColor();
        if (tc == null) return style;
        return styleCache.computeIfAbsent(style, s -> {
            int adjusted = CodexColorUtil.ensureParchmentContrast(s.getColor().getValue());
            return adjusted == s.getColor().getValue() ? s : s.withColor(TextColor.fromRgb(adjusted));
        });
    }

    /**
     * Renders a content page (page 1+) using our custom book texture, adaptive
     * TOC/prose line spacing, parchment-legible span colors, and link hover cues.
     */
    private void renderContentPage(GuiGraphics graphics, int bookLeft, int bookTop,
                                   @Nullable Style hoveredStyle, int hoveredLine) {
        ensurePageCache();

        // Page indicator (e.g. "Page 1 of 10" — offset by -1 so title page isn't counted)
        int contentPage = trackedPage - 1;
        int totalContentPages = wrappedAccess.getPageCount() - 1;
        Component pageMsg = Component.translatable("book.pageIndicator",
                contentPage + 1, Math.max(totalContentPages, 1));
        int pageMsgWidth = this.font.width(pageMsg);
        int textLeft = bookLeft + PAGE_TEXT_X_OFFSET;
        graphics.drawString(this.font, pageMsg,
                textLeft + TEXT_WIDTH - pageMsgWidth, bookTop + 14, COLOR_PAGE_NUMBER, false);

        // Editorial hairline separating page number from page body
        graphics.fill(textLeft, bookTop + 25, textLeft + TEXT_WIDTH, bookTop + 26, COLOR_RULE);

        int lineStep = BookTextLayout.lineStep(cachedLines.size(), TEXT_HEIGHT);
        int maxLines = Math.min(TEXT_HEIGHT / lineStep, cachedLines.size());

        // Highlight clickable link / TOC row on hover before drawing text
        if (hoveredStyle != null && hoveredStyle.getClickEvent() != null
                && hoveredLine >= 0 && hoveredLine < maxLines) {
            int bandY = bookTop + PAGE_TEXT_Y_OFFSET + hoveredLine * lineStep;
            graphics.fill(textLeft - 3, bandY - 1, textLeft + TEXT_WIDTH + 3, bandY + lineStep - 1,
                    COLOR_LINK_HOVER_BG);
            graphics.fill(textLeft - 4, bandY - 1, textLeft - 2, bandY + lineStep - 1,
                    COLOR_LINK_ACCENT);
        }

        // Draw text lines
        for (int line = 0; line < maxLines; line++) {
            graphics.drawString(this.font, cachedLines.get(line),
                    textLeft, bookTop + PAGE_TEXT_Y_OFFSET + line * lineStep, COLOR_PAGE_INK, false);
        }
    }

    // ------------------------------------------------------------------
    // Text interaction (hover / click events on page components)
    // ------------------------------------------------------------------

    private int getLineIndexAt(double mouseX, double mouseY) {
        if (trackedPage == 0 || cachedLines.isEmpty()) return -1;

        int x = Mth.floor(mouseX - (double) ((this.width - IMAGE_WIDTH) / 2) - PAGE_TEXT_X_OFFSET);
        int y = Mth.floor(mouseY - 2.0D - PAGE_TEXT_Y_OFFSET);
        if (x < 0 || y < 0 || x > TEXT_WIDTH) return -1;

        int lineStep = BookTextLayout.lineStep(cachedLines.size(), TEXT_HEIGHT);
        int maxLines = Math.min(TEXT_HEIGHT / lineStep, cachedLines.size());
        if (y >= lineStep * maxLines) return -1;

        int line = y / lineStep;
        return line < cachedLines.size() ? line : -1;
    }

    /**
     * Maps a mouse position onto the style of the page text under it, using the
     * same block geometry {@link #renderContentPage} draws with. Returns null on
     * the synthetic title page and anywhere outside the text block.
     */
    @Override
    @Nullable
    public Style getClickedComponentStyleAt(double mouseX, double mouseY) {
        if (trackedPage == 0) return null;
        ensurePageCache();
        int line = getLineIndexAt(mouseX, mouseY);
        if (line < 0) return null;
        int x = Mth.floor(mouseX - (double) ((this.width - IMAGE_WIDTH) / 2) - PAGE_TEXT_X_OFFSET);
        return this.font.getSplitter().componentStyleAtWidth(cachedLines.get(line), x);
    }

    /**
     * mouseClicked is deliberately not overridden: vanilla already routes clicks
     * through {@link #getClickedComponentStyleAt} into this method.
     */
    @Override
    public boolean handleComponentClicked(@Nullable Style style) {
        ClickEvent event = style == null ? null : style.getClickEvent();
        if (event == null) return super.handleComponentClicked(style);

        switch (event.getAction()) {
            case CHANGE_PAGE -> {
                // Click values are 1-based content pages; the wrapped access is
                // offset by the synthetic title page at index 0.
                int target = BookTextLayout.changePageTarget(event.getValue(), wrappedAccess.getPageCount());
                if (target < 0) return false;
                forcePage(target);
                return true;
            }
            case RUN_COMMAND -> {
                // Off by default; opt in with the server config reader.allowRunCommandClicks
                if (!LoreCodexClientHelper.allowRunCommandClicks()) return false;
                return super.handleComponentClicked(style);
            }
            case OPEN_FILE -> {
                // Screen.handleComponentClicked would open a local file; lore books never may.
                return false;
            }
            default -> {
                return super.handleComponentClicked(style);
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static int parseHexColor(String hex, ChatFormatting fallback) {
        if (hex != null && !hex.isEmpty()) {
            try {
                return Integer.parseInt(hex, 16);
            } catch (NumberFormatException ignored) {}
        }
        TextColor tc = TextColor.fromLegacyFormat(fallback);
        return tc != null ? tc.getValue() : 0xFFFFFF;
    }

    // ------------------------------------------------------------------
    // BookAccess wrapper that injects the title page as page 0
    // ------------------------------------------------------------------

    /**
     * Wraps a real {@link BookAccess} and inserts a dummy page 0 (the title
     * page, which is rendered manually). All real pages are shifted by +1.
     */
    private static class TitlePageBookAccess implements BookViewScreen.BookAccess {
        private final BookViewScreen.BookAccess delegate;

        TitlePageBookAccess(BookViewScreen.BookAccess delegate) {
            this.delegate = delegate;
        }

        @Override
        public int getPageCount() {
            return delegate.getPageCount() + 1;
        }

        @Override
        public FormattedText getPageRaw(int page) {
            if (page == 0) {
                // Title page — content is drawn manually in renderTitlePage()
                return FormattedText.EMPTY;
            }
            return delegate.getPageRaw(page - 1);
        }
    }

    // ------------------------------------------------------------------
    // BookAccess that reads pages straight from the stack NBT
    // ------------------------------------------------------------------

    /**
     * Reads the book's pages directly from item NBT. Vanilla's
     * {@link BookViewScreen.WrittenBookAccess} is deliberately not used: it runs
     * {@code WrittenBookItem.makeSureTagIsValid}, which rejects any title longer
     * than 32 characters and replaces the whole book with a single
     * "book.invalid.tag" page. Lore titles are datapack-driven and regularly
     * exceed that limit, so only the page list is loaded here.
     */
    private static class LoreBookAccess implements BookViewScreen.BookAccess {
        private final List<String> pages;

        LoreBookAccess(ItemStack stack) {
            List<String> loaded = new ArrayList<>();
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                BookViewScreen.loadPages(tag, loaded::add);
            }
            this.pages = loaded;
        }

        @Override
        public int getPageCount() {
            return pages.size();
        }

        @Override
        public FormattedText getPageRaw(int page) {
            // Same fallback chain as vanilla: JSON component first, plain text otherwise
            String raw = pages.get(page);
            try {
                FormattedText parsed = Component.Serializer.fromJson(raw);
                if (parsed != null) return parsed;
            } catch (Exception ignored) {}
            return FormattedText.of(raw);
        }
    }
}
