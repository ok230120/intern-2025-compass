// src/main/java/org/example/engine/physics/Intersections.java
package org.example.engine.physics;

import org.example.engine.physics.colliders.BoxCollider;
import org.example.engine.physics.colliders.CapsuleCollider;
import org.example.engine.physics.colliders.CircleCollider;
import org.example.engine.physics.colliders.Collider;

public final class Intersections {
    private Intersections(){}

    /** 汎用入口：形状の組み合わせに応じて分岐 */
    public static boolean overlap(Collider a, Collider b) {
        if (a instanceof BoxCollider && b instanceof BoxCollider)          return obbObb((BoxCollider)a,(BoxCollider)b);
        if (a instanceof BoxCollider && b instanceof CircleCollider)       return obbCircle((BoxCollider)a,(CircleCollider)b);
        if (a instanceof CircleCollider && b instanceof BoxCollider)       return obbCircle((BoxCollider)b,(CircleCollider)a);
        if (a instanceof CapsuleCollider && b instanceof CapsuleCollider)  return capsuleCapsule((CapsuleCollider)a,(CapsuleCollider)b);
        if (a instanceof CapsuleCollider && b instanceof BoxCollider)      return capsuleObb((CapsuleCollider)a,(BoxCollider)b);
        if (a instanceof BoxCollider && b instanceof CapsuleCollider)      return capsuleObb((CapsuleCollider)b,(BoxCollider)a);
        if (a instanceof CapsuleCollider && b instanceof CircleCollider)   return capsuleCircle((CapsuleCollider)a,(CircleCollider)b);
        if (a instanceof CircleCollider && b instanceof CapsuleCollider)   return capsuleCircle((CapsuleCollider)b,(CircleCollider)a);
        if (a instanceof CircleCollider && b instanceof CircleCollider)    return circleCircle((CircleCollider)a,(CircleCollider)b);
        return false;
    }

    // =========================================================
    // 基本：円×円
    // =========================================================
    private static boolean circleCircle(CircleCollider a, CircleCollider b) {
        double dx = a.cx() - b.cx(), dy = a.cy() - b.cy();
        double R  = a.radiusWorld() + b.radiusWorld();
        return dx*dx + dy*dy <= R*R;
    }

    // =========================================================
    // OBB × OBB （SAT: Aの2軸 + Bの2軸）
    // =========================================================
    private static boolean obbObb(BoxCollider A, BoxCollider B) {
        return satTwo(A, B) && satTwo(B, A);
    }

    /** Bの4隅をAローカルに落として、Aの±half内で投影が重なるか（x軸＆y軸） */
    private static boolean satTwo(BoxCollider A, BoxCollider B) {
        double hw = A.halfW(), hh = A.halfH();
        double[][] corners = cornersWorld(B);
        double[] out = new double[2];

        double minX = +1e18, maxX = -1e18, minY = +1e18, maxY = -1e18;
        for (double[] p : corners) {
            A.worldToLocal(p[0], p[1], out);
            minX = Math.min(minX, out[0]); maxX = Math.max(maxX, out[0]);
            minY = Math.min(minY, out[1]); maxY = Math.max(maxY, out[1]);
        }
        // Aのx軸・y軸での投影が重なっているか
        return !(maxX < -hw || minX > hw || maxY < -hh || minY > hh);
    }

    /** Bのローカル4隅→ワールド座標 */
    private static double[][] cornersWorld(BoxCollider B) {
        double hw = B.halfW(), hh = B.halfH();
        double[][] local = { {-hw,-hh}, { hw,-hh}, { hw, hh}, {-hw, hh} };
        double[] tmp = new double[2];
        double[][] out = new double[4][2];
        for (int i = 0; i < 4; i++) {
            B.localToWorld(local[i][0], local[i][1], tmp);
            out[i][0] = tmp[0]; out[i][1] = tmp[1];
        }
        return out;
    }

    // =========================================================
    // OBB × 円
    // =========================================================
    private static boolean obbCircle(BoxCollider box, CircleCollider cir) {
        double[] q = new double[2];
        box.worldToLocal(cir.cx(), cir.cy(), q); // 円中心を box ローカルへ
        double hw = box.halfW(), hh = box.halfH();
        double rx = clamp(q[0], -hw, hw);
        double ry = clamp(q[1], -hh, hh);
        double dx = q[0] - rx, dy = q[1] - ry;
        double r  = cir.radiusWorld();
        return dx*dx + dy*dy <= r*r;
    }
    private static double clamp(double v, double a, double b){ return v < a ? a : (v > b ? b : v); }

