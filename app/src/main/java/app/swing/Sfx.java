package app.swing;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Synthesized sound engine with pooled background playback (prevents thread explosion)
 * and harmonic-enriched cues across all modes.
 */
public class Sfx {
    public static final int GRAB = 0, STAR = 1, CRASH = 2, WIN = 3, CUB = 4;
    public static final int SHOOT = 5, JUMP = 6, BOOST = 7, BOSS_HIT = 8, COIN = 9, PORTAL = 10, DASH = 11;
    public static final int COUNT = 12;

    public volatile boolean muted;
    private final short[][] bufs = new short[COUNT][];
    private static final int RATE = 22050;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);

    public Sfx() {
        bufs[GRAB] = sweep(480, 760, 0.075f, 0.32f, true);
        bufs[STAR] = chord(new float[]{880, 1320, 1760}, 0.14f, 0.30f);
        bufs[CRASH] = noiseDrop(0.35f);
        bufs[WIN] = tone(new float[]{523, 659, 784, 1046}, 0.42f, 0.34f);
        bufs[CUB] = tone(new float[]{659, 784, 988, 1319, 1568}, 0.50f, 0.34f);
        bufs[SHOOT] = sweep(960, 320, 0.08f, 0.28f, false);
        bufs[JUMP] = sweep(280, 620, 0.09f, 0.28f, true);
        bufs[BOOST] = sweep(400, 1180, 0.16f, 0.34f, true);
        bufs[BOSS_HIT] = noiseDrop(0.18f);
        bufs[COIN] = tone(new float[]{988, 1319}, 0.12f, 0.28f);
        bufs[PORTAL] = sweep(1200, 480, 0.20f, 0.30f, true);
        bufs[DASH] = sweep(680, 1360, 0.11f, 0.30f, false);
    }

    static short[] tone(float[] freqs, float dur, float vol) {
        int n = (int) (RATE * dur); short[] b = new short[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) n; int seg = Math.min(freqs.length - 1, (int) (t * freqs.length));
            float env = (float) Math.min(1f, Math.min(i / 180f, (n - i) / 700f));
            double s = Math.sin(2 * Math.PI * freqs[seg] * i / RATE)
                + 0.25 * Math.sin(4 * Math.PI * freqs[seg] * i / RATE);
            b[i] = (short) (Math.max(-1.0, Math.min(1.0, s * 0.8)) * 32767 * vol * env);
        }
        return b;
    }

    static short[] chord(float[] freqs, float dur, float vol) {
        int n = (int) (RATE * dur); short[] b = new short[n];
        for (int i = 0; i < n; i++) {
            float env = (float) Math.min(1f, Math.min(i / 140f, (n - i) / 800f));
            double sum = 0;
            for (float f : freqs) sum += Math.sin(2 * Math.PI * f * i / RATE);
            b[i] = (short) ((sum / freqs.length) * 32767 * vol * env);
        }
        return b;
    }

    static short[] sweep(float f0, float f1, float dur, float vol, boolean sine) {
        int n = (int) (RATE * dur); short[] b = new short[n]; double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            float f = f0 + (f1 - f0) * t;
            ph += 2 * Math.PI * f / RATE;
            float env = (float) Math.min(1f, Math.min(i / 120f, (n - i) / 450f));
            double w = sine ? Math.sin(ph) : (Math.sin(ph) >= 0 ? 0.65 : -0.65);
            b[i] = (short) (w * 32767 * vol * env);
        }
        return b;
    }

    static short[] noiseDrop(float dur) {
        int n = (int) (RATE * dur); short[] b = new short[n]; java.util.Random r = new java.util.Random(1); double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n; ph += 2 * Math.PI * (300 - 220 * t) / RATE;
            double v = Math.sin(ph) * 0.6 + (r.nextDouble() - 0.5) * 0.8;
            b[i] = (short) (v * 32767 * 0.35 * (1 - t));
        }
        return b;
    }

    public void play(final int id) {
        if (muted || id < 0 || id >= COUNT) return;
        final short[] d = bufs[id];
        try {
            pool.execute(() -> {
                AudioTrack tr = null;
                try {
                    tr = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(d.length * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
                    tr.write(d, 0, d.length); tr.play();
                    Thread.sleep(d.length * 1000L / RATE + 60);
                } catch (Throwable ignored) {
                } finally { try { if (tr != null) tr.release(); } catch (Throwable ignored) {} }
            });
        } catch (Throwable ignored) {}
    }
}
