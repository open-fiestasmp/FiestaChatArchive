package com.fiesta.chatarchive;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.logging.Logger;

public final class ArchiveTest {
    public static void main(String[] args) throws Exception {
        if (!"op".equals(ChatArchivePlugin.auditRoot("/minecraft:op Example"))) {
            throw new AssertionError("Administrative command was not audited");
        }
        for (String command : new String[] {"/msg Example secret", "/login password", "/teammsg hello"}) {
            if (ChatArchivePlugin.auditRoot(command) != null) throw new AssertionError(command);
        }

        Path directory = Files.createTempDirectory("fiesta-chat-test");
        Path archive = directory.resolve("public.jsonl");
        try {
            try (PublicArchive writer = new PublicArchive(archive, Logger.getAnonymousLogger())) {
                writer.record("Example", "hello");
            }
            String content = Files.readString(archive);
            if (!content.contains("\"sender\":\"Example\"") || !content.contains("\"message\":\"hello\"")) {
                throw new AssertionError(content);
            }
            if (!Files.getPosixFilePermissions(archive).equals(PosixFilePermissions.fromString("rw-------"))) {
                throw new AssertionError("Archive permissions are too broad");
            }
        } finally {
            Files.deleteIfExists(archive);
            Files.deleteIfExists(directory);
        }
        System.out.println("Archive checks passed.");
    }
}
