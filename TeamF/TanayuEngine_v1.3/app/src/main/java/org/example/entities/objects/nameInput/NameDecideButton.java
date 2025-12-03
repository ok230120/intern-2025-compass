package org.example.entities.objects.nameInput;

import org.example.engine.core.transform.Position;
import org.example.engine.core.ui.UITextInputBox;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ButtonBase;

public class NameDecideButton extends ButtonBase{
    private final String normalSprite = "UI/UI_Popup/UI_Decision_Button/Decision_Button.png";
    private final String selectSprite = "UI/UI_Popup/UI_Decision_Button/Decision_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_Popup/UI_Decision_Button/Decision_ButtonPush.png";

    public NameDecideButton(){
        super();

        var ni = SceneManager.I().current().getFirstClassObject(NameInput.class);
        var ib = ni.getComponent(UITextInputBox.class);

        button.setOnClick(()->{
            // TODO:この時に名前を登録
            System.out.println(ib.getText()); 
        });
        button.setDebugDraw(false);

        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        transform().position = new Position(0,210);
    }
}
