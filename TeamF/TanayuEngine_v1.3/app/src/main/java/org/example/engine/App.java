// src/main/java/org/example/App.java
package org.example.engine;

import org.example.engine.input.Input;
import org.example.engine.scene.SceneManager;
import org.example.scenes.TitleScene;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * エントリポイント。
 * - Canvas を作成してシーングラフへ追加
 * - Engine に Canvas を渡してゲームループ開始
 * - SceneManager に最初のシーンを設定
 */
public class App extends Application {
    private Engine engine;

    @Override
    public void start(Stage stage) {
        var root = new StackPane();
        var canvas = new Canvas(1280, 720);
        root.getChildren().add(canvas);
        var scene = new Scene(root);

        Input.attach(scene, canvas);
        Input.installTextCapture(scene);

        stage.setScene(scene);
        stage.setTitle("My Game");
        stage.show();

        engine = new Engine(canvas);
        SceneManager.I().set(new TitleScene());
        engine.start();
    }

    @Override
    public void stop() {
        if (engine != null) engine.stop();
    }

    public static void main(String[] args) {
        System.setProperty("javafx.animation.pulse", "7");
        launch(args);
    }
}
