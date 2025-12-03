// org/example/engine/physics/colliders/BoxCollider.java
package org.example.engine.physics.colliders;

import org.example.engine.core.Renderer;
import javafx.scene.paint.Color;

public class BoxCollider extends Collider {
    private double width, height;
    public BoxCollider(double w,double h){ width=w; height=h; }
    public BoxCollider setSize(double w,double h){ width=w; height=h; return this; }

    public double halfW(){ return (width  * 0.5); }
    public double halfH(){ return (height * 0.5); }

    // デバッグは実際に回転して描く
    @Override protected void drawDebug(Renderer r) {
        var g = r.raw();
        g.save();
        g.translate(cx(), cy());
        g.rotate(Math.toDegrees(rotRad()));
        g.scale(sxAbs(), syAbs());
        g.setStroke(Color.LIME);
        g.strokeRect(-halfW(), -halfH(), width, height);
        // 中心十字
        g.strokeLine(-6,0,6,0); g.strokeLine(0,-6,0,6);
        g.restore();
    }
}
