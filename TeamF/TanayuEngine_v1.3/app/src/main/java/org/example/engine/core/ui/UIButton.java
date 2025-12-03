package org.example.engine.core.ui;

import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import org.example.engine.core.GameObject;
import org.example.engine.core.Renderer;
import org.example.engine.input.Input;
import org.example.engine.scene.SceneManager;
import org.example.engine.core.Component;

public class UIButton extends Component {
    // 中心ピボット矩形
    private double localCX, localCY, width, height;

    private boolean interactable = true;
    private boolean debugDraw = false;

    private Runnable onClick;
    private Runnable onEnter, onExit, onDown, onUp; // ★イベントを“持たせる”

    // 状態
    private boolean hovered = false;
    private boolean pressedInside = false;

    public UIButton(double localCenterX, double localCenterY, double width, double height) {
        this.localCX = localCenterX; this.localCY = localCenterY;
        this.width = width; this.height = height;
    }
    public static UIButton centered(double w, double h) { return new UIButton(0,0,w,h); }

    // Fluent API
    public UIButton setOnClick(Runnable r){ this.onClick=r; return this; }
    public UIButton setOnEnter(Runnable r){ this.onEnter=r; return this; }
    public UIButton setOnExit (Runnable r){ this.onExit =r; return this; }
    public UIButton setOnDown (Runnable r){ this.onDown =r; return this; }
    public UIButton setOnUp   (Runnable r){ this.onUp   =r; return this; }
    public UIButton setInteractable(boolean v){ this.interactable=v; return this; }
    public UIButton setDebugDraw(boolean v){ this.debugDraw=v; return this; }

    public UIButton setLocalCenterAndSize(double cx,double cy,double w,double h){
        this.localCX=cx; this.localCY=cy; this.width=w; this.height=h; return this;
    }
    public UIButton setLocalRectByTopLeft(double left,double top,double w,double h){
        this.width=w; this.height=h; this.localCX=left+w*0.5; this.localCY=top+h*0.5; return this;
    }

    // 読み取り用（UISpriteButtonが使うかもしれないので公開）
    public double getLocalCenterX(){ return localCX; }
    public double getLocalCenterY(){ return localCY; }
    public double getWidth(){ return width; }
    public double getHeight(){ return height; }
    public boolean isHovered(){ return hovered; }
    public boolean isPressedInside(){ return pressedInside; }

    @Override
    public void onUpdate(double dt) {
        if (!interactable) return;

        var cam = SceneManager.I().current().getCamera();
        var p = Input.getMouseWorld(cam);
        double mx = p.getX(), my = p.getY();

        Rect world = computeWorldRect(parent);
        boolean insideNow = (mx >= world.left() && mx <= world.right()
                          && my >= world.top()  && my <= world.bottom());

        // Hover enter/exit
        if (insideNow && !hovered) { hovered = true; if (onEnter != null) onEnter.run(); }
        else if (!insideNow && hovered) { hovered = false; if (onExit != null) onExit.run(); }

        // Down（押下開始が内側）
        if (Input.isMouseTrigger(MouseButton.PRIMARY)) {
            if (insideNow) { pressedInside = true; if (onDown != null) onDown.run(); }
        }

        // Up
        if (Input.isMouseRelease(MouseButton.PRIMARY)) {
            if (pressedInside) {
                if (onUp != null) onUp.run();
                if (insideNow && onClick != null) onClick.run(); // 押下内→離し内で1回だけ
            }
            pressedInside = false;
        }
    }

    @Override
    public void onDraw(Renderer r) {
        if (!debugDraw) return;
        Rect world = computeWorldRect(parent);
        r.strokeRect(world.x - world.w*0.5, world.y - world.h*0.5, world.w, world.h, Color.CYAN, 1.5);
    }

    // Transform合成（親のPosition/Scaleのみ。回転は未対応）
    private Rect computeWorldRect(GameObject go) {
        double wx=0, wy=0, sx=1, sy=1;
        
        var t = go.transform();
        wx += t.position.x; wy += t.position.y;
        sx *= t.scale.x;    sy *= t.scale.y;
        
        double cx = wx + localCX * sx;
        double cy = wy + localCY * sy;
        return new Rect(cx, cy, width * sx, height * sy);
    }
    private static final class Rect {
        final double x,y,w,h; Rect(double x,double y,double w,double h){this.x=x;this.y=y;this.w=w;this.h=h;}
        double left(){return x - w*0.5;} double right(){return x + w*0.5;}
        double top(){return y - h*0.5;}  double bottom(){return y + h*0.5;}
    }
}
