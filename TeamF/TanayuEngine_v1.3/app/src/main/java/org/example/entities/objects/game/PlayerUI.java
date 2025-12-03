package org.example.entities.objects.game;

import java.util.Objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.Animator;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class PlayerUI extends GameObject{
    private final String slimeAPath = "slimeA_set_idle_check.png";
    private final String slimeBPath = "slimeB_set_idle_check.png";

    private Animator animator;

    private int player;

    public PlayerUI(int player){
        this.player = player;
        var t = addComponent(new Transform());
        t.position = new Position(320, -200);
        t.scale = new Scale(2.5, 2.5);
        animator = addComponent(new Animator());
        registerAnim();

        if(this.player > 0) playIfChanged("slimeA_idle");
        else if(this.player < 0) playIfChanged("slimeB_idle");
    }

    private void registerAnim(){
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        var image = store.loadImage(slimeAPath, Lifetime.SCENE, sceneId);
        animator.addClip("slimeA_idle", new Animator.Clip(image, 64, 64, 7, 3, 7, 7, 12, Animator.Wrap.LOOP));
        image = store.loadImage(slimeBPath, Lifetime.SCENE, sceneId);
        animator.addClip("slimeB_idle", new Animator.Clip(image, 64, 64, 7, 3, 7, 7, 12, Animator.Wrap.LOOP));
    }

    public void playerChange(){
        player *= -1;
        if(this.player > 0) playIfChanged("slimeA_idle");
        else if(this.player < 0) playIfChanged("slimeB_idle");
    }

    /** すでに再生中なら無駄に切り替えない */
    private void playIfChanged(String clip) {
        if (animator.currentClip() == null || !animator.currentClip().equals(clip)) {
            animator.play(clip);
        }
    }
}
