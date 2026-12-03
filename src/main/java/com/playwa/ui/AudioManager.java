package com.playwa.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

/**
 * Pemutar backsound (loop) untuk Play W.A.
 * Format yang didukung javax.sound: WAV (PCM), AIFF, AU. MP3 tidak didukung bawaan JDK.
 * File ditaruh di src/main/resources/audio/ lalu dipanggil lewat path "/audio/nama.wav".
 */
public final class AudioManager {
    private static final Logger LOG = LoggerFactory.getLogger(AudioManager.class);

    private static Clip clip;
    private static String current;      // resource yang sedang diputar
    private static boolean muted;
    private static float volume = 0.6f; // 0.0 - 1.0

    private AudioManager() {}

    /** Putar lagu secara berulang. Kalau lagu yang sama sudah jalan, tidak di-restart. */
    public static synchronized void playLoop(String resource) {
        if (resource.equals(current) && clip != null) return;
        stop();
        try (InputStream raw = AudioManager.class.getResourceAsStream(resource)) {
            if (raw == null) { LOG.warn("File audio tidak ditemukan: {}", resource); return; }
            AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            clip = AudioSystem.getClip();
            clip.open(in);
            current = resource;
            applyVolume();
            if (!muted) clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            // audio gagal jangan sampai bikin game crash
            LOG.warn("Gagal memutar {}: {}", resource, e.toString());
            clip = null; current = null;
        }
    }

    public static synchronized void stop() {
        if (clip != null) { clip.stop(); clip.close(); clip = null; }
        current = null;
    }

    public static synchronized void setMuted(boolean m) {
        muted = m;
        if (clip == null) return;
        if (m) clip.stop(); else clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** Efek suara singkat (sekali putar), tidak mengganggu backsound. Contoh: playSfx("/audio/attack.wav") */
    public static void playSfx(String resource) {
        if (muted) return;
        try (InputStream raw = AudioManager.class.getResourceAsStream(resource)) {
            if (raw == null) { LOG.warn("File audio tidak ditemukan: {}", resource); return; }
            AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            Clip fx = AudioSystem.getClip();
            fx.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) fx.close(); });
            fx.open(in);
            if (fx.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) fx.getControl(FloatControl.Type.MASTER_GAIN);
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), (float) (20.0 * Math.log10(Math.max(0.0001, volume))))));
            }
            fx.start();
        } catch (Exception e) {
            LOG.warn("Gagal memutar efek {}: {}", resource, e.toString());
        }
    }

    public static synchronized boolean isMuted() { return muted; }

    public static synchronized void setVolume(float v) {
        volume = Math.max(0f, Math.min(1f, v));
        applyVolume();
    }

    private static void applyVolume() {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = volume <= 0.0001f ? gain.getMinimum() : (float) (20.0 * Math.log10(volume));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }
}