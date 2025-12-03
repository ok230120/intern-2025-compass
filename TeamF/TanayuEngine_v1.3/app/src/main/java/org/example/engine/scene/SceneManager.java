package org.example.engine.scene;

import org.example.engine.assets.AssetStore;

public class SceneManager {
    private static SceneManager instance;
    public static SceneManager I() { return instance == null ? (instance = new SceneManager()) : instance; }

    private Scene current;

    public void set(Scene next) {
        if (current != null) {
            current.onExit();
            AssetStore.I().releaseScene(current.getId());
        }
        current = next;
        if (current != null) current.onEnter();
    }

    public Scene current() { return current; }
}
