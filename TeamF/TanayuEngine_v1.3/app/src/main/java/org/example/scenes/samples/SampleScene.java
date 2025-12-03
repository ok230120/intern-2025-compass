package org.example.scenes.samples;


import org.example.engine.core.*;
import org.example.engine.input.Input;
import org.example.engine.core.transform.*;
import org.example.engine.scene.Scene;
import org.example.entities.samples.Player;
import org.example.engine.debug.*;
import org.example.engine.physics.colliders.*;
import org.example.engine.physics.colliders.CapsuleCollider.Orientation;

import javafx.scene.input.KeyCode;

public class SampleScene extends Scene {
    @Override public void onEnter() {
        // シーン固有IDは Scene 基底側で生成される

        /* カメラ設定 */
        camera.setPosition(0, 0);

        /* プレイヤー生成 */
        var p = add(new Player());
        p.transform().scale = new Scale(0.7, 0.7);
        p.addComponent(new CapsuleCollider(170,320,Orientation.VERTICAL))
         .setOffset(0, 0)
         .setDebug(true);

        // FPSカウンター生成
        var fpsHud = add(new GameObject());
        fpsHud.addComponent(new FPSCounter());
        fpsHud.setRenderSpace(RenderSpace.SCREEN);
        fpsHud.addComponent(new Transform()).setPosition(8, 20);;

    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if(Input.isDown(KeyCode.UP)) camera.translate(0, -7);
        if(Input.isDown(KeyCode.DOWN)) camera.translate(0, 7);
        if(Input.isDown(KeyCode.LEFT)) camera.translate(-7, 0);
        if(Input.isDown(KeyCode.RIGHT)) camera.translate(7, 0);
        if(Input.isDown(KeyCode.Q)) camera.rotate(-2);
        if(Input.isDown(KeyCode.E)) camera.rotate(2);
    }
}
