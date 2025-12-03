// org/example/engine/physics/colliders/CircleCollider.java
package org.example.engine.physics.colliders;

import org.example.engine.core.Renderer;
import javafx.scene.paint.Color;

public class CircleCollider extends Collider {
    private double radius;
    public CircleCollider(double r){ radius=r; }
    public CircleCollider setRadius(double r){ radius=r; return this; }
    public double radiusWorld(){ return radius * Math.max(sxAbs(), syAbs()); }

    @Override protected void drawDebug(Renderer r) {
        var g = r.raw();
        double rw = radiusWorld();
        g.setStroke(Color.CYAN);
        g.strokeOval(cx()-rw, cy()-rw, rw*2, rw*2);
    }
}
