package com.chronoflux.core;

import com.chronoflux.config.ChronoConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ActionCodecTest {
    @Test
    void roundTripsAllActionsWithinQuantization() {
        int count = ActionType.ALL.length;
        boolean[] enabled = new boolean[count];
        double[][] coefficients = new double[count][3];
        for (int i = 0; i < count; i++) {
            ActionType type = ActionType.ALL[i];
            enabled[i] = i % 3 != 0;
            coefficients[i][0] = type.defaultCoefficient(Domain.MOB);
            coefficients[i][1] = type.defaultCoefficient(Domain.BLOCK);
            coefficients[i][2] = type.defaultCoefficient(Domain.WORLD);
        }
        coefficients[0][0] = 12.345;
        coefficients[1][1] = -0.125;
        String code = ActionCodec.encode(enabled, coefficients);
        assertTrue(code.startsWith(ActionCodec.PREFIX));
        assertTrue(code.length() < 300, "时序码应保持紧凑，实际 " + code.length());
        ActionCodec.Decoded decoded = ActionCodec.decode(code);
        for (int i = 0; i < count; i++) {
            assertEquals(enabled[i], decoded.enabled()[i]);
            for (int d = 0; d < 3; d++) {
                assertEquals(coefficients[i][d], decoded.coefficients()[i][d], 0.001);
            }
        }
    }

    @Test
    void toleratesWhitespaceButRejectsBrokenChecksums() {
        int count = ActionType.ALL.length;
        boolean[] enabled = new boolean[count];
        java.util.Arrays.fill(enabled, true);
        double[][] coefficients = new double[count][3];
        for (int i = 0; i < count; i++) {
            coefficients[i][0] = 0.1;
            coefficients[i][1] = 0.2;
            coefficients[i][2] = 0.3;
        }
        String code = ActionCodec.encode(enabled, coefficients);
        assertDoesNotThrow(() -> ActionCodec.decode("  " + code.substring(0, 20) + "\n" + code.substring(20)));
        char last = code.charAt(code.length() - 1);
        String broken = code.substring(0, code.length() - 1) + (last == 'A' ? 'B' : 'A');
        assertThrows(IllegalArgumentException.class, () -> ActionCodec.decode(broken));
    }

    @Test
    void slotsNormalizeToFour() {
        ChronoConfig config = new ChronoConfig();
        config.actionSlots = new java.util.ArrayList<>();
        config.actionSlots.add("x".repeat(ActionCodec.MAX_CODE_LENGTH + 10));
        config.activeActionSlot = 99;
        config.normalize();
        assertEquals(4, config.actionSlots.size());
        assertTrue(config.actionSlots.get(0).isEmpty());
        assertEquals(3, config.activeActionSlot);
    }
}
