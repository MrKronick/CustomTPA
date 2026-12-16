package ru.mcplugins.tpa.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RequestLogger {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final File folder;
    private final String prefix;
    private final String extension;
    private final int maxDays;
    private final Pattern filePattern;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CustomTPA-Log");
        thread.setDaemon(true);
        return thread;
    });
    private volatile LocalDate lastCleanup;

    public RequestLogger(File folder, String fileName, int maxDays) {
        this.folder = folder;
        this.maxDays = Math.max(1, maxDays);
        String clean = new File(fileName == null || fileName.isBlank() ? "tpa.log" : fileName).getName();
        int dot = clean.lastIndexOf('.');
        String base = dot > 0 ? clean.substring(0, dot) : clean;
        String ext = dot > 0 ? clean.substring(dot) : ".log";
        this.prefix = base.replaceAll("[^A-Za-z0-9._-]", "_");
        this.extension = ext.replaceAll("[^A-Za-z0-9.]", "_");
        this.filePattern = Pattern.compile("^" + Pattern.quote(prefix) + "-(\\d{4}-\\d{2}-\\d{2})" + Pattern.quote(extension) + "$");
        schedule(this::cleanup);
    }

    public void log(String message) {
        LocalDateTime now = LocalDateTime.now();
        String line = "[" + TIME_FORMAT.format(now) + "] " + message.replace('\n', ' ').replace('\r', ' ') + System.lineSeparator();
        File file = new File(folder, prefix + "-" + DATE_FORMAT.format(now) + extension);
        LocalDate today = now.toLocalDate();
        if (!today.equals(lastCleanup)) {
            schedule(this::cleanup);
        }
        schedule(() -> {
            try {
                Files.writeString(file.toPath(), line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ignored) {
            }
        });
    }

    public void close() {
        executor.shutdown();
        try {
            executor.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void schedule(Runnable task) {
        try {
            executor.execute(task);
        } catch (RejectedExecutionException ignored) {
        }
    }

    private void cleanup() {
        LocalDate today = LocalDate.now();
        lastCleanup = today;
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        LocalDate limit = today.minusDays(maxDays);
        for (File file : files) {
            Matcher matcher = filePattern.matcher(file.getName());
            if (!matcher.matches()) {
                continue;
            }
            try {
                LocalDate date = LocalDate.parse(matcher.group(1), DATE_FORMAT);
                if (date.isBefore(limit)) {
                    file.delete();
                }
            } catch (RuntimeException ignored) {
            }
        }
    }
}
