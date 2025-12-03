package org.example.scenes;

import org.example.engine.assets.AssetStore;
import org.example.engine.scene.Scene;
import org.example.entities.objects.BG;
import org.example.entities.objects.nameInput.NameDecideButton;
import org.example.entities.objects.nameInput.NameInput;

public class NameInputScene extends Scene{
    @Override
    public void onEnter(){
        AssetStore.I().loadFontFromResource("DotFont", "/fonts/Melonano_Ver.1.31.ttf");
        add(new BG());
        add(new NameInput());
        add(new NameDecideButton());
    }
}
