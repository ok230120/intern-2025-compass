package org.example.entities.objects.modeselect;

import java.util.Objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.Animator;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class VsEf extends GameObject{
    private final String fieldPath = "VS.png";

    private Animator animator;

    public VsEf(){
        //スケール・位置
        var t=addComponent(new Transform());
        t.scale = new Scale(0.6, 0.6);
        t.position = new Position(-400, -36);
        addComponent(new Animator());
        registerAnim();
        animator.play("VS");
        }

    private void registerAnim(){
        
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(fieldPath, Lifetime.SCENE, sceneId);
        animator.addClip("VS", new Animator.Clip(image, 460, 460, 1, 2,0, 2, 4, Animator.Wrap.
        LOOP));
    }

}