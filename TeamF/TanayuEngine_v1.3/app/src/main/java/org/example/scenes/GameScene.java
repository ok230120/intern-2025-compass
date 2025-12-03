package org.example.scenes;

import org.example.engine.scene.Scene;
import org.example.entities.objects.BG;
import org.example.entities.objects.Field;
import org.example.entities.objects.GameManagerObject;

public class GameScene extends Scene{
    @Override
    public void onEnter(){
        /* カメラ初期化設定 */
        camera.setPosition(0, 0);

        /* ゲームマネージャー */
        add(new GameManagerObject());

        /* 背景 */
        add(new BG());

        /* フィールド */
        add(new Field());

    }
}
