package org.example.engine.core;

public abstract class Component {
    protected GameObject parent;

    // ライフサイクル
    protected void onAttach(GameObject parent) { this.parent = parent; }
    public void onStart() {}
    public void onUpdate(double dt) {}
    public void onDraw(Renderer r) {}
    public void onDestroy(){}

    public GameObject getParent() { return parent; }

    
    public <T extends Component> T getComponent(Class<T> type) {
        return parent.getComponent(type);
    }
}
