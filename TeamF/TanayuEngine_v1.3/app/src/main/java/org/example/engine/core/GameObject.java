package org.example.engine.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.example.engine.core.transform.Transform;

public class GameObject {
    private final List<Component> components = new ArrayList<>();
    private boolean started = false;
    public boolean active = true;

    // オブジェクトが描画される空間（デフォルト：WORLD）
    private RenderSpace renderSpace = RenderSpace.WORLD;
    public RenderSpace getRenderSpace() { return renderSpace; }
    public void setRenderSpace(RenderSpace space) { this.renderSpace = space; }

    public <T extends Component> T addComponent(T comp) {
        comp.onAttach(this);
        components.add(comp);
        return comp;
    }

    public <T extends Component> T getComponent(Class<T> type) {
        for (Component c : components) if (type.isInstance(c)) return type.cast(c);
        return null;
    }

    public <T extends Component> boolean remove(T comp) {
        if (comp == null) return false;
        // リストに存在するか確認してから破棄処理
        int idx = components.indexOf(comp);
        if (idx < 0) return false;
        try {
            comp.onDestroy();
        } finally {
            components.remove(idx);
        }
        return true;
    }

    public void removeAllComponent(){
        for(Component c : components) c.onDestroy();
        components.clear();
    }

    public void onDestroy(){
        removeAllComponent();
    }

    void startIfNeeded() {
        if (!started) {
            started = true;
            // スナップショットで安全に
            var snapshot = new ArrayList<>(components);
            for (Component c : snapshot) c.onStart();
        }
    }

    public void update(double dt) {
        if (!active) return;
        startIfNeeded();
        var snapshot = new ArrayList<>(components);
        for (Component c : snapshot) c.onUpdate(dt);
    }

    public void draw(Renderer r) {
        if (!active) return;
        for (Component c : components) c.onDraw(r);
    }

    public Transform transform() {
        return Objects.requireNonNull(getComponent(Transform.class), "Transform missing");
    }
}
