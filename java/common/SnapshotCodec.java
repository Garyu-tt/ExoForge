// SPDX-License-Identifier: GPL-3.0-or-later
package exoforge.registry;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class SnapshotCodec {
    public record Row(int id, String key) {}
    private static final int MAX_COUNT = 1_000_000, MAX_KEY = 4096, MAX_BYTES = 64*1024*1024;
    public static byte[] encode(List<Row> rows) throws IOException {
        if (rows.size() > MAX_COUNT) throw new IOException("Too many block states");
        var ids = new HashSet<Integer>();
        var keys = new HashSet<String>();
        var buffer = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(buffer)) {
            out.writeBytes("RBR1"); out.writeInt(rows.size());
            for (Row row : rows) {
                byte[] raw = row.key().getBytes(StandardCharsets.UTF_8);
                if (row.id() < 0 || raw.length == 0 || raw.length > MAX_KEY ||
                    !row.key().contains(":") || row.key().chars().anyMatch(c -> c < 32 || c == 127) ||
                    !ids.add(row.id()) || !keys.add(row.key())) throw new IOException("Invalid or duplicate row");
                if (buffer.size() + 6L + raw.length > MAX_BYTES) throw new IOException("Snapshot too large");
                out.writeInt(row.id()); out.writeShort(raw.length); out.write(raw);
            }
        }
        return buffer.toByteArray();
    }
    public static void writeAtomic(Path destination, byte[] data) throws IOException {
        Path parent = destination.toAbsolutePath().getParent();
        Path tmp = Files.createTempFile(parent, ".exoforge-", ".tmp");
        try {
            Files.write(tmp, data);
            Files.move(tmp, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
    public static void main(String[] args) throws IOException {
        if (args.length != 1) throw new IllegalArgumentException("Provide output path for synthetic fixture");
        var rows = List.of(
            new Row(0, "minecraft:air"),
            new Row(70001, "example:machine[active=true,facing=north]"),
            new Row(900000, "example:pipe[axis=y]"));
        writeAtomic(Path.of(args[0]), encode(rows));
        try {
            encode(List.of(new Row(1, "a:b"), new Row(1, "a:c")));
            throw new AssertionError("Duplicate accepted");
        } catch (IOException expected) {}
    }
}
