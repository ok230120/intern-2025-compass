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

public class TitleLogo extends GameObject{
    private final String fieldPath = "370x220TitleLogo.png";

    private Animator animator;

    public TitleLogo(){
        //スケール・位置
        var t=addComponent(new Transform());
        t.scale = new Scale(2.2, 2.2);
        t.position = new Position(0, -130);
        addComponent(new Animator());
        registerAnim();
        animator.play("Title_logo");
        }

    private void registerAnim(){
        
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(fieldPath, Lifetime.SCENE, sceneId);
        animator.addClip("Title_logo", new Animator.Clip(image, 370, 220, 3, 10,0, 30, 17, Animator.Wrap.LOOP));
    }

}