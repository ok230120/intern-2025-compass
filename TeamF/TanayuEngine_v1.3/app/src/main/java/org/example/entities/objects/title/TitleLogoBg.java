package org.example.entities.objects.title;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class TitleLogoBg extends GameObject{
    private final String fieldPath = "TitleLogoBg.png";

     public TitleLogoBg(){
        // 位置
        var t = addComponent(new Transform());
        t.scale = new Scale(0.3, 0.3);
        t.position = new Position(0, -100);
        // Sprite
        AssetStore store = AssetStore.I();
        var image = store.loadImage(fieldPath, Lifetime.SCENE, SceneManager.I().current().getId());
        addComponent(new SpriteRenderer()).setImage(image);
     }
}
