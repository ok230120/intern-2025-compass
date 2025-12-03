package org.example.engine;

import org.example.engine.core.Renderer;
import org.example.engine.input.Input;
import org.example.engine.scene.SceneManager;
import org.example.engine.physics.Physics;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;

public class Engine {
    // private final Canvas canvas;
    private final AnimationTimer loop;

    public Engine(Canvas canvas) {
        // this.canvas = canvas;
        this.loop = new AnimationTimer() {
            private long lastNs = -1;
            // private boolean inputAttached = false;

            @Override
            public void handle(long now) {
                if (lastNs < 0) { lastNs = now; return; }

                double dt = (now - lastNs) / 1_000_000_000.0;
                lastNs = now;
                // 現在シーン取得、なければスキップ
                var scn = SceneManager.I().current();
                if (scn == null) return;

                var g = canvas.getGraphicsContext2D();
                var r = new Renderer(g);
                // クリア
                r.clear(canvas.getWidth(), canvas.getHeight());

                // フレーム境界：このフレームのトリガ判定などを初期化
                Input.beginFrame();

                // 更新
                scn.update(dt);
                // 衝突更新
                Physics.I().update(dt);

                // カメラ適用->描画(ワールド)->カメラ解除
                g.save();
                scn.getCamera().apply(g, canvas.getWidth(), canvas.getHeight());
                scn.drawWorld(r);
                g.restore();

                // 描画(UI)
                scn.drawUI(r);
            }
        };
    }

    public void start() { loop.start(); }
    public void stop() { loop.stop(); }
}
