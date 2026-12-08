package com.rpglore.codex;

import java.awt.Color;

/**
 * Adjusts custom lore-book title colors so bright hues remain legible against the
 * Lore Codex's light cream parchment background without mutating already-dark colors.
 *
 * <p>Kept free of client-only Minecraft classes so it can be unit tested headlessly.
 */
public final class CodexColorUtil {

    static final int PARCHMENT_RGB = 0xFFFAEE;
    private static final double MAX_PARCHMENT_LUMINANCE = 0.16;
    private static final double TARGET_LUMINANCE = 0.125;
    private static final int FALLBACK_INK = 0x3B2A1C;

    private static final double PARCHMENT_LUMINANCE = relativeLuminance(PARCHMENT_RGB);

    private CodexColorUtil() {}

    /**
     * Returns {@code rgb} (masked to 24-bit) if it already provides strong contrast
     * on parchment, or a darkened/warmed variant targeting readable ink contrast.
     */
    public static int ensureParchmentContrast(int rgb) {
        int masked = rgb & 0xFFFFFF;
        if (relativeLuminance(masked) <= MAX_PARCHMENT_LUMINANCE) {
            return masked;
        }

        int r = (masked >> 16) & 0xFF;
        int g = (masked >> 8) & 0xFF;
        int b = masked & 0xFF;
        float[] hsb = Color.RGBtoHSB(r, g, b, null);
        float h = hsb[0];
        float s = hsb[1];
        float v = hsb[2];

        // Desaturated bright colors (white, silver, light gray) become clean dark sepia ink
        if (s < 0.12f) {
            return FALLBACK_INK;
        }

        // Pull bright yellows/golds warmer toward burnished bronze (~36 deg) so darkening
        // produces rich bronze/ochre instead of murky olive green.
        float hDeg = h * 360.0f;
        if (hDeg >= 38.0f && hDeg <= 72.0f) {
            float weight = Math.max(0.0f, Math.min(1.0f, 1.0f - Math.abs(hDeg - 54.0f) / 20.0f));
            hDeg = hDeg - (hDeg - 36.0f) * (0.65f * weight + 0.35f);
            h = hDeg / 360.0f;
            s = s >= 0.4f ? Math.min(1.0f, Math.max(s, 0.75f)) : Math.min(1.0f, s * 1.25f);
        }

        float lo = 0.0f;
        float hi = v;
        for (int i = 0; i < 12; i++) {
            float mid = (lo + hi) * 0.5f;
            int candidate = Color.HSBtoRGB(h, s, mid) & 0xFFFFFF;
            if (relativeLuminance(candidate) > TARGET_LUMINANCE) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return Color.HSBtoRGB(h, s, lo) & 0xFFFFFF;
    }

    static double contrastAgainstParchment(int rgb) {
        double lum = relativeLuminance(rgb & 0xFFFFFF);
        double lighter = Math.max(PARCHMENT_LUMINANCE, lum);
        double darker = Math.min(PARCHMENT_LUMINANCE, lum);
        return (lighter + 0.05) / (darker + 0.05);
    }

    static double relativeLuminance(int rgb) {
        double r = linearize(((rgb >> 16) & 0xFF) / 255.0);
        double g = linearize(((rgb >> 8) & 0xFF) / 255.0);
        double b = linearize((rgb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
