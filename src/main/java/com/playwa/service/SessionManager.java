package com.playwa.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Properties;

public class SessionManager {
    private static final String KEY_USERNAME = "username";
    private static final Path SESSION_PATH = Paths.get(
            System.getProperty("user.home"),
            ".playwa",
            "session.properties"
    );

    public static void saveSession(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        try {
            Files.createDirectories(SESSION_PATH.getParent());
            Properties props = new Properties();
            props.setProperty(KEY_USERNAME, normalized);
            try (OutputStream out = Files.newOutputStream(SESSION_PATH)) {
                props.store(out, "PlayWa Active Session");
            }
        } catch (IOException e) {
            System.err.println("Gagal menyimpan sesi ke " + SESSION_PATH + ": " + e.getMessage());
        }
    }

    public static String loadSavedUsername() {
        if (!Files.exists(SESSION_PATH)) {
            return null;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(SESSION_PATH)) {
            props.load(in);
            String username = props.getProperty(KEY_USERNAME);
            return (username == null || username.isBlank()) ? null : username.trim().toLowerCase(Locale.ROOT);
        } catch (IOException e) {
            System.err.println("Gagal membaca sesi dari " + SESSION_PATH + ": " + e.getMessage());
            return null;
        }
    }

    public static void clearSession() {
        try {
            Files.deleteIfExists(SESSION_PATH);
        } catch (IOException e) {
            System.err.println("Gagal menghapus sesi dari " + SESSION_PATH + ": " + e.getMessage());
        }
    }
}