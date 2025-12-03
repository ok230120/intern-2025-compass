package org.example.engine.input;

import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.geometry.Point2D;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.example.engine.core.camera.Camera2D;

/**
 * 入力管理（Keyboard + Mouse）
 *
 * キー：
 *  - isDown / isTrigger / isRelease
 * マウス：
 *  - isMouseDown / isMouseTrigger / isMouseRelease
 *  - getMouseX/Y（Canvas内のスクリーン座標）
 *  - getMouseDX/DY（前フレームとの差分）
 *  - getWheelDelta（このフレームのスクロール量の合計）
 *  - getMouseWorld(cam)（カメラからワールド座標に変換）
 *
 * 使い方：
 *  - JavaFX起動時に一度だけ Input.attach(scene, canvas) を呼ぶ
 *  - 毎フレームの先頭で Input.beginFrame() を呼ぶ（Engine側ですでに呼んでいるなら不要）
 */
public final class Input {
    private Input() {}

    // ===== Keyboard =====
    private static final Set<KeyCode> down = new HashSet<>();
    private static final Set<KeyCode> pressedQueue = new HashSet<>();
    private static final Set<KeyCode> releasedQueue = new HashSet<>();
    private static final Set<KeyCode> pressedThisFrame = new HashSet<>();
    private static final Set<KeyCode> releasedThisFrame = new HashSet<>();

    // ===== Mouse =====
    private static final Set<MouseButton> mouseDown = new HashSet<>();
    private static final Set<MouseButton> mousePressedQueue = new HashSet<>();
    private static final Set<MouseButton> mouseReleasedQueue = new HashSet<>();
    private static final Set<MouseButton> mousePressedThisFrame = new HashSet<>();
    private static final Set<MouseButton> mouseReleasedThisFrame = new HashSet<>();
    private static double mouseX, mouseY;        // Canvas内座標（左上原点）
    private static double prevMouseX, prevMouseY;
    private static double wheelDelta;            // 1フレーム合計（上:+ / 下:-）

    // ===== ライフサイクル =====
    public static void beginFrame() {
        // keyboard
        pressedThisFrame.clear();
        releasedThisFrame.clear();
        pressedThisFrame.addAll(pressedQueue);
        releasedThisFrame.addAll(releasedQueue);
        pressedQueue.clear();
        releasedQueue.clear();

        // mouse
        mousePressedThisFrame.clear();
        mouseReleasedThisFrame.clear();
        mousePressedThisFrame.addAll(mousePressedQueue);
        mouseReleasedThisFrame.addAll(mouseReleasedQueue);
        mousePressedQueue.clear();
        mouseReleasedQueue.clear();

        // delta / wheel
        prevMouseX = mouseX;
        prevMouseY = mouseY;
        wheelDelta = 0.0;
    }

    // ===== Attach =====
    public static void attach(Scene scene, Canvas canvas) {
        // --- Keyboard
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (!down.contains(e.getCode())) {
                down.add(e.getCode());
                pressedQueue.add(e.getCode());
            }
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            down.remove(e.getCode());
            releasedQueue.add(e.getCode());
        });

        // --- Mouse Buttons
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            MouseButton b = e.getButton();
            if (!mouseDown.contains(b)) {
                mouseDown.add(b);
                mousePressedQueue.add(b);
            }
            updateMousePositionFromEvent(e, canvas);
        });
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            MouseButton b = e.getButton();
            mouseDown.remove(b);
            mouseReleasedQueue.add(b);
            updateMousePositionFromEvent(e, canvas);
        });

        // --- Cursor move/drag
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, e -> updateMousePositionFromEvent(e, canvas));
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> updateMousePositionFromEvent(e, canvas));

        // --- Wheel
        scene.addEventFilter(ScrollEvent.SCROLL, e -> {
            // JavaFXは上方向スクロールが正
            wheelDelta += e.getDeltaY();
        });
    }

    private static void updateMousePositionFromEvent(MouseEvent e, Canvas canvas) {
        // Scene座標 -> Canvasローカル座標（親のTransformにも対応）
        var pt = canvas.sceneToLocal(e.getSceneX(), e.getSceneY());
        mouseX = pt.getX();
        mouseY = pt.getY();
    }

    // ===== Keyboard Queries =====
    public static boolean isDown(KeyCode c)    { return down.contains(c); }
    public static boolean isTrigger(KeyCode c) { return pressedThisFrame.contains(c); }
    public static boolean isRelease(KeyCode c) { return releasedThisFrame.contains(c); }

    // ===== Mouse Queries =====
    public static boolean isMouseDown(MouseButton b)    { return mouseDown.contains(b); }
    public static boolean isMouseTrigger(MouseButton b) { return mousePressedThisFrame.contains(b); }
    public static boolean isMouseRelease(MouseButton b) { return mouseReleasedThisFrame.contains(b); }

    public static double getMouseX() { return mouseX; }
    public static double getMouseY() { return mouseY; }
    public static double getMouseDX() { return mouseX - prevMouseX; }
    public static double getMouseDY() { return mouseY - prevMouseY; }
    public static double getWheelDelta() { return wheelDelta; }

    /** 現在のマウス位置をワールド座標に変換（カメラ必須） */
    public static Point2D getMouseWorld(Camera2D cam) {
        return cam.screenToWorld(mouseX, mouseY);
    }

    /** フォーカス喪失などで一括クリアしたいとき */
    public static void clearAll() {
        down.clear();
        pressedQueue.clear();   releasedQueue.clear();
        pressedThisFrame.clear(); releasedThisFrame.clear();

        mouseDown.clear();
        mousePressedQueue.clear(); mouseReleasedQueue.clear();
        mousePressedThisFrame.clear(); mouseReleasedThisFrame.clear();
        prevMouseX = mouseX;
        prevMouseY = mouseY;
        wheelDelta = 0.0;
    }

    // IME確定済みの「文字列」を受け取るキュー（KEY_TYPEDベース）
    private static final ConcurrentLinkedQueue<String> typedQueue = new ConcurrentLinkedQueue<>();

    // Sceneに文字入力フックをインストール（アプリ起動時に1回呼ぶ）
    public static void installTextCapture(Scene scene) {
        // KEY_TYPED は IME 確定後の文字が e.getCharacter() に入る
        scene.addEventFilter(KeyEvent.KEY_TYPED, e -> {
            String ch = e.getCharacter();
            if (ch == null || ch.isEmpty()) return;

            // Enter/Tab など制御系は除外（Backspaceは "\b" が来るので通す）
            char c0 = ch.charAt(0);
            if (c0 == '\r' || c0 == '\n' || c0 == '\t') return;

            typedQueue.add(ch);
            // ゲーム側で扱うので、必要なら消費
            e.consume();
        });
    }

    // フレーム毎に入力されたテキストを一括取得してクリア
    public static String drainTypedText() {
        StringBuilder sb = new StringBuilder();
        String s;
        while ((s = typedQueue.poll()) != null) sb.append(s);
        return sb.toString();
    }
}
