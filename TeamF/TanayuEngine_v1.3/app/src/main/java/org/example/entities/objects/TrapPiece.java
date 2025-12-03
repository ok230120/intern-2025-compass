package org.example.entities.objects;

import java.util.Objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.Animator;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;

/**
 * トラップ設置フェーズで盤面に表示されるトラップを表すGameObject。
 * プレイヤー(OまたはX)に応じて異なるアニメーションを表示する。
 * Fieldクラスによって生成・管理される。
 */
public class TrapPiece extends GameObject{
    // Oプレイヤー用トラップのアニメーション画像パス
    private final String trapA_Path = "Trap/46_56_trape_A_anim.png";
    // Xプレイヤー用トラップのアニメーション画像パス
    private final String trapB_Path = "Trap/46_56_trape_A_anim.png";

    /** アニメーションを管理するコンポーネント */
    private Animator animator;

    /** このトラップを設置したプレイヤー (1: O, -1: X) */
    private int player;

    /**
     * TrapPieceオブジェクトのコンストラクタ。
     * @param player このトラップを設置するプレイヤー (1 or -1)
     */
    public TrapPiece(int player){
        this.player = player; // 所有プレイヤーを設定
        addComponent(new Transform()) // 位置・回転・スケールを管理するTransformコンポーネントを追加
        .scale = new Scale(3, 3); 
        animator = addComponent(new Animator()); // アニメーション用コンポーネントを追加
        registerAnim(); // アニメーションクリップを登録

        // プレイヤーIDに応じて初期アニメーションを再生
        if(this.player > 0) playIfChanged("trapA_idle"); // Oなら "trapA_idle"
        else if(this.player < 0) playIfChanged("trapB_idle"); // Xなら "trapB_idle"
    }

    /**
     * アニメーションクリップをAnimatorコンポーネントに登録する。
     * AssetStoreから画像ファイルを読み込み、クリップ名とアニメーション設定を紐付ける。
     */
    private void registerAnim(){
        // 現在のシーンIDとAssetStoreのインスタンスを取得
        String sceneId = SceneManager.I().current().getId();
        AssetStore store = AssetStore.I();
        // Animatorコンポーネントへの参照を再取得（nullチェック付き）
        animator = Objects.requireNonNull(getComponent(Animator.class), "Animator missing");
        
        // --- プレイヤーO用 ("trapA_idle") のアニメーションクリップを登録 ---
        // 画像を読み込む
        var image = store.loadImage(trapA_Path, Lifetime.SCENE, sceneId);
        // クリップ名、画像、フレームサイズ(64x64)、フレーム数(横7x縦3)、
        // 開始/終了フレーム(7-7)、フレームレート(12fps)、ループ設定(LOOP)を指定して追加
        animator.addClip("trapA_idle", new Animator.Clip(image, 46, 56, 5, 2, 1, 10, 12, Animator.Wrap.LOOP));
        
        // --- プレイヤーX用 ("trapB_idle") のアニメーションクリップを登録 ---
        image = store.loadImage(trapB_Path, Lifetime.SCENE, sceneId);
        animator.addClip("trapB_idle", new Animator.Clip(image, 46, 56, 5, 2, 1, 10, 12, Animator.Wrap.LOOP));
    }

    /**
     * このトラップピースの所有プレイヤーIDを取得する。
     * @return プレイヤーID (1 or -1)
     */
    public int getPlayer() {
        return player;
    }

    /**
     * 指定されたアニメーションクリップを再生する。
     * ただし、すでに同じクリップが再生中の場合は何もしない（不要な切り替えを防ぐ）。
     * @param clip 再生するクリップ名
     */
    private void playIfChanged(String clip) {
        // 現在再生中のクリップがない、または指定されたクリップ名と異なる場合のみ再生
        if (animator.currentClip() == null || !animator.currentClip().equals(clip)) {
            animator.play(clip); // Animatorコンポーネントに再生を指示
        }
    }
}