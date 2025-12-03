package org.example.entities.objects.nameInput;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Transform;
import org.example.engine.core.ui.UITextBoxFont;
import org.example.engine.core.ui.UITextInputBox;
import org.example.engine.scene.SceneManager;
import org.example.engine.core.ui.UITextBoxFont.HAlign;
import org.example.engine.core.ui.UITextBoxFont.VAlign;

public class NameInput extends GameObject{
    private final String nameVarSprite = "UI/UI_frame3.png";

    public NameInput(){
        addComponent(new Transform());

        addComponent(new SpriteRenderer())
        .setImage(AssetStore.I().loadImage(nameVarSprite, Lifetime.SCENE, SceneManager.I().current().getId()));

        addComponent(new UITextBoxFont())
        .setFontByKey("DotFont", 49)
        .setSize(490, 60)
        .setAlign(HAlign.CENTER, VAlign.MIDDLE)
        .setDebugDraw(false);
        addComponent(new UITextInputBox())
        .setMaxChars(10);
    }
}
