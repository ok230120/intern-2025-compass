package org.example.engine.core.camera;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.transform.Affine;
import javafx.scene.transform.NonInvertibleTransformException;

/**
 * 2Dカメラ（位置／回転[deg]／ズーム）
 * 変換は画面中心を原点として適用：
 *   screen = Translate(cx,cy) * Scale(zoom) * Rotate(rot) * Translate(-x,-y) * world
 */
public class Camera2D {
    private double x, y;          // ワールド座標
    private double rotationDeg;   // 画面回転（度）
    private double zoom = 1.0;    // 拡大率（>0）

    // 直近の合成行列（逆変換用）
    private Affine lastWorldToScreen = new Affine();
    private Affine lastScreenToWorld = new Affine();

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRotationDeg() { return rotationDeg; }
    public double getZoom() { return zoom; }

    public void setPosition(double x, double y) { this.x = x; this.y = y; }
    public void translate(double dx, double dy) { this.x += dx; this.y += dy; }
    public void setRotationDeg(double deg) { this.rotationDeg = deg; }
    public void rotate(double ddeg){this.rotationDeg += ddeg;}
    public void setZoom(double zoom) { this.zoom = Math.max(1e-6, zoom); }

    /** Canvasにカメラ変換を適用（g.save()は呼び出し側で行う想定） */
    public void apply(GraphicsContext g, double canvasW, double canvasH) {
        double cx = canvasW * 0.5, cy = canvasH * 0.5;

        // 合成行列を作成（ワールド→スクリーン）
        Affine A = new Affine();
        A.appendTranslation(cx, cy);
        A.appendScale(zoom, zoom);
        A.appendRotation(rotationDeg);
        A.appendTranslation(-x, -y);

        // 適用
        g.transform(A);

        // 逆変換を保持
        lastWorldToScreen = A;
        try {
            lastScreenToWorld = A.createInverse();
        } catch (NonInvertibleTransformException e) {
            lastScreenToWorld = new Affine(); // フォールバック（ほぼ無いはず）
        }
    }

    /** ワールド→スクリーン座標変換（直近の apply に基づく） */
    public Point2D worldToScreen(double wx, double wy) {
        return lastWorldToScreen.transform(wx, wy);
    }

    /** スクリーン→ワールド座標変換（直近の apply に基づく） */
    public Point2D screenToWorld(double sx, double sy) {
        return lastScreenToWorld.transform(sx, sy);
    }
}