    // =========================================================
    // Capsule ヘルパ（ローカル標準形）
    // =========================================================
    private static class Line { double x1,y1,x2,y2; Line(double a,double b,double c,double d){x1=a;y1=b;x2=c;y2=d;} }

    /** cap のローカル（中心原点・未回転・未スケール）での中心線（縦or横） */
    private static Line capsuleCenterLineLocal(CapsuleCollider cap){
        // double r   = cap.rLocal();
        double len = cap.bridgeLenLocal();
        if (cap.orientation() == CapsuleCollider.Orientation.VERTICAL) {
            return new Line(0, -len*0.5, 0, +len*0.5);
        } else {
            return new Line(-len*0.5, 0, +len*0.5, 0);
        }
    }

    /** 点と線分の距離^2（ローカル） */
    private static double dist2PointSegment(double px, double py, Line s) {
        double vx = s.x2 - s.x1, vy = s.y2 - s.y1;
        double wx = px - s.x1,  wy = py - s.y1;
        double L  = vx*vx + vy*vy;
        double t  = (L <= 1e-12) ? 0.0 : (wx*vx + wy*vy) / L;
        if (t < 0) t = 0; else if (t > 1) t = 1;
        double dx = px - (s.x1 + vx*t);
        double dy = py - (s.y1 + vy*t);
        return dx*dx + dy*dy;
    }

    // =========================================================
    // Capsule × 円
    // =========================================================
    private static boolean capsuleCircle(CapsuleCollider cap, CircleCollider cir) {
        // 円中心を cap ローカルへ → 線分との最近距離と半径和で判定
        double[] q = new double[2];
        cap.worldToLocal(cir.cx(), cir.cy(), q);
        Line s = capsuleCenterLineLocal(cap);
        double d2 = dist2PointSegment(q[0], q[1], s);

        // capローカルはスケールを外している。円半径を同じ空間に合わせる。
        double match = Math.max(cap.sxAbs(), cap.syAbs()); // world→capローカルのスケール合わせ
        double r = cap.rLocal() + cir.radiusWorld() / Math.max(match, 1e-12);
        return d2 <= r*r;
    }

    // =========================================================
    // Capsule × OBB
    // =========================================================
    private static boolean capsuleObb(CapsuleCollider cap, BoxCollider box) {
        // box の4隅を cap ローカルに → そのAABBと線分の最近距離
        double[][] bw = cornersWorld(box);
        double[] q = new double[2];
        double minX = +1e18, maxX = -1e18, minY = +1e18, maxY = -1e18;
        for (double[] p : bw) {
            cap.worldToLocal(p[0], p[1], q);
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
            minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
        }
        Line s = capsuleCenterLineLocal(cap);
        double r = cap.rLocal();
        double d2 = dist2SegmentAABB(s, minX, minY, maxX, maxY);
        return d2 <= r*r;
    }

    /** 線分とAABBの最近距離^2（ローカル） */
    private static double dist2SegmentAABB(Line s, double minX, double minY, double maxX, double maxY) {
        // 端点の距離と、交差している場合は0
        if (segmentAABBIntersect(s, minX, minY, maxX, maxY)) return 0.0;
        double d1 = dist2PointAABB(s.x1, s.y1, minX, minY, maxX, maxY);
        double d2 = dist2PointAABB(s.x2, s.y2, minX, minY, maxX, maxY);
        return Math.min(d1, d2);
    }
    private static double dist2PointAABB(double x, double y, double minX, double minY, double maxX, double maxY) {
        double dx = (x < minX) ? (minX - x) : (x > maxX ? x - maxX : 0);
        double dy = (y < minY) ? (minY - y) : (y > maxY ? y - maxY : 0);
        return dx*dx + dy*dy;
    }

