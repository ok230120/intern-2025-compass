package org.example.engine.assets;

/** アセットの寿命：GLOBAL（明示解放まで）、SCENE（シーンに紐づき自動解放） */
public enum Lifetime {
    GLOBAL, SCENE
}
