// src/main/java/org/example/samples/FpsCounter.java
package org.example.engine.debug;

import org.example.engine.core.Component;
import org.example.engine.core.Renderer;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

public class FPSCounter extends Component {
    private double accum = 0;
    private int frames = 0;
    private double fps = 0;

    @Override public void onUpdate(double dt) {
        accum += dt; frames++;
        if (accum >= 0.5) { fps = frames / accum; frames = 0; accum = 0; }
    }

    @Override public void onDraw(Renderer r) {
        var g = r.raw();
        g.setFill(Color.web("#173249"));
        g.setFont(Font.font(16));
        g.fillText(String.format("FPS: %.1f", fps), 8, 20);
    }
}
