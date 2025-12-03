package org.example.entities.objects.modeselect;

import org.example.engine.core.transform.Position;
import org.example.entities.objects.ButtonBase;

public class LocalModeButton extends ButtonBase{
    private final String normalSprite = "UI/UI_LocalNetmode_Button/LocalNetmode_Button.png";
    private final String selectSprite = "UI/UI_LocalNetmode_Button/LocalNetmode_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_LocalNetmode_Button/LocalNetmode_ButtonPush.png";

    public LocalModeButton(){
        super();

        button.setOnClick(()->{
            // Local対戦モードのシーンへ遷移
            System.out.println("To:LocalBattle");
        });

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(400, 210);
    }
}
