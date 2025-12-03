package org.example.entities.objects;

import org.example.engine.core.GameObject;
import org.example.entities.components.GameManager;

public class GameManagerObject extends GameObject{
    public GameManagerObject(){
        addComponent(new GameManager());
    }
}
