//==========================================
//リザルトフェーズBGM
//==========================================
package org.example.entities.objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.GameObject;
import org.example.engine.core.sound.MusicSource;

public class ResultPhaseBgm extends GameObject{
    private final String bgmName = "WinBgm";
    private final String bgmPath = "/BGM/8bit_happy.mp3";
     private MusicSource music;

    public ResultPhaseBgm(){
        AssetStore.I().loadMediaFromResource(bgmName, bgmPath);
        music = addComponent(new MusicSource(bgmName))
        .setVolume(0.7)
        .setLoop(true)
        .setPlayOnStart(true);
    }

      public void play(double fadeSec) {
        if (music != null) music.play(fadeSec);
    }

    public void stop(double fadeSec) {
        if (music != null) music.stop(fadeSec);
    }
}
