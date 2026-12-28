package com.rpglore.codex;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodexColorUtilTest {

    @Test
    void goldAndYellowDarkenToDeepManuscriptBronzeWithHighContrast() {
        for (int color : new int[]{0xFFD700, 0xFFFF55, 0xFFAA00}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 10.0,
                    String.format("Expected >= 10.0 contrast for #%06X -> #%06X", color, adjusted));
            assertTrue(CodexColorUtil.maxChannel(adjusted) <= CodexColorUtil.MAX_CHANNEL,
                    String.format("Expected max channel <= %d for #%06X -> #%06X",
                            CodexColorUtil.MAX_CHANNEL, color, adjusted));

            int r = (adjusted >> 16) & 0xFF;
            int g = (adjusted >> 8) & 0xFF;
            int b = adjusted & 0xFF;
            assertTrue(r > g && g > b,
                    String.format("Expected warm bronze ordering R > G > B for #%06X -> #%06X", color, adjusted));
        }
    }

    @Test
    void neutralBrightColorsFallbackToDeepSepiaInk() {
        for (int color : new int[]{0xFFFFFF, 0xAAAAAA}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 10.0,
                    String.format("Expected >= 10.0 contrast for #%06X -> #%06X", color, adjusted));
            assertTrue(CodexColorUtil.maxChannel(adjusted) <= CodexColorUtil.MAX_CHANNEL);
        }
    }

    @Test
    void brightChromaticColorsAchieveDeepInkContrastAgainstParchment() {
        for (int color : new int[]{0x55FFFF, 0x55FF55, 0xFF55FF, 0xFF5555}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 10.0,
                    String.format("Expected >= 10.0 contrast for #%06X -> #%06X", color, adjusted));
            assertTrue(CodexColorUtil.maxChannel(adjusted) <= CodexColorUtil.MAX_CHANNEL,
                    String.format("Expected max channel <= %d for #%06X -> #%06X",
                            CodexColorUtil.MAX_CHANNEL, color, adjusted));
        }
    }

    @Test
    void alreadyDeepInkColorsArePreservedUnchanged() {
        for (int color : new int[]{0x21140C, 0x0C222C, 0x2C0A0A, 0x000000}) {
            assertEquals(color, CodexColorUtil.ensureParchmentContrast(color),
                    String.format("Expected deep ink color #%06X to remain unchanged", color));
        }
    }
}
