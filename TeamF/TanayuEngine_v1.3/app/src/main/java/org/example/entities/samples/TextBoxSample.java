package org.example.entities.samples;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Transform;
import org.example.engine.core.ui.UITextBoxFont;

public class TextBoxSample extends GameObject{
    public TextBoxSample(){
        addComponent(new Transform());
        AssetStore.I().loadFontFromResource("DotFont", "/fonts/Melonano_Ver.1.31.ttf");
        addComponent(new UITextBoxFont())
        .setLocalCenter(0, 0)
        .setSize(490, 170)
        .setText("梅田颯斗を許さない！")
        .setFontByKey("DotFont", 48).setRGBA(0, 0.3, 0.7, 1)
        .setAlign(UITextBoxFont.HAlign.CENTER, UITextBoxFont.VAlign.MIDDLE)
        .setDebugDraw(true);
    }
}
