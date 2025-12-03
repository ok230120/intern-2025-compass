package org.example.entities.objects.game;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class SoilFrame extends GameObject{
    private final String path = "UI/UI_frame.png";

    public SoilFrame(){
        var t = addComponent(new Transform());
        t.position = new Position(320, -200);
        t.scale = new Scale(2, 2);

        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();

        var img = store.loadImage(path, Lifetime.SCENE, sceneId);
        addComponent(new SpriteRenderer())
        .setImage(img);
    }
}
