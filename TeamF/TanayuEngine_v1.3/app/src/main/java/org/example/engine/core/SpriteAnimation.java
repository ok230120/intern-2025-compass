// org/example/engine/core/SpriteAnimation.java
package org.example.engine.core;

import javafx.scene.image.Image;

public class SpriteAnimation extends Component {
    private SpriteRenderer renderer;
    private Image sheet;

    private int cols;
    private int rows;
    private int frameW;
    private int frameH;

    private int startIndex = 0;
    private int frameCount = 1;
    private double fps = 8.0;
    private boolean loop = true;
    private boolean playing = true;

    private double elapsed = 0.0; // ← 合計経過時間（while使わず直算に）

    private double speed = 1.0; // 既定: 1.0
    public SpriteAnimation speed(double s){ this.speed = s; return this; }


    public SpriteAnimation sheet(Image sheet, int frameW, int frameH, int cols, int rows) {
        this.sheet = sheet;
        this.frameW = frameW;
        this.frameH = frameH;
        this.cols = cols;
        this.rows = rows;
        return this;
    }

    public SpriteAnimation clip(int startIndex, int frameCount, double fps, boolean loop) {
        this.startIndex = Math.max(0, startIndex);
        this.frameCount = Math.max(1, frameCount);
        this.fps = Math.max(0.0001, fps);
        this.loop = loop;
        this.elapsed = 0.0;
        applyFrame(frameAtTime(0.0));
        return this;
    }

    public void play(){ playing = true; }
    public void pause(){ playing = false; }
    public void stop(){ playing = false; elapsed = 0.0; applyFrame(frameAtTime(0.0)); }

    @Override
    public void onStart() {
        renderer = getComponent(SpriteRenderer.class);
        if (renderer == null) renderer = getParent().addComponent(new SpriteRenderer());
        if (sheet != null) renderer.setImage(sheet);

        // cols/rows が0なら画像から推定
        if (sheet != null) {
            if (cols <= 0 && frameW > 0) cols = (int)(sheet.getWidth()  / frameW);
            if (rows <= 0 && frameH > 0) rows = (int)(sheet.getHeight() / frameH);
        }

        // 総フレームで clip をクランプ
        int total = Math.max(1, cols * rows);
        if (startIndex >= total) startIndex = 0;
        if (startIndex + frameCount > total) frameCount = total - startIndex;

        applyFrame(frameAtTime(0.0));
    }

    @Override
    public void onUpdate(double dt) {
        if (!playing || frameCount <= 1 || fps <= 0) return;
        elapsed += dt * speed;
        int frame = frameAtTime(elapsed);

        applyFrame(frame);
    }

    // 経過時間から現在フレームを直算
    private int frameAtTime(double t) {
        double f = t * fps;
        int idx = (int)Math.floor(f);
        if (loop) idx = idx % frameCount;
        else idx = Math.min(idx, frameCount - 1);
        return idx;
    }

    private void applyFrame(int rel) {
        if (renderer == null || sheet == null) return;

        int total = Math.max(1, cols * rows);
        int index = Math.min(startIndex + rel, total - 1);
        int col = index % cols;
        int row = index / cols;

        double sx = col * frameW;
        double sy = row * frameH;

        // 画像外に出ないよう保険クランプ
        sx = Math.max(0, Math.min(sx, sheet.getWidth()  - frameW));
        sy = Math.max(0, Math.min(sy, sheet.getHeight() - frameH));

        renderer.setImage(sheet);
        renderer.setSourceRect(sx, sy, frameW, frameH);
    }
}
