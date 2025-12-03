package org.example.entities.objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Transform;
import org.example.engine.core.ui.UIButton;
import org.example.engine.core.ui.UISpriteButton;
import org.example.engine.scene.SceneManager;

public class ButtonBase extends GameObject{
    private final String normalSprite = "UI/UI_GameEnd_Button/GameEnd_Button.png";
    private final String selectSprite = "UI/UI_GameEnd_Button/GameEnd_ButtonSelect.png";
    private final String pushSprite = "UI/UI_GameEnd_Button/GameEnd_ButtonPush.png";

    protected UIButton button;
    protected UISpriteButton spriteButton;

    public ButtonBase(){
        addComponent(new Transform());

        var scene = SceneManager.I().current();
        var img = AssetStore.I().loadImage(normalSprite, Lifetime.SCENE, scene.getId());
        AssetStore.I().loadImage(selectSprite, Lifetime.SCENE, scene.getId());
        AssetStore.I().loadImage(pushSprite, Lifetime.SCENE, scene.getId());

        addComponent(new SpriteRenderer()).setImage(img);

        button = addComponent(UIButton.centered(250, 70))
        .setOnClick(()->{System.out.println("click!");});

        spriteButton = addComponent(new UISpriteButton())
        .setSprites(normalSprite, selectSprite, pushSprite);
    }
}
