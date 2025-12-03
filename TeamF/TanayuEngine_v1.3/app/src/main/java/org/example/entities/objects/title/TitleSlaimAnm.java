package org.example.entities.objects.title;

import java.util.Objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.Animator;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class TitleSlaimAnm extends GameObject{
    private final String fieldPath = "160x160_slaimB_set_chenge.png";

    private Animator animator;

    public TitleSlaimAnm(){
        //スケール・位置
        var t=addComponent(new Transform());
        t.scale = new Scale(0.8, 0.8);
        t.position = new Position(+500, +110);
        addComponent(new Animator());
        registerAnim();
        animator.play("Title_logo");
        }

    private void registerAnim(){
        
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(fieldPath, Lifetime.SCENE, sceneId);
        animator.addClip("Title_logo", new Animator.Clip(image, 160, 160, 5, 4,0, 20, 8, Animator.Wrap.LOOP));
    }

}