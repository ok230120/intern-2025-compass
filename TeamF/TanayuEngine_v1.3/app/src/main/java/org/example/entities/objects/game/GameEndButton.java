package org.example.entities.objects.game;

import org.example.engine.core.transform.Position;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ButtonBase;
import org.example.scenes.ModeSelectScene;

public class GameEndButton extends ButtonBase{
     private final String normalSprite = "UI/UI_GameEnd_Button/GameEnd_Button.png";
    private final String selectSprite  = "UI/UI_GameEnd_Button/GameEnd_ButtonSelect.png";
    private final String pushSprite    = "UI/UI_GameEnd_Button/GameEnd_ButtonPush.png";

    public GameEndButton(){
        super();

        button.setOnClick(()->{

            SceneManager.I().set(new ModeSelectScene());
        });
        button.setDebugDraw(false);

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(320,250);
    }

}
