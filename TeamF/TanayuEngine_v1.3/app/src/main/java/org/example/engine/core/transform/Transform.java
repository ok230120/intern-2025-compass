package org.example.engine.core.transform;

import org.example.engine.core.Component;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
public class Transform extends Component {
    public Position position = new Position(0, 0);
    public Rotation rotation = new Rotation(0); // degrees
    public Scale scale = new Scale(1, 1);

    Transform(double positionX, double positionY,
              double rotationZ,
              double scaleX, double scaleY){
        this.position = new Position (positionX,positionY);
        this.rotation = new Rotation(rotationZ);
        this.scale = new Scale(scaleX, scaleY);
    }

    // ----- 操作用 -----
    public Transform setPosition(double x, double y) {
        this.position = new Position(x, y);
        return this;
    }
    public Transform translate(double dx, double dy) {
        setPosition(position.x + dx, position.y + dy);
        return this;
    }
    public Transform setRotationDeg(double deg) {
        this.rotation = new Rotation(deg);
        return this;
    }
    public Transform rotateDeg(double ddeg) {
        setRotationDeg(rotation.z + ddeg);
        return this;
    }
    public Transform setScale(double sx, double sy) {
        this.scale = new Scale(sx, sy);
        return this;
    }
    public Transform scaleBy(double mx, double my) {
        setScale(scale.x * mx, scale.y * my);
        return this;
    }

}
