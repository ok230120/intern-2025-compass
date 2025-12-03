// src/main/java/org/example/scenes/TestCollisionScene.java
package org.example.scenes.samples;

import javafx.scene.input.KeyCode;
import org.example.engine.scene.Scene;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Transform;
import org.example.engine.input.Input;
import org.example.engine.physics.Intersections;
import org.example.engine.physics.colliders.*;

public class TestCollisionScene extends Scene {

    enum Shape { BOX, CIRCLE, CAPSULE }

    private GameObject objA, objB;
    private Collider colA, colB;
    private Shape shapeA = Shape.BOX;
    private Shape shapeB = Shape.CAPSULE;

    @Override public void onEnter() {
        camera.setPosition(0, 0);

        // ---- A: 静止ターゲット ----
        objA = add(new GameObject());
        objA.addComponent(new Transform()).setPosition(0, 0);
        colA = attachCollider(objA, shapeA, true); // debug描画ON
        nameCollider(colA, "A");

        // ---- B: キー操作で動かす ----
        objB = add(new GameObject());
        objB.addComponent(new Transform()).setPosition(250, 0);
        colB = attachCollider(objB, shapeB, true);
        nameCollider(colB, "B");
        objB.addComponent(new Mover());

        add(new changeCollision());

        System.out.println("[Test] 操作: ←→/↑↓=移動  Q/E=回転  Z/X=スケール  1/2/3=形切替(A)  7/8/9=形切替(B)  R=リセット");
    }

    @Override public void update(double dt) {

        super.update(dt);

        // 現在の衝突状態を1秒に数回だけ出す（うるさくなりすぎないように）
        tick += dt;
        if (tick >= 0.25) {
            tick = 0;
            boolean hit = Intersections.overlap(colA, colB);
            System.out.printf("[HitTest] overlap=%s  A=%s  B=%s%n", hit, colA.getClass().getSimpleName(), colB.getClass().getSimpleName());
        }

    }

    private double tick = 0;

    // --- コライダー作成（匿名クラスでEnter/Stay/Exitをログ） ---
    private Collider attachCollider(GameObject go, Shape s, boolean debug) {
        return switch (s) {
            case BOX -> go.addComponent(new BoxCollider(200, 120) {
                @Override public void onCollisionEnter(Collider other) { System.out.println("[Enter] AABB-Box with " + tag(other)); }
                @Override public void onCollisionStay(Collider other)  { /* うるさい場合は省略 */ }
                @Override public void onCollisionExit(Collider other)  { System.out.println("[Exit ] AABB-Box with " + tag(other)); }
            }).setDebug(debug);
            case CIRCLE -> go.addComponent(new CircleCollider(80) {
                @Override public void onCollisionEnter(Collider other) { System.out.println("[Enter] Circle with " + tag(other)); }
                @Override public void onCollisionExit(Collider other)  { System.out.println("[Exit ] Circle with " + tag(other)); }
            }).setDebug(debug);
            case CAPSULE -> go.addComponent(new CapsuleCollider(120, 260, CapsuleCollider.Orientation.VERTICAL) {
                @Override public void onCollisionEnter(Collider other) { System.out.println("[Enter] Capsule with " + tag(other)); }
                @Override public void onCollisionExit(Collider other)  { System.out.println("[Exit ] Capsule with " + tag(other)); }
            }).setDebug(debug);
        };
    }

    private Collider replaceCollider(GameObject go, Collider old, Shape s, String name) {
        // （簡単化）古いのは enabled=false にして可視デバッグもOFF
        if (old != null) { old.setEnabled(false).setDebug(false); }
        Collider neo = attachCollider(go, s, true);
        nameCollider(neo, name);
        System.out.printf("[Test] %s collider → %s%n", name, s);
        return neo;
    }

    private void nameCollider(Collider c, String name) { /* あればタグ等を設定してもOK */ }
    private String tag(Collider c) { return c.getClass().getSimpleName(); }

    // ---- Bを動かす入力コンポーネント ----
    public static class Mover extends org.example.engine.core.Component {
        double sp = 220, rotSp = 90, sclSp = 1.0;
        @Override public void onUpdate(double dt) {
            var t = getComponent(Transform.class);
            if (t == null) return;

            double dx=0, dy=0;
            if (Input.isDown(KeyCode.LEFT))  dx -= sp * dt;
            if (Input.isDown(KeyCode.RIGHT)) dx += sp * dt;
            if (Input.isDown(KeyCode.UP))    dy -= sp * dt;
            if (Input.isDown(KeyCode.DOWN))  dy += sp * dt;
            t.translate(dx, dy);

            if (Input.isDown(KeyCode.Q)) t.setRotationDeg(t.rotation.z - rotSp * dt);
            if (Input.isDown(KeyCode.E)) t.setRotationDeg(t.rotation.z + rotSp * dt);

            // スケール（Zで縮小 / Xで拡大）
            if (Input.isDown(KeyCode.Z)) t.setScale(t.scale.x - sclSp * dt, t.scale.y - sclSp * dt);
            if (Input.isDown(KeyCode.X)) t.setScale(t.scale.x + sclSp * dt, t.scale.y + sclSp * dt);
        }
    }

    public class changeCollision extends GameObject{
        @Override
        public void update(double dt){
            super.update(dt);
            // 形切替：A側
            if (Input.isTrigger(KeyCode.DIGIT1)) colA = replaceCollider(objA, colA, Shape.BOX,     "A");
            if (Input.isTrigger(KeyCode.DIGIT2)) colA = replaceCollider(objA, colA, Shape.CIRCLE,  "A");
            if (Input.isTrigger(KeyCode.DIGIT3)) colA = replaceCollider(objA, colA, Shape.CAPSULE, "A");
            // 形切替：B側
            if (Input.isTrigger(KeyCode.DIGIT7)) colB = replaceCollider(objB, colB, Shape.BOX,     "B");
            if (Input.isTrigger(KeyCode.DIGIT8)) colB = replaceCollider(objB, colB, Shape.CIRCLE,  "B");
            if (Input.isTrigger(KeyCode.DIGIT9)) colB = replaceCollider(objB, colB, Shape.CAPSULE, "B");
            // リセット
            if (Input.isTrigger(KeyCode.R)) {
                objA.getComponent(Transform.class).setPosition(0, 0).setRotationDeg(0).setScale(1,1);
                objB.getComponent(Transform.class).setPosition(250, 0).setRotationDeg(0).setScale(1,1);
            }
        }

    }
}
