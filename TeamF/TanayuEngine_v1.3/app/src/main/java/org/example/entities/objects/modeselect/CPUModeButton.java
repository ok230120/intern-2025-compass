package org.example.entities.objects.modeselect;

import org.example.engine.core.transform.Position;
import org.example.entities.objects.ButtonBase;

public class CPUModeButton extends ButtonBase{
    private final String normalSprite = "UI/UI_1Pmode_Button/1Pmode_Button.png";
    private final String selectSprite = "UI/UI_1Pmode_Button/1Pmode_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_1Pmode_Button/1Pmode_ButtonPush.png";

    public CPUModeButton(){
        super();

        button.setOnClick(()->{
            // CPU対戦モードのシーンへ遷移
            System.out.println("To:1PMode");
        });

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(0, 210);
    }
}