    /** Liang–Barsky 2D クリッピングで線分とAABBの交差を判定（重複定義なし！） */
    private static boolean segmentAABBIntersect(Line s, double minX, double minY, double maxX, double maxY) {
        double[] tt = {0.0, 1.0}; // t0, t1
        double x0 = s.x1, y0 = s.y1, x1 = s.x2, y1 = s.y2;
        double dx = x1 - x0, dy = y1 - y0;
        if (!clip(-dx, x0 - minX, tt)) return false;
        if (!clip( dx, maxX - x0, tt)) return false;
        if (!clip(-dy, y0 - minY, tt)) return false;
        if (!clip( dy, maxY - y0, tt)) return false;
        return true; // t区間が残っていれば交差
    }
    /** クリッピング係数の更新（Javaは参照渡しがないので配列で t0/t1 を更新） */
    private static boolean clip(double p, double q, double[] tt) {
        double t0 = tt[0], t1 = tt[1];
        if (Math.abs(p) < 1e-12) {            // 平行
            if (q < 0) return false;          // 完全に外側
        } else {
            double r = q / p;
            if (p < 0) {                       // 入口側
                if (r > t1) return false;
                if (r > t0) t0 = r;
            } else {                            // 出口側
                if (r < t0) return false;
                if (r < t1) t1 = r;
            }
        }
        tt[0] = t0; tt[1] = t1;
        return true;
    }

    // =========================================================
    // Capsule × Capsule
    // =========================================================
    private static boolean capsuleCapsule(CapsuleCollider a, CapsuleCollider b) {
        // a のローカル空間に b の線分端点を落として最近距離を取る
        Line sa = capsuleCenterLineLocal(a);
        Line sb = capsuleCenterLineLocal(b);

        // bローカル端点 → ワールド
        double[] p1w = new double[2], p2w = new double[2];
        b.localToWorld(sb.x1, sb.y1, p1w);
        b.localToWorld(sb.x2, sb.y2, p2w);

        // → aローカル
        double[] q = new double[2];
        a.worldToLocal(p1w[0], p1w[1], q); double bx1 = q[0], by1 = q[1];
        a.worldToLocal(p2w[0], p2w[1], q); double bx2 = q[0], by2 = q[1];

        double d2 = dist2Segments(sa.x1, sa.y1, sa.x2, sa.y2, bx1, by1, bx2, by2);

        // 半径は aローカルで合わせる：ra_local + rb_world を aローカルに換算
        double ra = a.rLocal();
        double scaleMatch = Math.max(a.sxAbs(), a.syAbs());
        // b のローカル半径に b のワールドスケールを掛けたものを aローカルへ合わせる
        double rbWorld = b.rLocal() * Math.max(b.sxAbs(), b.syAbs());
        double rb = rbWorld / Math.max(scaleMatch, 1e-12);

        double R = ra + rb;
        return d2 <= R*R;
    }

    /** 2線分の最近距離^2（標準式）*/
    private static double dist2Segments(double x1,double y1,double x2,double y2,
                                        double x3,double y3,double x4,double y4) {
        double[] pts = closestPointsOnSegments(x1,y1,x2,y2, x3,y3,x4,y4);
        double dx = pts[0] - pts[2], dy = pts[1] - pts[3];
        return dx*dx + dy*dy;
    }

    /** 2線分の最近点（ax,ay,bx,by を返す） */
    private static double[] closestPointsOnSegments(double x1,double y1,double x2,double y2,
                                                    double x3,double y3,double x4,double y4){
        double EPS = 1e-12;
        double ux=x2-x1, uy=y2-y1;
        double vx=x4-x3, vy=y4-y3;
        double wx=x1-x3, wy=y1-y3;

        double a=ux*ux+uy*uy;
        double b=ux*vx+uy*vy;
        double c=vx*vx+vy*vy;
        double d=ux*wx+uy*wy;
        double e=vx*wx+vy*wy;
        double D=a*c-b*b;

        double sc, sD=D, tc, tD=D;

        if (D < EPS) { // ほぼ平行
            sc = 0.0;  sD = 1.0;
            tc = (b > c ? d / b : e / c);
            tD = 1.0;
        } else {
            sc = (b*e - c*d);
            tc = (a*e - b*d);
            if (sc < 0) { sc = 0; tc = e;   tD = c; }
            else if (sc > sD) { sc = sD; tc = e + b; tD = c; }
        }

        if (tc < 0) {
            tc = 0;
            if (-d < 0) sc = 0;
            else if (-d > a) sc = sD;
            else { sc = -d; sD = a; }
        } else if (tc > tD) {
            tc = tD;
            if ((-d + b) < 0) sc = 0;
            else if ((-d + b) > a) sc = sD;
            else { sc = (-d + b); sD = a; }
        }

        sc = (Math.abs(sc) < EPS) ? 0 : sc / sD;
        tc = (Math.abs(tc) < EPS) ? 0 : tc / tD;

        double ax = x1 + sc * ux;
        double ay = y1 + sc * uy;
        double bx = x3 + tc * vx;
        double by = y3 + tc * vy;
        return new double[]{ax, ay, bx, by};
    }
}
