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

public class SlaimIdleBAnm extends GameObject{
    private final String fieldPath = "160x160_slimeB/160x160_slaimB_set_idle_check.png";

    private Animator animator;

    public SlaimIdleBAnm(){
        //スケール・位置
        var t=addComponent(new Transform());
        t.scale = new Scale(0.7, 0.7);
        t.position = new Position(-295, -110);
        addComponent(new Animator());
        registerAnim();
        animator.play("SlaimB_Anm");
        }

    private void registerAnim(){
        
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(fieldPath, Lifetime.SCENE, sceneId);
        animator.addClip("SlaimB_Anm", new Animator.Clip(image, 160, 160, 7, 2,8, 7, 12, Animator.Wrap.
        LOOP));
    }

}