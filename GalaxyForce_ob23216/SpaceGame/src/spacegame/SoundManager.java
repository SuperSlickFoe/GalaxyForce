package spacegame;

import javax.sound.sampled.*;
import java.io.File;

// handles all game audio -- procedural sfx and streamed music tracks
public class SoundManager {

    private static final int SR = 22050;
    private static boolean enabled = true;


    private static volatile boolean menuMusicRunning = false;
    private static volatile SourceDataLine menuLine;
    private static Thread menuMusicThread;

    public static void playMenuMusic(String filePath) {
        stopMenuMusic();
        menuMusicRunning = true;

        menuMusicThread = new Thread(() -> {
            while (menuMusicRunning) {
                try {
                    AudioInputStream raw = AudioSystem.getAudioInputStream(new File(filePath));
                    AudioFormat base = raw.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(), 16, base.getChannels(),
                            base.getChannels() * 2, base.getSampleRate(), false);

                    AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw);
                    menuLine = AudioSystem.getSourceDataLine(pcm);
                    menuLine.open(pcm);
                    menuLine.start();

                    byte[] buf = new byte[4096];
                    int n;
                    while (menuMusicRunning && (n = decoded.read(buf, 0, buf.length)) != -1)
                        menuLine.write(buf, 0, n);

                    menuLine.stop();
                    menuLine.close();
                    menuLine = null;
                    decoded.close(); raw.close();

                } catch (Exception e) { break; }
            }
        });
        menuMusicThread.setDaemon(true);
        menuMusicThread.start();
    }

    public static void stopMenuMusic() {
        menuMusicRunning = false;
        SourceDataLine l = menuLine;
        if (l != null) { l.stop(); l.flush(); }
    }


    private static volatile boolean ultimateMusicRunning = false;
    private static volatile SourceDataLine ultimateLine;
    private static Thread ultimateMusicThread;

    // yeah copy paste of the one above, sue me
    public static void playUltimateMusic(String filePath) {
        stopUltimateMusic();
        ultimateMusicRunning = true;

        ultimateMusicThread = new Thread(() -> {
            while (ultimateMusicRunning) {
                try {
                    AudioInputStream raw = AudioSystem.getAudioInputStream(new File(filePath));
                    AudioFormat base = raw.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(), 16, base.getChannels(),
                            base.getChannels() * 2, base.getSampleRate(), false);

                    AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw);
                    ultimateLine = AudioSystem.getSourceDataLine(pcm);
                    ultimateLine.open(pcm);

                    // crank it up a little for the form
                    if (ultimateLine.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl vol = (FloatControl) ultimateLine.getControl(FloatControl.Type.MASTER_GAIN);
                        vol.setValue(Math.min(vol.getMaximum(), vol.getValue() + 6.0f));
                    }

                    ultimateLine.start();

                    byte[] buf = new byte[4096];
                    int n;
                    while (ultimateMusicRunning && (n = decoded.read(buf, 0, buf.length)) != -1)
                        ultimateLine.write(buf, 0, n);

                    ultimateLine.stop();
                    ultimateLine.close();
                    ultimateLine = null;
                    decoded.close(); raw.close();

                } catch (Exception e) { break; }
            }
        });
        ultimateMusicThread.setDaemon(true);
        ultimateMusicThread.start();
    }

    public static void stopUltimateMusic() {
        ultimateMusicRunning = false;
        SourceDataLine l = ultimateLine;
        if (l != null) { l.stop(); l.flush(); }
    }


    // one shot wav, no loop
    public static void playWav(String filePath) {
        Thread t = new Thread(() -> {
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(new File(filePath));
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                clip.start();
                clip.addLineListener(e -> {
                    if (e.getType() == LineEvent.Type.STOP) clip.close();
                });
            } catch (Exception e) { /* cant play it, skip */ }
        });
        t.setDaemon(true);
        t.start();
    }


    private static volatile boolean gameMusicRunning = false;
    private static volatile SourceDataLine gameLine;
    private static Thread gameMusicThread;
    private static String gameMusicPath;

    // and another copy paste lol
    public static void playGameMusic(String filePath) {
        stopGameMusic();
        gameMusicPath = filePath;
        gameMusicRunning = true;

        gameMusicThread = new Thread(() -> {
            while (gameMusicRunning) {
                try {
                    AudioInputStream raw = AudioSystem.getAudioInputStream(new File(gameMusicPath));
                    AudioFormat base = raw.getFormat();

                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(), 16, base.getChannels(),
                            base.getChannels() * 2, base.getSampleRate(), false);

                    AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw);
                    gameLine = AudioSystem.getSourceDataLine(pcm);
                    gameLine.open(pcm);
                    gameLine.start();

                    byte[] buf = new byte[4096];
                    int n;
                    while (gameMusicRunning && (n = decoded.read(buf, 0, buf.length)) != -1)
                        gameLine.write(buf, 0, n);

                    gameLine.stop();
                    gameLine.close();
                    gameLine = null;
                    decoded.close(); raw.close();

                } catch (Exception e) { break; }
            }
        });
        gameMusicThread.setDaemon(true);
        gameMusicThread.start();
    }

    public static void stopGameMusic() {
        gameMusicRunning = false;
        SourceDataLine l = gameLine;
        if (l != null) { l.stop(); l.flush(); }
    }


    // vaydos theme -- volume driven by proximity each frame
    private static volatile boolean vaydosMusicRunning = false;
    private static volatile SourceDataLine vaydosLine;
    private static Thread vaydosMusicThread;

    public static void playVaydosMusic(String filePath) {
        stopVaydosMusic();
        vaydosMusicRunning = true;

        vaydosMusicThread = new Thread(() -> {
            while (vaydosMusicRunning) {
                try {
                    AudioInputStream raw = AudioSystem.getAudioInputStream(new File(filePath));
                    AudioFormat base = raw.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(), 16, base.getChannels(),
                            base.getChannels() * 2, base.getSampleRate(), false);

                    AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw);
                    vaydosLine = AudioSystem.getSourceDataLine(pcm);
                    vaydosLine.open(pcm);

                    // muted to start, setVaydosVolume handles the rest
                    if (vaydosLine.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl v = (FloatControl) vaydosLine.getControl(FloatControl.Type.MASTER_GAIN);
                        v.setValue(v.getMinimum());
                    }

                    vaydosLine.start();

                    byte[] buf = new byte[8192]; // bumped this up because it was cutting out on my machine
                    int n;
                    while (vaydosMusicRunning && (n = decoded.read(buf, 0, buf.length)) != -1)
                        vaydosLine.write(buf, 0, n);

                    vaydosLine.stop();
                    vaydosLine.close();
                    vaydosLine = null;
                    decoded.close(); raw.close();

                } catch (Exception e) { break; }
            }
        });
        vaydosMusicThread.setDaemon(true);
        vaydosMusicThread.start();
    }

    public static void setVaydosVolume(float gainDb) {
        SourceDataLine l = vaydosLine;
        if (l == null) return;
        if (!l.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl ctrl = (FloatControl) l.getControl(FloatControl.Type.MASTER_GAIN);
        ctrl.setValue(Math.max(ctrl.getMinimum(), Math.min(ctrl.getMaximum(), gainDb)));
    }

    public static void stopVaydosMusic() {
        vaydosMusicRunning = false;
        SourceDataLine l = vaydosLine;
        if (l != null) { l.stop(); l.flush(); }
    }


    private static volatile boolean gameOverMusicRunning = false;
    private static volatile SourceDataLine gameOverLine;
    private static Thread gameOverMusicThread;

    public static void playGameOverMusic(String filePath) {
        stopGameOverMusic();
        gameOverMusicRunning = true;

        gameOverMusicThread = new Thread(() -> {
            while (gameOverMusicRunning) {
                try {
                    AudioInputStream raw = AudioSystem.getAudioInputStream(new File(filePath));
                    AudioFormat base = raw.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(), 16, base.getChannels(),
                            base.getChannels() * 2, base.getSampleRate(), false);

                    AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw);
                    gameOverLine = AudioSystem.getSourceDataLine(pcm);
                    gameOverLine.open(pcm);
                    gameOverLine.start();

                    byte[] buf = new byte[4096];
                    int n;
                    while (gameOverMusicRunning && (n = decoded.read(buf, 0, buf.length)) != -1)
                        gameOverLine.write(buf, 0, n);

                    gameOverLine.stop();
                    gameOverLine.close();
                    gameOverLine = null;
                    decoded.close(); raw.close();

                } catch (Exception e) { break; }
            }
        });
        gameOverMusicThread.setDaemon(true);
        gameOverMusicThread.start();
    }

    public static void stopGameOverMusic() {
        gameOverMusicRunning = false;
        SourceDataLine l = gameOverLine;
        if (l != null) { l.stop(); l.flush(); }
    }


    public static void setEnabled(boolean b) { enabled = b; }

    private static void play(byte[] data) {
        if (!enabled) return;
        Thread t = new Thread(() -> {
            try {
                AudioFormat fmt = new AudioFormat(SR, 8, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
                line.open(fmt, data.length);
                line.start();
                line.write(data, 0, data.length);
                line.drain();
                line.close();
            } catch (Exception e) { /* audio might not work on all systems */ }
        });
        t.setDaemon(true);
        t.start();
    }

    public static void playShoot() {
        int len = (int)(SR * 0.08);
        byte[] d = new byte[len];
        for (int i = 0; i < len; i++) {
            double t = (double) i / SR;
            double freq = 900.0 - t * 4000.0;
            if (freq < 80) freq = 80;
            // double freq2 = freq * 1.5; // tried harmonics, sounded too busy
            d[i] = (byte)(Math.sin(2 * Math.PI * freq * t) * 55 * (1.0 - (double)i/len));
        }
        play(d);
    }

    public static void playExplosion() {
        int len = (int)(SR * 0.28);
        byte[] d = new byte[len];
        java.util.Random r = new java.util.Random(77);
        for (int i = 0; i < len; i++) {
            double fade = 1.0 - (double)i / len;
            d[i] = (byte)((r.nextDouble() * 2 - 1) * 95 * fade);
        }
        play(d);
    }

    public static void playShieldHit() {
        int len = (int)(SR * 0.14);
        byte[] d = new byte[len];
        for (int i = 0; i < len; i++) {
            double t = (double) i / SR;
            double fade = 1.0 - (double)i/len;
            d[i] = (byte)((Math.sin(2*Math.PI*440*t) + Math.sin(2*Math.PI*660*t)) * 38 * fade);
        }
        play(d);
    }

    public static void playPowerUp() {
        int len = (int)(SR * 0.22);
        byte[] d = new byte[len];
        for (int i = 0; i < len; i++) {
            double t = (double) i / SR;
            double freq = 300 + (double)i / len * 900;
            d[i] = (byte)(Math.sin(2 * Math.PI * freq * t) * 65 * (0.7 + (double)i/len*0.3));
        }
        play(d);
    }

    // 3 note ascending jingle
    public static void playLevelUp() {
        int noteLen = (int)(SR * 0.18);
        byte[] d = new byte[noteLen * 3];
        double[] freqs = { 440, 554, 660 };

        for (int note = 0; note < 3; note++) {
            for (int i = 0; i < noteLen; i++) {
                double t = (double) i / SR;
                double fade = 1.0 - (double)i / noteLen;
                d[note * noteLen + i] = (byte)(Math.sin(2 * Math.PI * freqs[note] * t) * 70 * fade);
            }
        }
        play(d);
    }

    // TODO: maybe make this longer, felt kinda short when i tested it
    public static void playDeath() {
        int len = (int)(SR * 0.55);
        byte[] d = new byte[len];
        java.util.Random r = new java.util.Random(42);
        for (int i = 0; i < len; i++) {
            double t    = (double) i / SR;
            double fade = 1.0 - (double)i / len;
            double noise = (r.nextDouble() * 2 - 1) * 75;
            double tone  = Math.sin(2 * Math.PI * 120 * t) * 45;
            d[i] = (byte)((noise + tone) * fade);
        }
        play(d);
    }
}
