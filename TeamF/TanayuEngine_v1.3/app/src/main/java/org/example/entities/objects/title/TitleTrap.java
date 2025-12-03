package org.example.entities.objects.title;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

public class TitleTrap extends GameObject{
    private final String fieldPath = "trapu_bitya.png";

     public TitleTrap(){
        // 位置
        var t = addComponent(new Transform());
        t.scale = new Scale(2.5, 2.5);
        t.position = new Position(+500, +150);
        // Sprite
        AssetStore store = AssetStore.I();
        var image = store.loadImage(fieldPath, Lifetime.SCENE, SceneManager.I().current().getId());
        addComponent(new SpriteRenderer()).setImage(image);
     }
}
