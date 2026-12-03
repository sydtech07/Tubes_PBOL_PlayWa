package com.playwa.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

public final class AudioManager {

    private static final Logger LOG =
            LoggerFactory.getLogger(AudioManager.class);

    private static final String LOBBY = "/audio/lobby.wav";
    private static final String BATTLE = "/audio/battle.wav";

    private static Clip clip;
    private static String current;
    private static float volume = 0.6f;

    // Selalu aktif saat program pertama kali dibuka.
    private static boolean menuMusicEnabled = true;
    private static boolean battleMusicEnabled = true;

    private AudioManager() {}

    public static synchronized void playLoop(String resource) {

        if (resource.equals(current) && clip != null) {
            applyCurrentTrackState();
            return;
        }

        stop();

        try (InputStream raw =
                     AudioManager.class.getResourceAsStream(resource)) {

            if (raw == null) {
                LOG.warn("File audio tidak ditemukan: {}", resource);
                return;
            }

            AudioInputStream in = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(raw)
            );

            clip = AudioSystem.getClip();
            clip.open(in);

            current = resource;

            applyVolume();
            applyCurrentTrackState();

        } catch (Exception e) {
            LOG.warn("Gagal memutar {}: {}", resource, e.toString());
            clip = null;
            current = null;
        }
    }

    public static synchronized void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }

        current = null;
    }

    public static synchronized void setMenuMusicEnabled(boolean enabled) {
        menuMusicEnabled = enabled;

        if (isMenuTrack(current)) {
            applyCurrentTrackState();
        }
    }

    public static synchronized void setBattleMusicEnabled(boolean enabled) {
        battleMusicEnabled = enabled;

        if (isBattleTrack(current)) {
            applyCurrentTrackState();
        }
    }

    public static boolean isMenuMusicEnabled() {
        return menuMusicEnabled;
    }

    public static boolean isBattleMusicEnabled() {
        return battleMusicEnabled;
    }

    private static boolean isMenuTrack(String resource) {
        return resource != null && resource.equals(LOBBY);
    }

    private static boolean isBattleTrack(String resource) {
        return resource != null && resource.equals(BATTLE);
    }

    private static boolean isCurrentTrackEnabled() {
        if (isMenuTrack(current)) {
            return menuMusicEnabled;
        }

        if (isBattleTrack(current)) {
            return battleMusicEnabled;
        }

        return true;
    }

    private static void applyCurrentTrackState() {
        if (clip == null) {
            return;
        }

        if (isCurrentTrackEnabled()) {
            if (!clip.isRunning()) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } else {
            clip.stop();
        }
    }

    public static void playSfx(String resource) {
        try (InputStream raw =
                     AudioManager.class.getResourceAsStream(resource)) {

            if (raw == null) {
                LOG.warn("File audio tidak ditemukan: {}", resource);
                return;
            }

            AudioInputStream in = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(raw)
            );

            Clip fx = AudioSystem.getClip();

            fx.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    fx.close();
                }
            });

            fx.open(in);

            if (fx.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) fx.getControl(
                        FloatControl.Type.MASTER_GAIN
                );

                float db = volume <= 0.0001f
                        ? gain.getMinimum()
                        : (float) (20.0 * Math.log10(volume));

                gain.setValue(Math.max(
                        gain.getMinimum(),
                        Math.min(gain.getMaximum(), db)
                ));
            }

            fx.start();

        } catch (Exception e) {
            LOG.warn("Gagal memutar efek {}: {}", resource, e.toString());
        }
    }

    public static synchronized void setVolume(float value) {
        volume = Math.max(0f, Math.min(1f, value));
        applyVolume();
    }

    private static void applyVolume() {
        if (clip == null ||
                !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }

        FloatControl gain = (FloatControl) clip.getControl(
                FloatControl.Type.MASTER_GAIN
        );

        float db = volume <= 0.0001f
                ? gain.getMinimum()
                : (float) (20.0 * Math.log10(volume));

        gain.setValue(Math.max(
                gain.getMinimum(),
                Math.min(gain.getMaximum(), db)
        ));
    }

    public static synchronized void resetMusicSettings() {
        menuMusicEnabled = true;
        battleMusicEnabled = true;

        if (isMenuTrack(current) || isBattleTrack(current)) {
            applyCurrentTrackState();
        }
    }
}