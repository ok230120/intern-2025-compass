package org.example.entities.components;

import java.util.ArrayList;
import java.util.List;
import java.util.Random; // 抽選フェーズでのランダムな先行決定に使用

import org.example.engine.core.Component;
import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Transform;
import org.example.engine.core.ui.UITextBoxFont;
import org.example.engine.core.ui.UITextBoxFont.HAlign;
import org.example.engine.core.ui.UITextBoxFont.VAlign;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.Field; // Fieldオブジェクトへの参照に使用
import org.example.entities.objects.ResultPhaseBgm;
import org.example.entities.objects.game.GameEndButton;
import org.example.entities.objects.game.ModeSelectButton;
import org.example.entities.objects.game.RematchButton;

/**
 * ゲーム全体の進行状態、スコア、現在のフェーズなどを管理する中心的なコンポーネント。
 * 各フェーズマネージャー (TrapFaseManager, BattleFaseManager) の生成と切り替えを行う。
 */
public class GameManager extends Component {

    /** ゲーム全体の進行状態を表す列挙型 */
    public enum State{
        None,        // 初期状態（または未定義）
        Trap,        // トラップ設置フェーズ
        Lottery,     // 先行後攻抽選フェーズ
        Battle,      // バトル（コマ設置）フェーズ
        RoundEnd,    // ラウンド終了処理中
        GameEnd      // ゲーム（シリーズ）終了
    }
    /** 現在のゲーム進行状態 */
    private State gameState = State.None;
    /** 現在アクティブなフェーズマネージャーを持つGameObject */
    private GameObject faseManager;
    /** 盤面オブジェクト(Field)への参照 */
    private Field field;

    /** 勝利に必要なラウンド数 (例: 1本先取なら1, 2本先取なら2) */
    private int winsNeeded;
    /** プレイヤーOの現在の勝利数 */
    private int playerOWins = 0;
    /** プレイヤーXの現在の勝利数 */
    private int playerXWins = 0;

    /** プレイヤーOが次のラウンドに持ち越せるトラップの数 (最大1) */
    public int carriedOverTrapsO = 0;
    /** プレイヤーXが次のラウンドに持ち越せるトラップの数 (最大1) */
    public int carriedOverTrapsX = 0;

    /** ラウンド開始時のプレイヤーOの持ち越しトラップ数 (引き分け再試合時の復元用) */
    private int carriedOverTrapsO_StartOfRound = 0;
    /** ラウンド開始時のプレイヤーXの持ち越しトラップ数 (引き分け再試合時の復元用) */
    private int carriedOverTrapsX_StartOfRound = 0;

    /** 現在のラウンドで有効な（バトルフェーズに引き継がれる）トラップの座標リスト */
    public List<TrapFaseManager.TrapCoordinate> activeTraps = new ArrayList<>();

    /** プレイヤーOが現在のラウンドで通常トラップを設置したかどうかのフラグ */
    public boolean oPlacedNormalTrapThisRound = false;
    /** プレイヤーXが現在のラウンドで通常トラップを設置したかどうかのフラグ */
    public boolean xPlacedNormalTrapThisRound = false;

    /**
     * 現在のゲームが2本先取モード (Best of 3) かどうかを判定する。
     * @return 2本先取モードであれば true
     */
    public boolean isBO3Mode() { return this.winsNeeded > 1; }


    /**
     * GameManagerがシーンに追加された際の初期化処理。
     * Fieldへの参照を取得し、ゲーム設定（勝利数、スコアなど）を初期化し、最初のトラップフェーズを開始する。
     */
    @Override
    public void onStart(){
        // シーンからFieldオブジェクトを取得
        this.field = SceneManager.I().current().getFirstClassObject(Field.class);
        if (this.field == null) {
            System.err.println("GameManager: Field が見つかりません！");
            // Fieldがない場合でも、エラーログを出力して続行する（NullPointerExceptionの可能性あり）
        }

        // ゲーム設定を初期化 (デフォルトは2本先取)
        this.winsNeeded = 1; //=1で1本先取、=2で2本先取
        this.playerOWins = 0;
        this.playerXWins = 0;
        this.carriedOverTrapsO = 0;
        this.carriedOverTrapsX = 0;

        System.out.println(winsNeeded + "本先取モードでゲーム開始");

        // 最初のトラップフェーズを開始
        startTrapFase();
    }

