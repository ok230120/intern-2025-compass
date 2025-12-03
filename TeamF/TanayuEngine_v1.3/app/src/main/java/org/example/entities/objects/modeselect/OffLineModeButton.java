package org.example.entities.objects.modeselect;

import org.example.engine.core.transform.Position;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ButtonBase;
import org.example.scenes.GameScene;

public class OffLineModeButton extends ButtonBase{
    private final String normalSprite = "UI/UI_2Pmode_Button/2Pmode_Button.png";
    private final String selectSprite = "UI/UI_2Pmode_Button/2Pmode_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_2Pmode_Button/2Pmode_ButtonSelect.png";

    public OffLineModeButton(){
        super();

        button.setOnClick(()->{
            // 1PC対戦モードのシーンへ遷移
            SceneManager.I().set(new GameScene());
        });

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(-400, 210);
    }
}
