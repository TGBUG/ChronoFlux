package com.chronoflux.core;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.zip.CRC32;

/**
 * Compact, shareable representation of action settings ("时序码").
 *
 * <p>Only actions are encoded: enabled flags and the three domain coefficients. Sampling,
 * limits and the world clock stay local. The payload is versioned, checksummed and written
 * as URL-safe Base64, so it can travel through chat, a config file or a clipboard.
 *
 * <p>Version 2 added EAT and CRAFT. Version-1 codes produced by ChronoFlux 3.0 still decode;
 * the two new actions receive their defaults.
 */
public final class ActionCodec {
    public static final String PREFIX = "CFX1-";
    /** A code longer than this is treated as "absurdly long" and rejected by callers. */
    public static final int MAX_CODE_LENGTH = 512;
    private static final int VERSION = 2;
    private static final int LEGACY_VERSION = 1;
    private static final int ACTION_COUNT = ActionType.ALL.length;
    private static final int LEGACY_ACTION_COUNT = 18;
    private static final int SCALE = 1000;
    private static final int MIN_QUANTIZED = -8_388_608;
    private static final int MAX_QUANTIZED = 8_388_607;

    private ActionCodec() {
    }

    public static String encode(boolean[] enabled, double[][] coefficients) {
        if (enabled == null || coefficients == null
            || enabled.length != ACTION_COUNT || coefficients.length != ACTION_COUNT) {
            throw new IllegalArgumentException("Expected " + ACTION_COUNT + " actions");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(200);
        out.write('C');
        out.write('F');
        out.write(VERSION);
        out.write(ACTION_COUNT);
        for (int i = 0; i < ACTION_COUNT; i++) {
            out.write(enabled[i] ? 1 : 0);
            for (int domain = 0; domain < 3; domain++) {
                writeInt24(out, quantize(coefficients[i][domain]));
            }
        }
        byte[] body = out.toByteArray();
        CRC32 crc = new CRC32();
        crc.update(body, 0, body.length);
        long checksum = crc.getValue();
        for (int shift = 24; shift >= 0; shift -= 8) {
            out.write((int) (checksum >>> shift) & 0xFF);
        }
        String code = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
        if (code.length() > MAX_CODE_LENGTH) {
            throw new IllegalStateException("时序码过长（" + code.length() + " 字符，上限 " + MAX_CODE_LENGTH + "）");
        }
        return code;
    }

    public static Decoded decode(String input) {
        if (input == null) {
            throw new IllegalArgumentException("时序码为空");
        }
        String code = input.trim().replaceAll("\\s+", "");
        if (!code.startsWith(PREFIX)) {
            throw new IllegalArgumentException("缺少 " + PREFIX + " 前缀");
        }
        if (code.length() > MAX_CODE_LENGTH) {
            throw new IllegalArgumentException("时序码过长");
        }
        byte[] bytes;
        try {
            bytes = Base64.getUrlDecoder().decode(code.substring(PREFIX.length()).getBytes(StandardCharsets.US_ASCII));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("时序码不是有效的 Base64URL", e);
        }
        if (bytes.length < 8 || bytes[0] != 'C' || bytes[1] != 'F') {
            throw new IllegalArgumentException("时序码长度错误");
        }
        int version = bytes[2] & 0xFF;
        int storedCount = bytes[3] & 0xFF;
        int expectedCount;
        if (version == VERSION) {
            expectedCount = ACTION_COUNT;
        } else if (version == LEGACY_VERSION) {
            expectedCount = LEGACY_ACTION_COUNT;
        } else {
            throw new IllegalArgumentException("时序码版本不匹配");
        }
        if (storedCount != expectedCount) {
            throw new IllegalArgumentException("时序码动作数量不匹配");
        }
        int expectedBytes = 4 + expectedCount * (1 + 3 * 3) + 4;
        if (bytes.length != expectedBytes) {
            throw new IllegalArgumentException("时序码长度错误");
        }
        CRC32 crc = new CRC32();
        crc.update(bytes, 0, bytes.length - 4);
        long stored = ((long) (bytes[bytes.length - 4] & 0xFF) << 24)
            | ((long) (bytes[bytes.length - 3] & 0xFF) << 16)
            | ((long) (bytes[bytes.length - 2] & 0xFF) << 8)
            | (bytes[bytes.length - 1] & 0xFF);
        if (crc.getValue() != stored) {
            throw new IllegalArgumentException("时序码校验失败（可能复制不完整）");
        }

        boolean[] enabled = new boolean[ACTION_COUNT];
        double[][] coefficients = new double[ACTION_COUNT][3];
        // New actions start with their defaults, then the version's payload overwrites the
        // matching prefix. This keeps 3.0-era 18-action codes fully usable.
        for (int i = LEGACY_ACTION_COUNT; i < ACTION_COUNT; i++) {
            ActionType type = ActionType.ALL[i];
            enabled[i] = true;
            for (int domain = 0; domain < 3; domain++) {
                coefficients[i][domain] = type.defaultCoefficient(Domain.values()[domain]);
            }
        }
        int offset = 4;
        for (int i = 0; i < expectedCount; i++) {
            enabled[i] = (bytes[offset++] & 1) != 0;
            for (int domain = 0; domain < 3; domain++) {
                int raw = readInt24(bytes, offset);
                offset += 3;
                coefficients[i][domain] = Math.max(-50.0, Math.min(50.0, raw / (double) SCALE));
            }
        }
        return new Decoded(enabled, coefficients);
    }

    private static int quantize(double value) {
        long scaled = Math.round(value * SCALE);
        return (int) Math.max(MIN_QUANTIZED, Math.min(MAX_QUANTIZED, scaled));
    }

    private static void writeInt24(ByteArrayOutputStream out, int value) {
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }

    private static int readInt24(byte[] bytes, int offset) {
        int value = ((bytes[offset] & 0xFF) << 16) | ((bytes[offset + 1] & 0xFF) << 8) | (bytes[offset + 2] & 0xFF);
        if ((value & 0x800000) != 0) {
            value |= 0xFF000000;
        }
        return value;
    }

    public record Decoded(boolean[] enabled, double[][] coefficients) {
        public Decoded {
            enabled = Arrays.copyOf(enabled, enabled.length);
        }
    }
}