    /**
     * トラップフェーズを開始する内部メソッド。
     * 状態を Trap に設定し、古いフェーズマネージャーがいれば非アクティブ化し、
     * 新しい TrapFaseManager を生成して初期設定を行う。
     * ラウンド開始時の持ち越しトラップ数もここで保存する。
     */
    private void startTrapFase() {
        System.out.println("--- トラップフェーズ開始 ---");
        gameState = State.Trap; // 状態をトラップフェーズに設定

        // 前のフェーズマネージャーが存在すれば非アクティブにする
        if (faseManager != null) {
            faseManager.active = false;
        }

        // このラウンドで使用するトラップリストと設置フラグをクリア
        activeTraps.clear();
        oPlacedNormalTrapThisRound = false;
        xPlacedNormalTrapThisRound = false;

        // ラウンド開始時の持ち越し数を一時変数に保存（引き分け再試合用）
        carriedOverTrapsO_StartOfRound = carriedOverTrapsO;
        carriedOverTrapsX_StartOfRound = carriedOverTrapsX;
        System.out.println("(このラウンド開始時の持ち越し数 O:" + carriedOverTrapsO_StartOfRound + ", X:" + carriedOverTrapsX_StartOfRound + ")");

        // 新しいGameObjectを作成し、TrapFaseManagerコンポーネントを追加してシーンに追加
        faseManager = SceneManager.I().current().add(new GameObject());
        var c = faseManager.addComponent(new TrapFaseManager());
        c.setGameManager(this); // GameManager自身への参照を渡す
        if (this.field != null) {
            c.setField(this.field); // Fieldオブジェクトへの参照を渡す
        }
        // 現在の持ち越し数をTrapFaseManagerに設定
        c.setup(carriedOverTrapsO, carriedOverTrapsX);
    }

    /**
     * 先行後攻抽選フェーズを開始する。TrapFaseManagerから呼び出される。
     * 状態を Lottery に設定し、ランダムに先行プレイヤーを決定した後、バトルフェーズに移行する。
     * (将来的にはアニメーションなどを挟む想定)
     */
    public void startLotteryPhase() {
        System.out.println("--- 抽選フェーズ開始 ---");
        gameState = State.Lottery; // 状態を抽選フェーズに設定

        // 現在のフェーズマネージャー（TrapFaseManager）を非アクティブ化
        if (faseManager != null) {
            faseManager.active = false;
        }

        // ランダムに先行プレイヤーを決定 (true: O先行, false: X先行)
        boolean isOFirst = new Random().nextBoolean();
        System.out.println("抽選結果: " + (isOFirst ? "マル(O)が先行" : "バツ(X)が先行"));

        // (本来はアニメーション終了コールバックなどで呼ばれる想定)
        // 即座に抽選結果を渡し、バトルロジック開始メソッドを呼び出す
        onLotteryEnd(isOFirst);
    }

    /**
     * 抽選アニメーションの終了時に呼び出される想定のメソッド。
     * 抽選結果（先行プレイヤー情報）を受け取り、バトルロジック開始メソッドを呼び出す。
     * @param isOFirst Oが先行なら true, Xが先行なら false
     */
    public void onLotteryEnd(boolean isOFirst) {
        beginBattleLogic(isOFirst); // バトルロジックを開始
    }

    /**
     * バトルフェーズを開始する内部メソッド。 LotteryPhaseから呼び出される。
     * 状態を Battle に設定し、新しい BattleFaseManager を生成して初期設定を行う。
     * @param isOFirst Oが先行なら true, Xが先行なら false
     */
    private void beginBattleLogic(boolean isOFirst){
        System.out.println("--- バトルフェーズ開始 ---");
        gameState = State.Battle; // 状態をバトルフェーズに設定

        // 新しいGameObjectを作成し、BattleFaseManagerコンポーネントを追加してシーンに追加
        faseManager = SceneManager.I().current().add(new GameObject());
        var c = faseManager.addComponent(new BattleFaseManager());
        c.setGameManager(this); // GameManager自身への参照を渡す
        c.setTraps(activeTraps); // TrapFaseManagerで確定したトラップリストを渡す
        c.setFirstPlayer(isOFirst); // 抽選結果（先行プレイヤー）を渡す
    }

