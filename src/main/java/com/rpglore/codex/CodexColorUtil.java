package com.rpglore.codex;

import java.awt.Color;

/**
 * Adjusts custom lore-book title colors into deep manuscript ink tones so bright
 * hues remain high-contrast and immune to client mid-tone font washout against
 * the Lore Codex's aged cream parchment, while preserving already-deep ink colors.
 *
 * <p>Kept free of client-only Minecraft classes so it can be unit tested headlessly.
 */
public final class CodexColorUtil {

    static final int PARCHMENT_RGB = 0xFAF1DC;
    static final int MAX_CHANNEL = 44;
    private static final double MAX_PARCHMENT_LUMINANCE = 0.016;
    private static final double TARGET_LUMINANCE = 0.013;
    private static final int FALLBACK_INK = 0x261911;

    private static final double PARCHMENT_LUMINANCE = relativeLuminance(PARCHMENT_RGB);

    private CodexColorUtil() {}

    /**
     * Returns {@code rgb} (masked to 24-bit) if it already satisfies deep-ink
     * contrast on parchment, or a darkened/warmed manuscript ink tone with
     * {@code max(R, G, B) <= 44}.
     */
    public static int ensureParchmentContrast(int rgb) {
        int masked = rgb & 0xFFFFFF;
        if (maxChannel(masked) <= MAX_CHANNEL && relativeLuminance(masked) <= MAX_PARCHMENT_LUMINANCE) {
            return masked;
        }

        int r = (masked >> 16) & 0xFF;
        int g = (masked >> 8) & 0xFF;
        int b = masked & 0xFF;
        float[] hsb = Color.RGBtoHSB(r, g, b, null);
        float h = hsb[0];
        float s = hsb[1];
        float v = hsb[2];

        if (s < 0.12f) {
            return FALLBACK_INK;
        }

        // Pull bright yellows/golds warmer toward deep burnished bronze (~34 deg)
        // so darkening yields rich sepia-bronze instead of murky olive.
        float hDeg = h * 360.0f;
        if (hDeg >= 38.0f && hDeg <= 72.0f) {
            float weight = Math.max(0.0f, Math.min(1.0f, 1.0f - Math.abs(hDeg - 54.0f) / 20.0f));
            hDeg = hDeg - (hDeg - 34.0f) * (0.65f * weight + 0.35f);
            h = hDeg / 360.0f;
            s = s >= 0.35f ? Math.min(1.0f, Math.max(s, 0.85f)) : Math.min(1.0f, s * 1.3f);
        }

        float lo = 0.0f;
        float hi = Math.min(v, MAX_CHANNEL / 255.0f);
        for (int i = 0; i < 12; i++) {
            float mid = (lo + hi) * 0.5f;
            int candidate = Color.HSBtoRGB(h, s, mid) & 0xFFFFFF;
            if (maxChannel(candidate) > MAX_CHANNEL || relativeLuminance(candidate) > TARGET_LUMINANCE) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return Color.HSBtoRGB(h, s, lo) & 0xFFFFFF;
    }

    static int maxChannel(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return Math.max(r, Math.max(g, b));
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
