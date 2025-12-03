package org.example.entities.samples;

import org.example.engine.assets.AssetStore;
import org.example.engine.core.sound.AudioSource;
import org.example.entities.objects.ButtonBase;

public class SoundButton extends ButtonBase{
    private final String seName = "click";
    private final String sePath = "/SE/soil.wav";


    public SoundButton(){
        super();

        AssetStore.I().loadAudioClipFromResource(seName, sePath);
        var se = addComponent(new AudioSource(seName))
        .setVolume(0.6)
        .setPlayOnStart(false);

        button.setOnClick(()->{
            se.playOneShot();
            System.out.println("click");
        });
    }
}
