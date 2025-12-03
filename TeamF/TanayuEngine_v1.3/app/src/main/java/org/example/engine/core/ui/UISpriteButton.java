package org.example.engine.core.ui;

import javafx.scene.image.Image;
import org.example.engine.core.Component;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer; // ← あなたのSpriteRendererの場所
import org.example.engine.scene.SceneManager;
import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;

/**
 * 同一GameObject上の SpriteRenderer と UIButton を連携し、
 * 通常/ホバー/押下 でスプライトを差し替える。
 */
public class UISpriteButton extends Component {
    private String normalKey;
    private String hoverKey;
    private String pressedKey;

    private SpriteRenderer sr;
    private org.example.engine.core.ui.UIButton btn;

    public UISpriteButton setSprites(String normalKey, String hoverKey, String pressedKey) {
        this.normalKey = normalKey;
        this.hoverKey = hoverKey;
        this.pressedKey = pressedKey;
        return this;
    }

    @Override
    public void onStart() {
        GameObject go = parent;

        sr = go.getComponent(SpriteRenderer.class);
        if (sr == null) throw new IllegalStateException("SpriteRenderer is required on the same GameObject.");

        btn = go.getComponent(org.example.engine.core.ui.UIButton.class);
        if (btn == null) throw new IllegalStateException("UIButton is required on the same GameObject.");

        // 必要画像を SCENE 寿命で確保
        String sceneId = SceneManager.I().current().getId();
        preload(normalKey, sceneId);
        if (hoverKey   != null) preload(hoverKey, sceneId);
        if (pressedKey != null) preload(pressedKey, sceneId);

        // 初期表示
        apply(normalKey);

        // イベント連携（UIButtonが“持っている”イベントを使う）
        btn.setOnEnter(() -> apply(hoverKey != null ? hoverKey : normalKey));
        btn.setOnExit (() -> apply(normalKey));
        btn.setOnDown (() -> apply(pressedKey != null ? pressedKey : (hoverKey != null ? hoverKey : normalKey)));
        btn.setOnUp   (() -> apply(btn.isHovered()
                                   ? (hoverKey != null ? hoverKey : normalKey)
                                   : normalKey));
        // onClick は従来どおり UIButton 側で登録してください
    }

    private void preload(String key, String sceneId) {
        if (key != null) AssetStore.I().loadImage(key, Lifetime.SCENE, sceneId);
    }

    private void apply(String key) {
        if (key == null) return;
        Image img = AssetStore.I().getImage(key);
        if (img == null) {
            img = AssetStore.I().loadImage(key, Lifetime.SCENE, SceneManager.I().current().getId());
        }
        sr.setImage(img);
    }
}
