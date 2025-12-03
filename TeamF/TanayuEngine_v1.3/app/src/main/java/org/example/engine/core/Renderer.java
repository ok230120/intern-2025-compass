package org.example.engine.core;


import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.geometry.VPos;
import javafx.scene.text.TextAlignment;


public class Renderer {
    private final GraphicsContext g;

    public Renderer(GraphicsContext g) { this.g = g; }

    public void clear(double w, double h) {
        g.clearRect(0, 0, w, h);
    }

    // スプライトシート用：部分描画（src矩形）＋ピボット
    public void drawSubImageWithOrigin(
            Image img,
            double srcX, double srcY, double srcW, double srcH,
            double x, double y, double rotationDeg, double scaleX, double scaleY,
            double pivotX, double pivotY
    ) {
        if (srcW <= 0 || srcH <= 0) return;
        g.save();
        g.translate(x, y);
        g.rotate(rotationDeg);
        g.scale(scaleX, scaleY);
        // System.out.printf(
        // "[drawSub] src=(%.1f,%.1f,%.1f,%.1f) dst=(x=%.1f,y=%.1f) rot=%.2f° scale=(%.3f,%.3f) pivot=(%.1f,%.1f)%n",
        // srcX, srcY, srcW, srcH, x, y, rotationDeg, scaleX, scaleY, pivotX, pivotY
        // );
        g.drawImage(img, srcX, srcY, srcW, srcH, -pivotX, -pivotY, srcW, srcH);
        g.restore();
    }

    /** 画像中心を原点にして描画（回転の中心＝画像中央） */
    public void drawImageCenter(Image img, double x, double y, double rotationDeg, double sx, double sy) {
        double w = img.getWidth(), h = img.getHeight();
        drawSubImageWithOrigin(img, 0, 0, w, h, x, y, rotationDeg, sx, sy, w * 0.5, h * 0.5);
    }

    public void strokeRect(double x, double y, double w, double h, Color color, double lineWidth) {
        var prevStroke = g.getStroke();
        var prevWidth  = g.getLineWidth();
        g.setStroke(color);
        g.setLineWidth(lineWidth);
        g.strokeRect(x, y, w, h);
        g.setStroke(prevStroke);
        g.setLineWidth(prevWidth);
    }

    /**
     * 左上基準（x=左, y=上）でテキストを描画します。
     * アライメントや折り返しは呼び出し側で座標を調整済みの前提
     */
    public void fillText(String text, double x, double y, Color color, Font font) {
        if (text == null || text.isEmpty() || color == null || font == null) return;

        g.save(); // 既存状態を退避

        // 状態を設定（呼び出し後に元へ戻す）
        g.setFill(color);
        g.setFont(font);
        g.setTextAlign(TextAlignment.LEFT); // x は行頭の左端として扱う
        g.setTextBaseline(VPos.TOP);        // y は行の上端として扱う

        g.fillText(text, x, y);

        g.restore(); // 元の状態へ
    }

    public GraphicsContext raw() { return g; }
}
