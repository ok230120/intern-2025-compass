package org.example.entities.objects.modeselect;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.GameObject;
import org.example.engine.core.sound.MusicSource;

public class ModeSelectBgm extends GameObject{
    private final String bgmName = "ModeSelectBgm";
    private final String bgmPath = "/BGM/8bit5.mp3";
     private MusicSource music;

    public ModeSelectBgm(){
        AssetStore.I().loadMediaFromResource(bgmName, bgmPath);
        addComponent(new MusicSource(bgmName))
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
