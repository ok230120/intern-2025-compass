// org/example/engine/physics/colliders/CapsuleCollider.java
package org.example.engine.physics.colliders;

import org.example.engine.core.Renderer;

public class CapsuleCollider extends Collider {
    public enum Orientation { VERTICAL, HORIZONTAL }
    private double width, height;
    private Orientation orientation = Orientation.VERTICAL;

    public CapsuleCollider(double w,double h, Orientation o){ width=w; height=h; orientation=o; }
    public CapsuleCollider setSize(double w,double h){ width=w; height=h; return this; }
    public CapsuleCollider setOrientation(Orientation o){ orientation=o; return this; }
    public CapsuleCollider.Orientation orientation(){ return orientation; }

    // ローカル軸での半径 r と “橋” 長さ len
    public double rLocal(){
        return (orientation==Orientation.VERTICAL) ? (width*0.5) : (height*0.5);
    }
    public double bridgeLenLocal(){
        if (orientation==Orientation.VERTICAL) return Math.max(0, height - width);
        else                                   return Math.max(0, width  - height);
    }

    // デバッグ：回転込みで矩形＋半円を描画
    @Override
    protected void drawDebug(Renderer r) {
        var g = r.raw();
        g.save();
        g.translate(cx(), cy());
        g.rotate(Math.toDegrees(rotRad()));
        g.scale(sxAbs(), syAbs());

        double rads = rLocal();          // 半径 r
        double len  = bridgeLenLocal();  // 橋の長さ（円中心間の距離 - 2r ではなく、矩形の実寸）

        g.setLineWidth(1);
        g.setStroke(javafx.scene.paint.Color.ORANGE);

        if (orientation == Orientation.VERTICAL) {
            // 円の中心は y = ± len/2
            if (len > 0) {
                // 橋（矩形）は、幅=2r、高さ=len。上端は y = -len/2、左端は x = -r
                g.strokeRect(-rads, -len * 0.5, rads * 2, len);
            }
            // 上の半円：中心 (0, -len/2) を半径 r で描く
            g.strokeOval(-rads, -len * 0.5 - rads, rads * 2, rads * 2);
            // 下の半円：中心 (0, +len/2)
            g.strokeOval(-rads,  len * 0.5 - rads, rads * 2, rads * 2);
        } else {
            // 円の中心は x = ± len/2
            if (len > 0) {
                // 橋（矩形）は、高さ=2r、幅=len。左端は x = -len/2、上端は y = -r
                g.strokeRect(-len * 0.5, -rads, len, rads * 2);
            }
            // 左の半円：中心 (-len/2, 0)
            g.strokeOval(-len * 0.5 - rads, -rads, rads * 2, rads * 2);
            // 右の半円：中心 (+len/2, 0)
            g.strokeOval( len * 0.5 - rads, -rads, rads * 2, rads * 2);
        }

        // 参考：中心線（円中心間）
        g.setStroke(javafx.scene.paint.Color.rgb(255,165,0,0.6));
        if (orientation == Orientation.VERTICAL) {
            g.strokeLine(0, -len * 0.5, 0,  len * 0.5);
        } else {
            g.strokeLine(-len * 0.5, 0,  len * 0.5, 0);
        }

        g.restore();
    }
}