    /**
     * BattleFaseManagerからラウンドの勝敗結果を受け取り、処理を行うメソッド。
     * スコアの更新、トラップ持ち越し判定、シリーズ終了判定、盤面リセット、次のラウンド準備を行う。
     * @param winner ラウンドの勝者 (1: O, -1: X, 0: 引き分け)
     */
    public void onRoundEnd(int winner) {
        // すでにゲームが終了していれば何もしない
        if (gameState == State.GameEnd) return;

        System.out.println("--- ラウンド終了 ---");
        gameState = State.RoundEnd; // 状態をラウンド終了処理中に設定

        /* ボタン生成 */
        var scene = SceneManager.I().current();
        scene.add(new RematchButton());
        scene.add(new ModeSelectButton());
        scene.add(new GameEndButton());

        /* Bgm */
        scene.add(new ResultPhaseBgm());

        // 1. スコア記録とログ表示
        String s;
        if (winner == 1) { playerOWins++; s = "O の勝利！"; System.out.println(s); }
        else if (winner == -1) { playerXWins++; s = "X の勝利！"; System.out.println(s); }
        else { s = "引き分け！"; System.out.println(s); }
        System.out.printf("【現在のスコア】 O: %d 勝 - X: %d 勝\n", playerOWins, playerXWins);

        /* リザルトテキスト */
        var obj = scene.add(new GameObject());
        obj.addComponent(new Transform())
        .position = new Position(320, -50);
        obj.addComponent(new UITextBoxFont())
        .setAlign(HAlign.CENTER, VAlign.MIDDLE)
        .setFontByKey("DotFont", 48)
        .setText(s);


        // 2. トラップ持ち越し判定 (勝敗が決まり、かつ2本先取モードの場合のみ実行)
        if (winner != 0 && isBO3Mode()) {
            System.out.println("(勝敗決定ラウンドの持ち越し判定)"); // デバッグ用ログ
            // Oが通常トラップを設置せず、かつ持ち越し数が上限(1)未満の場合
            if (!oPlacedNormalTrapThisRound && carriedOverTrapsO < 1) {
                carriedOverTrapsO = 1; // 持ち越し数を1にする
                System.out.println("(Oがトラップを置かなかったため、次ラウンド持ち越し+1)");
            }
            // Xが通常トラップを設置せず、かつ持ち越し数が上限(1)未満の場合
            if (!xPlacedNormalTrapThisRound && carriedOverTrapsX < 1) {
                carriedOverTrapsX = 1; // 持ち越し数を1にする
                System.out.println("(Xがトラップを置かなかったため、次ラウンド持ち越し+1)");
            }
        }

        // 3. シリーズ終了判定 (どちらかのプレイヤーが必要勝利数に達したか)
        if (isSeriesOver()) {
            System.out.println("=== ゲーム終了 ===");
            if (playerOWins >= winsNeeded) System.out.println("最終結果: O の勝利です！");
            if (playerXWins >= winsNeeded) System.out.println("最終結果: X の勝利です！");
            
            // 現在のフェーズマネージャーを非アクティブ化
        if (faseManager != null) {
                // 現在のフェーズがBattleFaseManagerであることを確認
                BattleFaseManager bfm = faseManager.getComponent(BattleFaseManager.class);
                if (bfm != null) {
                    // BattleFaseManagerにタイマーを非表示にするよう指示
                    bfm.deactivateTimerUI(); 
                }
                faseManager.active = false; // FaseManager全体を非アクティブ化
            }
            gameState = State.GameEnd; // 状態をゲーム終了に設定
            return; // ゲーム終了なので以降の処理はしない
        }

        // 4. 盤面リセット (Fieldオブジェクトが存在すれば、そのビジュアルをクリア)
        if (field != null) {
            System.out.println("GameManager: 盤面をリセットします。");
            field.clearBoardVisual(); // Fieldクラスの盤面リセットメソッドを呼び出す
        }

        // 5. 次のラウンドの準備
        if (winner == 0) { // 引き分けの場合
            if (isBO3Mode()) { // 2本先取モードの場合
                System.out.println("BO3モード 引き分けのため、トラップ設置から再試合します。");
                // 持ち越し数をラウンド開始時の状態に戻す
                System.out.println("(持ち越し数をラウンド開始時の状態に戻します)");
                carriedOverTrapsO = carriedOverTrapsO_StartOfRound;
                carriedOverTrapsX = carriedOverTrapsX_StartOfRound;
                // トラップ設置フェーズから再試合を開始
                startTrapFase();
            } else { // 1本先取モードで引き分けの場合 -> ゲーム終了
                System.out.println("=== ゲーム終了 ===");
                System.out.println("最終結果: 引き分けです！");
                if (faseManager != null) faseManager.active = false;
                gameState = State.GameEnd; // 状態をゲーム終了に設定
                return; // ゲーム終了
            }
        } else { // 勝敗が決まった場合
            // 次のラウンドのトラップ設置フェーズを開始
            // (持ち越し数は winner != 0 の判定で更新された状態が引き継がれる)
            startTrapFase();
        }
    }

    /**
     * シリーズ（n本先取）が終了したかどうかを判定する。
     * @return どちらかのプレイヤーが必要勝利数に達していれば true
     */
    private boolean isSeriesOver() {
        return playerOWins >= this.winsNeeded || playerXWins >= this.winsNeeded;
    }

    /**
     * 現在のゲーム状態(State)を取得する。
     * @return 現在の State
     * (State.Trap, State.Lottery, State.Battle, State.RoundEnd, State.GameEnd, State.None のいずれか)
     */
    public State getNowState(){ return gameState; }

    /**
     * 現在アクティブなフェーズマネージャーを持つGameObjectを取得する。
     * @return フェーズマネージャーの GameObject
     */
    public GameObject getFaseManager(){return faseManager;}

    /**
     * 現在アクティブなフェーズから、現在のターンプレイヤーを取得します。
     * @return 現在のプレイヤー (1: O, -1: X, 0: フェーズ外または該当なし)
     */
    public int getCurrentPlayerTurn() {
        // 現在のフェーズマネージャーが設定されていれば
        if (faseManager != null && faseManager.active) {
            // FaseManagerコンポーネントを取得
            FaseManager currentFase = faseManager.getComponent(FaseManager.class);
            if (currentFase != null) {
                // 既存のgetNowPlayer()を呼び出して値を返す
                return currentFase.getNowPlayer();
            }
        }
        // 該当しない場合は 0 を返す
        return 0;
    }

}