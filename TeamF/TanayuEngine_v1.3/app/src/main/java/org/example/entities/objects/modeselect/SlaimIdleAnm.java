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

public class SlaimIdleAnm extends GameObject{
    private final String fieldPath = "160x160_slimeA/160x160_slaimA_set_idle_check.png";

    private Animator animator;

    public SlaimIdleAnm(){
        //スケール・位置
        var t=addComponent(new Transform());
        t.scale = new Scale(1.5, 1.5);
        t.position = new Position(0, -70);
        addComponent(new Animator());
        registerAnim();
        animator.play("Slaim_Anm");
        }

    private void registerAnim(){
        
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(fieldPath, Lifetime.SCENE, sceneId);
        animator.addClip("Slaim_Anm", new Animator.Clip(image, 160, 160, 7, 2,8, 6, 10, Animator.Wrap.
        LOOP));
    }

}