package org.example.engine.core.sound;

import javafx.scene.media.AudioClip;
import org.example.engine.core.Component;
import org.example.engine.assets.AssetStore;

/**
 * 効果音(SE)用の軽量コンポーネント。
 * - AssetStore上の AudioClip をキーで参照
 * - 再生/停止、音量、パン、バランス、ピッチ(rate)、ループ回数、PlayOnStart
 * - 短いSE向け（低レイテンシ）
 */
public class AudioSource extends Component {

    private String clipKey;        // AssetStore のキー
    private double volume = 1.0;   // 0..1
    private double balance = 0.0;  // -1..1（L/Rバランス）
    private double rate = 1.0;     // 0..8（ピッチ）
    private double pan = 0.0;      // -1..1（定位・balanceと併用非推奨）
    private int loopCount = 1;     // 1:1回, n:回数, Integer.MAX_VALUE:実質無限
    private boolean playOnStart = false;

    private boolean isPlaying = false;

    public AudioSource() {}
    public AudioSource(String clipKey) { this.clipKey = clipKey; }

    // ---- Fluent API ----
    public AudioSource setClipKey(String key) { this.clipKey = key; return this; }
    public AudioSource setVolume(double v) { this.volume = clamp01(v); return this; }
    public AudioSource setBalance(double v) { this.balance = clamp(-1, 1, v); return this; }
    public AudioSource setRate(double v) { this.rate = clamp(0.0, 8.0, v); return this; }
    public AudioSource setPan(double v) { this.pan = clamp(-1, 1, v); return this; }
    public AudioSource setLoopCount(int count) { this.loopCount = Math.max(1, count); return this; }
    public AudioSource setPlayOnStart(boolean v) { this.playOnStart = v; return this; }

    public boolean isPlaying() { return isPlaying; }

    // ---- Lifecycle ----
    @Override public void onStart() { if (playOnStart) play(); }
    @Override public void onDestroy() { stop(); }

    // ---- Controls ----
    public void play() {
        AudioClip clip = requireClip();
        clip.play(volume, balance, rate, pan, loopCount);
        isPlaying = true;
    }

    public void playOneShot() {
        AudioClip clip = requireClip();
        clip.play(volume, balance, rate, pan, 1);
    }

    public void playOneShot(double vol) {
        AudioClip clip = requireClip();
        clip.play(clamp01(vol), balance, rate, pan, 1);
    }

    /** 同じAudioClipの全再生インスタンスが止まります（AudioClipの仕様） */
    public void stop() {
        AudioClip clip = getClip();
        if (clip != null) clip.stop();
        isPlaying = false;
    }

    // ---- Helpers ----
    private AudioClip getClip() {
        if (clipKey == null) return null;
        return AssetStore.I().getAudioClip(clipKey);
    }
    private AudioClip requireClip() {
        AudioClip clip = getClip();
        if (clip == null) throw new IllegalStateException(
            "AudioClip not found for key: " + clipKey + "（AssetStoreにロード済み？）");
        return clip;
    }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static double clamp(double lo, double hi, double v) { return Math.max(lo, Math.min(hi, v)); }
}
