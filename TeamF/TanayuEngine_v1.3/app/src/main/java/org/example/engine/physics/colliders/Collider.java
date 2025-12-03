// org/example/engine/physics/colliders/Collider.java
package org.example.engine.physics.colliders;

import org.example.engine.core.Component;
import org.example.engine.core.Renderer;
import org.example.engine.core.transform.Transform;
import java.util.concurrent.atomic.AtomicLong;

public abstract class Collider extends Component {
    private static final AtomicLong SEQ = new AtomicLong(1);
    private final long id = SEQ.getAndIncrement();

    protected double offsetX = 0, offsetY = 0;
    protected boolean isTrigger = false, debugDraw = false;
    protected int layer = 0, mask = ~0;
    private boolean enabled = true;

    public long id(){ return id; }
    public boolean enabled(){ return enabled; }
    public Collider setEnabled(boolean e){ enabled=e; return this;}
    public int layer(){ return layer; }
    public Collider setLayer(int l){ layer=l; return this; }
    public int mask(){ return mask; }
    public Collider setMask(int m){ mask=m; return this; }
    public Collider setTrigger(boolean t){ isTrigger=t; return this; }
    public Collider setOffset(double x,double y){ offsetX=x; offsetY=y; return this; }
    public Collider setDebug(boolean d){ debugDraw=d; return this; }

    protected Transform tf(){ return getComponent(Transform.class); }

    // ---- ワールド姿勢（中心・回転・スケール）----
    public double cx(){ var t=tf(); return (t!=null?t.position.x:0) + offsetX; }
    public double cy(){ var t=tf(); return (t!=null?t.position.y:0) + offsetY; }
    public double sxAbs(){ var t=tf(); return Math.abs(t!=null?t.scale.x:1); }
    public double syAbs(){ var t=tf(); return Math.abs(t!=null?t.scale.y:1); }
    public double rotRad(){ var t=tf(); return Math.toRadians(t!=null?t.rotation.z:0.0); }

    // ---- ワールド→ローカル変換（回転・スケールを外し中心へ）----
    // pWorld を自分のローカルへ（中心原点・未回転・未スケール）
    public void worldToLocal(double wx,double wy, double[] out){ // out[0]=lx,out[1]=ly
        double c = cx(),  s = cy();
        double theta = -rotRad(); // 逆回転
        double cos = Math.cos(theta), sin = Math.sin(theta);
        double x = wx - c, y = wy - s;
        // 逆回転
        double rx =  cos*x + sin*y;
        double ry = -sin*x + cos*y;
        // 逆スケール
        out[0] = (sxAbs()>1e-12)? rx / sxAbs() : rx;
        out[1] = (syAbs()>1e-12)? ry / syAbs() : ry;
    }

    // ローカル→ワールド（デバッグ描画で利用）
    public void localToWorld(double lx,double ly, double[] out){
        double x = lx * sxAbs(), y = ly * syAbs();
        double theta = rotRad(), cos = Math.cos(theta), sin = Math.sin(theta);
        double rx =  cos*x - sin*y;
        double ry =  sin*x + cos*y;
        out[0] = rx + cx();
        out[1] = ry + cy();
    }

    @Override public void onDraw(Renderer r){ if (debugDraw) drawDebug(r); }

    public void onCollisionEnter(Collider other) {}
    public void onCollisionStay(Collider other) {}
    public void onCollisionExit(Collider other) {}

    protected abstract void drawDebug(Renderer r);

    // AABBユーティリティ
    public static final class AABB { public double minX,minY,maxX,maxY;
        public AABB(double minX,double minY,double maxX,double maxY){this.minX=minX;this.minY=minY;this.maxX=maxX;this.maxY=maxY;}
    }
}
