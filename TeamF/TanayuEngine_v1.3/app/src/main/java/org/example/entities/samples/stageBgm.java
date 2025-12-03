package org.example.entities.samples;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.GameObject;
import org.example.engine.core.sound.MusicSource;

public class stageBgm extends GameObject{
    private final String bgmName = "sampleBgm";
    private final String bgmPath = "/BGM/1.mp3";

    public stageBgm(){
        AssetStore.I().loadMediaFromResource(bgmName, bgmPath);
        addComponent(new MusicSource(bgmName))
        .setVolume(0.7)
        .setLoop(true)
        .setPlayOnStart(true);
    }
}
