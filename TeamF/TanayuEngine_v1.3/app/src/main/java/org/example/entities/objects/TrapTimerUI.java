package org.example.entities.objects;

import org.example.engine.core.GameObject;
import org.example.engine.core.RenderSpace;
import org.example.engine.core.transform.Transform;
import org.example.engine.core.ui.UITextBoxFont;
import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.scene.SceneManager;
import org.example.engine.core.SpriteRenderer;
import javafx.scene.image.Image;
/**
 * 30秒から0秒までカウントダウンするタイマーUIオブジェクト。
 * 背景画像とテキスト表示、カウントダウンロジックを内蔵する。
 */
public class TrapTimerUI extends GameObject {

    private UITextBoxFont textBox;
    //private double remainingTime;
    private SpriteRenderer backgroundSprite;

    // 画面サイズをハードコード
    //private static final double SCREEN_WIDTH = 1280;
    //private static final double SCREEN_HEIGHT = 720;
    
    private final String BACKGROUND_IMAGE_PATH = "UI/UI_frame2.png";
    private final String FONT_PATH = "/fonts/Melonano_Ver.1.31.ttf";
    private final String FONT_KEY = "DotFont";

    /**
     * TimerUIオブジェクトのコンストラクタ (引数なし)。
     */
    public TrapTimerUI() {
        // GameObjectの基本設定
        this.setRenderSpace(RenderSpace.SCREEN);
        
        // Transformコンポーネントを追加 (位置は呼び出し側で設定)
        this.addComponent(new Transform());
        
        /** Transformコンポーネントを追加し、位置を設定
        Transform t = this.addComponent(new Transform());
        double timerX = SCREEN_WIDTH - 250; //大きくすると左へ移動
        double timerY = SCREEN_HEIGHT - 200; //大きくすると上へ移動
        t.position = new Position(timerX, timerY);

        t.scale = new Scale(2, 2); //全体の大きさの倍率
        */
        // --- アセットのロード (フォントと背景画像) ---
        AssetStore store = AssetStore.I();
        String sceneId = SceneManager.I().current().getId();
        
        // 1. フォントのロード
        try {
            // loadFontFromResource の引数を2つに変更
            store.loadFontFromResource(FONT_KEY, FONT_PATH);
            System.out.println("TimerUI: Font '" + FONT_KEY + "' loaded.");
        } catch (Exception e) {
             System.err.println("### TimerUI Error: Failed to load font '" + FONT_KEY + "'!");
        }
        
        // 2. 背景画像のロード (4引数)
        Image bgImage = null;
        try {
            bgImage = store.loadImage(BACKGROUND_IMAGE_PATH, Lifetime.SCENE, sceneId);
        } catch (Exception e) {
             System.err.println("### TimerUI Error: Failed to load background image '" + BACKGROUND_IMAGE_PATH + "'!");
        }

        // --- コンポーネントの設定 ---
        
        // 3. 背景画像 (SpriteRenderer)
        this.backgroundSprite = this.addComponent(new SpriteRenderer());
        if (bgImage != null && !bgImage.isError()) {
            this.backgroundSprite.setImage(bgImage);
        } else {
            System.err.println("### TimerUI Error: 背景画像が読み込まれなかったため、表示されません。");
        }

        // 4. テキスト (UITextBoxFont)
        this.textBox = this.addComponent(new UITextBoxFont());
        //this.remainingTime = 30.0;
        this.textBox
            .setLocalCenter(0, 0) // 位置調整
            .setSize(320, 50)     // 幅を 120 に設定
            .setText("30s") // "30s"
            .setFontByKey(FONT_KEY, 60) // フォントサイズ 40
            .setRGBA(1, 1, 1, 1) // 白色
            .setAlign(UITextBoxFont.HAlign.CENTER, UITextBoxFont.VAlign.MIDDLE)
            .setDebugDraw(false);
    }

    /**
     * 毎フレーム呼び出される更新処理。
     * @param dt 前フレームからの経過時間（秒）
     */
    @Override
    public void update(double dt) {
        super.update(dt); 
    }

    /**
     * updateTimerメソッド
     * 表示されている時間を更新する。
     * 0秒未満にならないように調整される。
     * @param remainingTime 更新後の残り時間（秒）
     */
    public void updateTimer(double remainingTime) {
        if (this.textBox != null) {
            // 表示時間を整数にフォーマット ("%.0f")
            double displayTime = Math.max(0.0, remainingTime);
            if (displayTime > 0) {
                this.textBox.setText(String.format("%.0fs", displayTime)); // "29s", "28s"...
            } else {
                this.textBox.setText("0s"); // "0s"
            }
        }
    }
  
}