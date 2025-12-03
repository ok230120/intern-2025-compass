package org.example.engine.core;

import org.example.engine.core.transform.*;
import javafx.scene.image.Image;

public class SpriteRenderer extends Component {
    private Image image; 

    private boolean useSrc = false;
    private double sx, sy, sw, sh;

    public void setImage(Image image) { this.image = image; }
    public Image getImage() { return image; }

    
    /** スプライトシートの一部を描く */
    public void setSourceRect(double sx, double sy, double sw, double sh) {
        this.useSrc = true;
        this.sx = sx; this.sy = sy; this.sw = sw; this.sh = sh;
    }
    /** フル画像を描く */
    public void clearSourceRect() { this.useSrc = false; }

    @Override
    public void onDraw(Renderer r) {
        if (image == null) return;

        Transform t = getComponent(Transform.class);
        double x=0, y=0, rot=0, scx=1, scy=1;

        if (t != null) {
            x = t.position.x;
            y = t.position.y;
            rot = t.rotation.z;
            scx = t.scale.x;
            scy = t.scale.x; 
        }

       if (useSrc) {
            double pivotX = sw * 0.5;
            double pivotY = sh * 0.5;
            r.drawSubImageWithOrigin(image, sx, sy, sw, sh, x, y, rot, scx, scy, pivotX, pivotY);
        } else {
            // フル画像（中心回り）
            r.drawImageCenter(image, x, y, rot, scx, scy);
        }
    }
}
