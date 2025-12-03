// src/main/java/org/example/entities/Player.java
package org.example.entities.samples;


import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.Animator;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

import java.util.Objects;

public class Player extends GameObject {
    private final String idlePath = "player_idle.png";
    private final String walkPath = "player_walk.png";
    private final String jumpPath = "player_jump.png";
    private final String diePath = "player_die.png";

    public Player() {
        addComponent(new Transform());
        addComponent(new Animator());
        registerAnim();
        addComponent(new PlayerController());
    }

    public Player(double x, double y) {
        this();
        transform().setPosition(x, y);
    }

    private void registerAnim(){
        String sceneId = SceneManager.I().current().getId();
        var image = AssetStore.I().loadImage(idlePath, Lifetime.SCENE, sceneId);
        animator().addClip("idle", new Animator.Clip(image, 400, 400, 6, 6, 0, 36, 24, Animator.Wrap.LOOP));
        image = AssetStore.I().loadImage(walkPath, Lifetime.SCENE, sceneId);
        animator().addClip("walk", new Animator.Clip(image, 400, 400, 3, 6, 0, 36, 24, Animator.Wrap.LOOP));
        image = AssetStore.I().loadImage(jumpPath, Lifetime.SCENE, sceneId);
        animator().addClip("jump", new Animator.Clip(image, 400, 400, 5, 5, 0, 36, 24, Animator.Wrap.LOOP));
        image = AssetStore.I().loadImage(diePath, Lifetime.SCENE, sceneId);
        animator().addClip("die", new Animator.Clip(image, 700, 400, 8, 8, 0, 36, 24, Animator.Wrap.LOOP));
    }

    // ==== アクセサ（都度取り出す） ====
    public Transform transform() {
        return Objects.requireNonNull(getComponent(Transform.class), "Transform missing");
    }
    public Animator animator() {
        return Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
    }


    // ==== 便利ヘルパ ====
    public Player faceLeft()  { transform().setScale(-transform().scale.x, -transform().scale.y); return this; }
    public Player faceRight() { transform().setScale(transform().scale.x, transform().scale.y); return this; }

}
