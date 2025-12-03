package org.example.entities.objects.title;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.GameObject;
import org.example.engine.core.sound.MusicSource;

public class TitleBgm extends GameObject{
    private final String bgmName = "TitleBgm";
    private final String bgmPath = "/BGM/1.mp3";
     private MusicSource music;

    public TitleBgm(){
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
