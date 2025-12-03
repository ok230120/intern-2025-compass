// src/main/java/org/example/entities/PlayerController.java
package org.example.entities.samples;

import javafx.scene.input.KeyCode;
import org.example.engine.core.Component;
import org.example.engine.core.Animator;
import org.example.engine.core.transform.Transform;
import org.example.engine.input.Input;

/**
 * プレイヤー操作コンポーネント
 * - A/D: 左右移動
 * - Space: ジャンプ
 * - Y: 死亡（dieアニメ再生・非ループ想定）
 * - U: 復帰（idleへ）
 * - 床は Y=200 固定（画像中心基準）
 * - ステートに応じて Animator のクリップ "idle","walk","jump","die" を再生
 */
public class PlayerController extends Component {

    // --- 調整パラメータ ---
    public double moveSpeed = 220.0;   // px/sec
    public double jumpSpeed = 420.0;   // px/sec（上向きはマイナス速度）
    public double gravity   = 1200.0;  // px/sec^2
    public double groundY   = 200.0;   // 床Y（スプライト中心が基準）
    public double minWalkSpeedForAnim = 1.0; // walk判定の速度しきい値

    // --- 内部状態 ---
    private Transform t;
    private Animator  anim;

    private double vx = 0.0;
    private double vy = 0.0;
    private boolean grounded = false;

    private enum State { IDLE, WALK, JUMP, DIE }
    private State state = State.IDLE;

    @Override
    public void onStart() {
        t = getComponent(Transform.class);
        anim = getComponent(Animator.class);
        if (t == null) throw new IllegalStateException("PlayerController requires Transform");
        if (anim == null) throw new IllegalStateException("PlayerController requires Animator");

        // 初期位置の接地判定
        grounded = (t.position.y >= groundY - 1e-6);
        if (grounded) snapToGround();

        // 初期アニメ
        playIfChanged("idle");
        state = grounded ? State.IDLE : State.JUMP;
    }

    @Override
    public void onUpdate(double dt) {
        // 死亡トグル（優先）
        if (state != State.DIE && Input.isTrigger(KeyCode.Y)) {
            enterDie();
            return; // そのフレームは入力・物理を止める
        }
        if (state == State.DIE) {
            if (Input.isTrigger(KeyCode.U)) reviveToIdle();
            return; // 死亡中は固定
        }

        // --- 横移動入力 ---
        int dir = 0;
        if (Input.isDown(KeyCode.A)) dir -= 1;
        if (Input.isDown(KeyCode.D)) dir += 1;
        vx = dir * moveSpeed;

        // 向き（scaleXで左右反転）
        if (dir != 0) {
            Player p = (Player)parent;

            if (dir>0) p.faceRight();
            else       p.faceLeft();
        }

        // --- ジャンプ ---
        if (grounded && Input.isTrigger(KeyCode.SPACE)) {
            vy = -jumpSpeed; // 上向きに発射（y減少）
            grounded = false;
            state = State.JUMP;
            playIfChanged("jump");
        }

        // --- 物理更新 ---
        vy += gravity * dt;
        t.translate(vx * dt, vy * dt);

        // --- 地面衝突 ---
        if (t.position.y >= groundY) {
            snapToGround();
            // 状態遷移（接地時）
            if (Math.abs(vx) > minWalkSpeedForAnim) {
                if (state != State.WALK) { state = State.WALK; playIfChanged("walk"); }
            } else {
                if (state != State.IDLE) { state = State.IDLE; playIfChanged("idle"); }
            }
        } else {
            // 空中
            if (state != State.JUMP) { state = State.JUMP; playIfChanged("jump"); }
        }
    }

    private void snapToGround() {
        t.setPosition(t.position.x, groundY);
        vy = 0;
        grounded = true;
    }

    private void enterDie() {
        // 速度停止・接地扱い
        vx = 0; vy = 0; grounded = true; snapToGround();
        state = State.DIE;
        playIfChanged("die"); // ★ dieクリップは Animator 側で Wrap.ONCE を想定
    }

    private void reviveToIdle() {
        state = State.IDLE;
        playIfChanged("idle");
    }

    /** すでに再生中なら無駄に切り替えない */
    private void playIfChanged(String clip) {
        if (anim.currentClip() == null || !anim.currentClip().equals(clip)) {
            anim.play(clip);
        }
    }
}
