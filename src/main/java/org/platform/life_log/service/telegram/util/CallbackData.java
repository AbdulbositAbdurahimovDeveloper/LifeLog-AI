package org.platform.life_log.service.telegram.util;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public record CallbackData(String prefix, List<String> args) {

    private static final String SEPARATOR = ":";
    private static final int MAX_BYTES = 64;

    public static CallbackData of(String prefix, Object... args) {
        List<String> values = Arrays.stream(args).map(String::valueOf).toList();
        if (Stream.concat(Stream.of(prefix), values.stream()).anyMatch(v -> v.contains(SEPARATOR))) {
            throw new IllegalArgumentException("Callback data part must not contain ':'. prefix=" + prefix);
        }
        return new CallbackData(prefix, values);
    }

    public static CallbackData parse(String raw) {
        String[] parts = raw.split(SEPARATOR, -1);
        return new CallbackData(parts[0], List.of(parts).subList(1, parts.length));
    }

    public String encode() {
        String raw = String.join(SEPARATOR, Stream.concat(Stream.of(prefix), args.stream()).toList());
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new IllegalArgumentException("Callback data over " + MAX_BYTES + " bytes. prefix=" + prefix);
        }
        return raw;
    }

    public String arg(int i) {
        return args.get(i);
    }

    public long longArg(int i) {
        return Long.parseLong(arg(i));
    }

    public int intArg(int i) {
        return Integer.parseInt(arg(i));
    }
}
