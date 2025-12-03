package org.example.entities.objects; // パッケージ名はプロジェクトに合わせて調整してください

import org.example.engine.core.transform.Position;
import org.example.entities.components.TrapFaseManager; // 呼び出すマネージャーをインポート


/**
 * トラップフェーズでターン決定 (onConfirmTurn) を呼び出すためのボタン。
 */
public class ConfirmTurnButton extends ButtonBase {

    private final String normalSprite = "UI/UI_Popup/UI_Decision_Button/Decision_Button.png";
    private final String selectSprite = "UI/UI_Popup/UI_Decision_Button/Decision_ButtonSelect.png";
    private final String pushSprite   = "UI/UI_Popup/UI_Decision_Button/Decision_ButtonPush.png";

    /** 呼び出し対象のTrapFaseManager */
    private TrapFaseManager trapFaseManager;

    /**
     * コンストラクタ
     * @param manager 呼び出す onConfirmTurn() メソッドを持つ TrapFaseManager のインスタンス
     */
    public ConfirmTurnButton(TrapFaseManager manager) {
        // 1. 親クラス(ButtonBase)のコンストラクタを実行
        super(); 

        // 2. 呼び出し元のマネージャーをフィールドに保存
        this.trapFaseManager = manager;

        // 3. ボタンクリック時の動作を「マネージャーのonConfirmTurn()呼び出し」に設定
        //    (ButtonBaseのデフォルト動作を上書き)
        button.setOnClick(() -> {
            if (this.trapFaseManager != null) {
                // TrapFaseManager の onConfirmTurn メソッドを呼び出す
                this.trapFaseManager.onConfirmTurn();
            } else {
                System.err.println("ConfirmTurnButton: TrapFaseManagerが設定されていません！");
            }
        });

        // 4. このボタン用のスプライトを設定
        //    (ButtonBaseのデフォルトスプライトを上書き)
        spriteButton.setSprites(normalSprite, selectSprite, pushSprite);

        // 5. デフォルトの位置を設定 (推奨: 呼び出し元のTrapFaseManager側で座標を再設定)
        transform().position = new Position(1000, 600); 
    }
}