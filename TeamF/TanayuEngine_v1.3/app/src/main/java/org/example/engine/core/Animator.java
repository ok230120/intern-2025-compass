// src/main/java/org/example/engine/core/Animator.java
package org.example.engine.core;

import javafx.scene.image.Image;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 複数のスプライトアニメ クリップを名前で管理・再生。
 * - クリップごとに Image（シート）、フレームサイズ、レイアウト、fps、ラップ（LOOP/ONCE/PINGPONG）を指定
 * - 異なるシートでもOK
 * - SpriteRenderer に対して setImage + setSourceRect を行う
 */
public class Animator extends Component {

    public enum Wrap { LOOP, ONCE, PINGPONG }

    public static final class Clip {
        public final Image sheet;
        public final int frameW, frameH;
        public int cols, rows;          // 0 なら自動推定
        public int startIndex;          // シート内の開始インデックス
        public int frameCount;          // 再生するコマ数
        public double fps;              // フレーム/秒
        public Wrap wrap = Wrap.LOOP;   // ループ種別
        public double speed = 1.0;      // 速度倍率

        public Clip(Image sheet, int frameW, int frameH, int cols, int rows,
                    int startIndex, int frameCount, double fps, Wrap wrap) {
            this.sheet = Objects.requireNonNull(sheet);
            this.frameW = frameW; this.frameH = frameH;
            this.cols = cols; this.rows = rows;
            this.startIndex = startIndex; this.frameCount = Math.max(1, frameCount);
            this.fps = Math.max(0.0001, fps);
            if (wrap != null) this.wrap = wrap;
        }
    }

    // ---- 状態 ----
    private final Map<String, Clip> clips = new LinkedHashMap<>();
    private String current = null;
    private boolean playing = false;
    private double elapsed = 0.0;  // 現クリップでの経過時間(秒)
    private SpriteRenderer renderer;

    public Animator addClip(String name, Clip clip) {
        clips.put(name, clip);
        return this;
    }

    public boolean hasClip(String name) { return clips.containsKey(name); }

    /** 再生開始（同名なら頭出し、異なるなら即切替） */
    public void play(String name) {
        if (!clips.containsKey(name)) return;
        current = name;
        elapsed = 0.0;
        playing = true;
        applyFrame(0); // 先頭フレーム表示
    }

    public void stop() { playing = false; elapsed = 0.0; applyFrame(0); }
    public void pause() { playing = false; }
    public void resume() { if (current != null) playing = true; }

    /** 速度倍率（全クリップに掛かる） */
    private double globalSpeed = 1.0;
    public Animator speed(double s) { this.globalSpeed = s; return this; }

    public String currentClip() { return current; }
    public boolean isPlaying() { return playing; }

    @Override
    public void onStart() {
        renderer = getComponent(SpriteRenderer.class);
        if (renderer == null) renderer = getParent().addComponent(new SpriteRenderer());
        if (current != null) applyFrame(0);
    }

    @Override
    public void onUpdate(double dt) {
        if (!playing || current == null) return;
        Clip c = clips.get(current);
        if (c == null || c.fps <= 0 || c.frameCount <= 1) return;

        // 経過時間を加算（グローバル×クリップ速度）
        elapsed += dt * globalSpeed * c.speed;

        int rel = frameAtTime(c, elapsed);
        applyFrame(rel);
        if (c.wrap == Wrap.ONCE && rel >= c.frameCount - 1) { playing = false; }
    }

    private int frameAtTime(Clip c, double t) {
        int idx = (int)Math.floor(t * c.fps);
        switch (c.wrap) {
            case LOOP:
                return idx % c.frameCount;
            case ONCE:
                return Math.min(idx, c.frameCount - 1);
            case PINGPONG:
                int period = Math.max(1, (c.frameCount - 1) * 2);
                int m = idx % period;
                return (m < c.frameCount) ? m : (period - m);
            default:
                return 0;
        }
    }

    private void applyFrame(int rel) {
        if (renderer == null || current == null) return;
        Clip c = clips.get(current);
        if (c == null) return;

        // cols/rows 自動推定
        int cols = (c.cols > 0) ? c.cols : (int)(c.sheet.getWidth()  / c.frameW);
        int rows = (c.rows > 0) ? c.rows : (int)(c.sheet.getHeight() / c.frameH);
        int total = Math.max(1, cols * rows);

        int index = Math.min(c.startIndex + rel, total - 1);
        int col = index % cols;
        int row = index / cols;

        double sx = col * c.frameW;
        double sy = row * c.frameH;

        // 念のため画像外に出ないようクランプ
        sx = Math.max(0, Math.min(sx, c.sheet.getWidth()  - c.frameW));
        sy = Math.max(0, Math.min(sy, c.sheet.getHeight() - c.frameH));

        renderer.setImage(c.sheet);
        renderer.setSourceRect(sx, sy, c.frameW, c.frameH);
    }
}
