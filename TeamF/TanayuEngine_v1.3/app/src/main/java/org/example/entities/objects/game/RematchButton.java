package org.example.entities.objects.game;

import org.example.engine.core.transform.Position;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ButtonBase;
import org.example.scenes.GameScene;

public class RematchButton extends ButtonBase{
    private final String normalSprite = "UI/UI_Rematch_Button/Rematch_Button.png";
    private final String selectSprite = "UI/UI_Rematch_Button/Rematch_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_Rematch_Button/Rematch_ButtonPush.png";

    public RematchButton(){
        super();

        button.setOnClick(()->{

            SceneManager.I().set(new GameScene());
        });
        button.setDebugDraw(false);

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(320,160);
    }
}
