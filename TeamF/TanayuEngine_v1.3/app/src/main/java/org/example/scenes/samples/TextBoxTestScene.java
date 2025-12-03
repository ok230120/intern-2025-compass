package org.example.scenes.samples;

import org.example.engine.scene.Scene;
import org.example.entities.samples.TextBoxSample;

public class TextBoxTestScene extends Scene{
    @Override
    public void onEnter(){
        /* カメラ初期化設定 */
        camera.setPosition(0, 0);

        /* テキストボックステスト用オブジェクト */
        add(new TextBoxSample());
    }
}
