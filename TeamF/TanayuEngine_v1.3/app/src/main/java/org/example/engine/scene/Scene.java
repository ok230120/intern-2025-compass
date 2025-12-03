package org.example.engine.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.example.engine.core.GameObject;
import org.example.engine.core.RenderSpace;
import org.example.engine.core.Renderer;
import org.example.engine.core.camera.Camera2D;

public class Scene {
    protected final List<GameObject> objects = new ArrayList<>();
    private final String id = UUID.randomUUID().toString();

    protected final Camera2D camera = new Camera2D();
    public Camera2D getCamera() { return camera; }

    public String getId() { return id; }
    public <T extends GameObject> T add(T obj) { objects.add(obj); return obj; }

    /** 指定クラスと完全一致するオブジェクトをすべて取得 */
    public <T extends GameObject> List<T> getAllClassObject(Class<T> type) {
        var snapshot = new ArrayList<>(objects);
        List<T> out = new ArrayList<>();
        for (GameObject o : snapshot) {
            if (o.getClass() == type) out.add(type.cast(o));
        }
        return out;
    }

    /** 指定クラスと完全一致する先頭の1件を取得 */
    public <T extends GameObject> T getFirstClassObject(Class<T> type) {
        for (GameObject o : objects) {
            if (o.getClass() == type) return type.cast(o);
        }
        return null;
    }

    /** 指定の GameObject を削除（onDestroy() 実行後にリストから外す） */
    public <T extends GameObject> boolean remove(T obj) {
        if (obj == null) return false;
        // リストに存在するか確認してから破棄処理
        int idx = objects.indexOf(obj);
        if (idx < 0) return false;
        try {
            obj.onDestroy();
        } finally {
            objects.remove(idx);
        }
        return true;
    }

    /** すべてのオブジェクトを削除（各 onDestroy() 実行後に一括クリア） */
    public void clearAllObjects() {
        // スナップショット上で順に破棄してから実体をクリア
        var snapshot = new ArrayList<>(objects);
        for (GameObject o : snapshot) {
            try {
                o.onDestroy();
            } catch (Exception ignored) {
                // 個別エラーで全体が止まらないようにしておく
            }
        }
        objects.clear();
    }

    public void onEnter() {}

    public void onExit() {
        // シーン離脱時に全オブジェクトを確実に破棄
        clearAllObjects();
    }

    public void update(double dt) {
        var snapshot = new ArrayList<>(objects);
        for (GameObject o : snapshot) if (o.active) o.update(dt);
        objects.removeIf(o -> {
            if(o.active == false){
                o.onDestroy();;
                return true;
            };
            return false;
        });
    }

    public void drawWorld(Renderer r) {
        for (GameObject o : objects) if (o.getRenderSpace() == RenderSpace.WORLD) o.draw(r);
    }

    public void drawUI(Renderer r){
        for (GameObject o : objects) if (o.getRenderSpace() == RenderSpace.SCREEN) o.draw(r);
    }
}
