package com.rpglore.codex;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodexColorUtilTest {

    @Test
    void goldAndYellowDarkenToReadableWarmBronzeWithHighContrast() {
        for (int color : new int[]{0xFFD700, 0xFFFF55, 0xFFAA00}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 4.5,
                    String.format("Expected >= 4.5 contrast for #%06X -> #%06X", color, adjusted));

            int r = (adjusted >> 16) & 0xFF;
            int g = (adjusted >> 8) & 0xFF;
            int b = adjusted & 0xFF;
            assertTrue(r > g && g > b,
                    String.format("Expected warm bronze ordering R > G > B for #%06X -> #%06X", color, adjusted));
        }
    }

    @Test
    void neutralBrightColorsFallbackToDarkSepiaInk() {
        for (int color : new int[]{0xFFFFFF, 0xAAAAAA}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 4.5,
                    String.format("Expected >= 4.5 contrast for #%06X -> #%06X", color, adjusted));
        }
    }

    @Test
    void brightChromaticColorsMeetWcagContrastAgainstParchment() {
        for (int color : new int[]{0x55FFFF, 0x55FF55, 0xFF55FF, 0xFF5555}) {
            int adjusted = CodexColorUtil.ensureParchmentContrast(color);
            assertTrue(CodexColorUtil.contrastAgainstParchment(adjusted) >= 4.5,
                    String.format("Expected >= 4.5 contrast for #%06X -> #%06X", color, adjusted));
        }
    }

    @Test
    void alreadyDarkColorsArePreservedUnchanged() {
        for (int color : new int[]{0x352416, 0x1A4A6B, 0x8B0000, 0x000000}) {
            assertEquals(color, CodexColorUtil.ensureParchmentContrast(color),
                    String.format("Expected dark color #%06X to remain unchanged", color));
        }
    }
}
