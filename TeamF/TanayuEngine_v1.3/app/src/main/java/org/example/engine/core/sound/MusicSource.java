package org.example.engine.core.sound;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import org.example.engine.core.Component;
import org.example.engine.assets.AssetStore;

/**
 * BGM用コンポーネント（MediaPlayer ベース）。
 * - ループ、フェードイン/アウト、クロスフェード、PlayOnStart
 * - 長尺音源向け（mp3/m4a/aac推奨）
 */
public class MusicSource extends Component {

    private String clipKey;          // AssetStoreのMediaキー
    private boolean loop = true;
    private boolean playOnStart = false;

    private double baseVolume = 1.0; // 0..1（フェードの上限）
    private double rate = 1.0;       // 0.5..2.0 目安

    private MediaPlayer current;
    private MediaPlayer next;

    // フェード単体
    private boolean fadingIn = false, fadingOut = false;
    private double fadeInDur = 0, fadeInT = 0;
    private double fadeOutDur = 0, fadeOutT = 0;

    // クロスフェード
    private boolean crossfading = false;
    private double crossDur = 0, crossT = 0;

    public MusicSource() {}
    public MusicSource(String clipKey) { this.clipKey = clipKey; }

    // ---- Fluent API ----
    public MusicSource setClipKey(String key) { this.clipKey = key; return this; }
    public MusicSource setLoop(boolean v) { this.loop = v; if (current != null) current.setCycleCount(v ? MediaPlayer.INDEFINITE : 1); return this; }
    public MusicSource setPlayOnStart(boolean v) { this.playOnStart = v; return this; }
    public MusicSource setVolume(double v) { this.baseVolume = clamp01(v); applyVolumes(); return this; }
    public MusicSource setRate(double v) { this.rate = clamp(v, 0.5, 2.0); if (current != null) current.setRate(this.rate); if (next != null) next.setRate(this.rate); return this; }

    public double getVolume() { return baseVolume; }
    public boolean isPlaying() { return current != null && current.getStatus() == MediaPlayer.Status.PLAYING; }

    // ---- Lifecycle ----
    @Override public void onStart() { if (playOnStart && clipKey != null) play(0.0); }
    @Override public void onDestroy() { stopNow(); }

    // ---- Controls ----
    /** 再生（fadeInSec=0で即時） */
    public void play(double fadeInSec) {
        if (clipKey == null) throw new IllegalStateException("clipKey is null");
        Media m = requireMedia(clipKey);
        stopNow();
        current = makePlayer(m);
        current.setVolume(0.0);
        current.play();

        if (fadeInSec > 0) startFadeIn(fadeInSec);
        else { current.setVolume(baseVolume); clearFades(); }
    }

    /** 別曲へクロスフェード */
    public void crossfadeTo(String nextKey, double seconds) {
        if (nextKey == null) throw new IllegalArgumentException("nextKey is null");
        if (current == null) { this.clipKey = nextKey; play(seconds); return; }
        if (nextKey.equals(this.clipKey)) return;

        Media m = requireMedia(nextKey);
        this.clipKey = nextKey;

        dispose(next);
        next = makePlayer(m);
        next.setVolume(0.0);
        next.play();

        crossfading = true;
        crossDur = Math.max(0.0, seconds);
        crossT = 0.0;
        fadingIn = fadingOut = false;
    }

    /** フェードアウトして停止 */
    public void stop(double fadeOutSec) {
        if (current == null) return;
        if (fadeOutSec <= 0) { stopNow(); return; }
        clearCrossfade();
        startFadeOut(fadeOutSec);
    }

    /** 即停止・解放 */
    public void stopNow() {
        clearFades();
        clearCrossfade();
        dispose(current);
        dispose(next);
        current = next = null;
    }

    public void pause() { if (current != null) current.pause(); }
    public void resume() { if (current != null) current.play(); }

    // ---- Update ----
    @Override
    public void onUpdate(double dt) {
        // 単体フェード
        if (current != null && (fadingIn || fadingOut)) {
            if (fadingIn) {
                fadeInT += dt;
                double t = (fadeInDur <= 0) ? 1.0 : clamp01(fadeInT / fadeInDur);
                current.setVolume(baseVolume * t);
                if (t >= 1.0) fadingIn = false;
            }
            if (fadingOut) {
                fadeOutT += dt;
                double t = (fadeOutDur <= 0) ? 1.0 : clamp01(fadeOutT / fadeOutDur);
                current.setVolume(baseVolume * (1.0 - t));
                if (t >= 1.0) { stopNow(); return; }
            }
        }

        // クロスフェード
        if (crossfading && current != null && next != null) {
            crossT += dt;
            double t = (crossDur <= 0) ? 1.0 : clamp01(crossT / crossDur);
            current.setVolume(baseVolume * (1.0 - t));
            next.setVolume(baseVolume * t);
            if (t >= 1.0) {
                dispose(current);
                current = next;
                next = null;
                crossfading = false;
            }
        }
    }

    // ---- Internals ----
    private Media requireMedia(String key) {
        Media m = AssetStore.I().getMedia(key);
        if (m == null) throw new IllegalStateException("Media not found for key: " + key + "（AssetStoreにロード済み？）");
        return m;
    }
    private MediaPlayer makePlayer(Media m) {
        MediaPlayer p = new MediaPlayer(m);
        p.setCycleCount(loop ? MediaPlayer.INDEFINITE : 1);
        p.setVolume(0.0);
        p.setRate(rate);
        return p;
    }
    private void dispose(MediaPlayer p) {
        if (p == null) return;
        try { p.stop(); } catch (Exception ignored) {}
        try { p.dispose(); } catch (Exception ignored) {}
    }

    private void startFadeIn(double sec) { fadingIn = true; fadingOut = false; fadeInDur = Math.max(0, sec); fadeInT = 0; applyVolumes(); }
    private void startFadeOut(double sec) { fadingOut = true; fadingIn = false; fadeOutDur = Math.max(0, sec); fadeOutT = 0; }

    private void clearFades() { fadingIn = fadingOut = false; fadeInT = fadeOutT = 0; }
    private void clearCrossfade() { crossfading = false; crossT = crossDur = 0; dispose(next); next = null; }
    private void applyVolumes() {
        if (current != null && !fadingIn && !fadingOut && !crossfading) current.setVolume(baseVolume);
    }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
