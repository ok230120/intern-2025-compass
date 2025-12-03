package org.example.scenes.samples;

import org.example.engine.scene.Scene;
import org.example.entities.samples.SoundButton;
import org.example.entities.samples.stageBgm;


public class ButtonTestScene extends Scene{
    @Override
    public void onEnter(){
        /* カメラ初期化設定 */
        camera.setPosition(0, 0);

        /* ボタンテスト用オブジェクト */
        add(new SoundButton());

        /* BGMテスト用オブジェクト */
        add(new stageBgm());
    }
}
