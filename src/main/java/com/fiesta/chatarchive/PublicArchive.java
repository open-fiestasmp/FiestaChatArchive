package com.fiesta.chatarchive;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

final class PublicArchive implements AutoCloseable {
    private final ArrayBlockingQueue<String> entries = new ArrayBlockingQueue<>(4096);
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean warned = new AtomicBoolean();
    private final Gson gson = new Gson();
    private final Logger logger;
    private final FileChannel channel;
    private final Thread worker;

    PublicArchive(Path path, Logger logger) throws IOException {
        this.logger = logger;
        Files.createDirectories(path.getParent());
        if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) {
            Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        }
        if (Files.isSymbolicLink(path)) throw new IOException("Archive must not be a symbolic link");
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
        channel = FileChannel.open(path, StandardOpenOption.WRITE, StandardOpenOption.APPEND, LinkOption.NOFOLLOW_LINKS);
        worker = new Thread(this::writeEntries, "fiesta-public-chat-archive");
        worker.setDaemon(true);
        worker.start();
    }

    void record(String sender, String message) {
        if (!running.get()) return;
        Map<String, String> entry = new LinkedHashMap<>();
        entry.put("time_utc", Instant.now().toString());
        entry.put("sender", sender);
        entry.put("message", message);
        if (!entries.offer(gson.toJson(entry))) warnOnce("Public chat archive is full; an entry was dropped.");
    }

    private void warnOnce(String message) {
        if (warned.compareAndSet(false, true)) logger.warning(message);
    }

    private void writeEntries() {
        try {
            while (running.get() || !entries.isEmpty()) {
                String entry = entries.poll(250, TimeUnit.MILLISECONDS);
                if (entry == null) continue;
                ByteBuffer data = StandardCharsets.UTF_8.encode(entry + "\n");
                while (data.hasRemaining()) channel.write(data);
                channel.force(false);
            }
        } catch (IOException ex) {
            warnOnce("Public chat archive write failed: " + ex.getClass().getSimpleName());
            running.set(false);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                channel.close();
            } catch (IOException ex) {
                warnOnce("Public chat archive close failed.");
            }
        }
    }

    @Override public void close() {
        running.set(false);
        try {
            worker.join(5000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
