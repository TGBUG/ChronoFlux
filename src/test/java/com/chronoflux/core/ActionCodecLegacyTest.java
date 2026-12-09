package com.chronoflux.core;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionCodecLegacyTest {
    @Test
    void version1CodeWith18ActionsStillDecodes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write('C');
        out.write('F');
        out.write(1);
        out.write(18);
        for (int i = 0; i < 18; i++) {
            out.write(i % 2);
            for (int d = 0; d < 3; d++) {
                int value = (i + 1) * 100 + d;
                out.write((value >>> 16) & 0xFF);
                out.write((value >>> 8) & 0xFF);
                out.write(value & 0xFF);
            }
        }
        byte[] body = out.toByteArray();
        CRC32 crc = new CRC32();
        crc.update(body, 0, body.length);
        long checksum = crc.getValue();
        for (int shift = 24; shift >= 0; shift -= 8) {
            out.write((int) (checksum >>> shift) & 0xFF);
        }
        String code = ActionCodec.PREFIX + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(out.toByteArray());

        ActionCodec.Decoded decoded = ActionCodec.decode(code);
        assertEquals(ActionType.ALL.length, decoded.enabled().length);
        assertEquals(true, decoded.enabled()[ActionType.EAT.ordinal()]);
        assertEquals(true, decoded.enabled()[ActionType.CRAFT.ordinal()]);
        assertEquals(ActionType.EAT.defaultCoefficient(Domain.MOB),
            decoded.coefficients()[ActionType.EAT.ordinal()][0], 0.001);
        assertTrue(decoded.coefficients()[0][0] > 0);
    }
}
