package org.example.entities.objects.title;

import org.example.engine.core.transform.Position;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ButtonBase;
import org.example.scenes.ModeSelectScene;

public class TitleButton extends ButtonBase{
    private final String normalSprite = "UI/UI_Start_Button/Start_Button.png";
    private final String selectSprite = "UI/UI_Start_Button/Start_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_Start_Button/Start_ButtonPush.png";


    public TitleButton(){
        super();

        
        button.setOnClick(()->{

            SceneManager.I().set(new ModeSelectScene());
        });
        button.setDebugDraw(false);

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(0,210);
    }
}
