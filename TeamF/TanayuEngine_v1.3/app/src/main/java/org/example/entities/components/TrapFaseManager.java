package org.example.entities.components;

import java.util.ArrayList;
import java.util.List;

import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.ConfirmTurnButton; //決定ボタン
import org.example.entities.objects.Field;
import org.example.entities.objects.TrapPhaseBgm;
import org.example.entities.objects.TrapPiece; // トラップ表示用のコマ (TrapPiece)
import org.example.entities.objects.TrapTimerUI;
import org.example.entities.objects.game.PlayerUI;
import org.example.entities.objects.game.SoilFrame;

/**
 * トラップ設置フェーズを管理するコンポーネント。
 * GameManagerから生成され、各プレイヤーのトラップ設置操作（クリックによる設置/キャンセル）、
 * ターン進行（スペースキー）、時間切れ処理を行う。
 */
public class TrapFaseManager extends FaseManager {

    // --- フィールド変数 ---

    /** プレイヤーOが持ち越したトラップ数 (GameManagerから受け取る) */
    private int carriedO = 0;
    /** プレイヤーXが持ち越したトラップ数 (GameManagerから受け取る) */
    private int carriedX = 0;
    /** プレイヤーOがこのターンで持ち越しトラップを使用したか */
    private boolean oUsedCarryOver = false;
    /** プレイヤーXがこのターンで持ち越しトラップを使用したか */
    private boolean xUsedCarryOver = false;

    /** 盤面オブジェクト(Field)への参照 (GameManagerから受け取る) */
    private Field field;

    /** 現在のターンで盤面上に表示されているトラップのビジュアルとデータを管理するリスト */
    private List<TrapVisual> currentTraps = new ArrayList<>();

    // --- タイマー関連 ---
    /** ターンごとの残り時間（秒） */
    private double phaseTimer = 30.0;
    /** 時間切れが発生したかどうかのフラグ */
    private boolean timedOut = false;
    // Bgmへの参照
    TrapPhaseBgm trapPhaseBgm;
    // TimerUIへの参照を追加 
    private TrapTimerUI timerUI;
    // PlayerUI
    private PlayerUI playerUI;
    
    // 決定ボタンへの参照
    private ConfirmTurnButton confirmButton;

    // --- メソッド ---

    /**
     * GameManagerからFieldオブジェクトの参照を受け取る。
     * @param fieldRef Fieldオブジェクト
     */
    public void setField(Field fieldRef) {
        this.field = fieldRef;
    }

    /**
     * GameManagerから持ち越しトラップ数を引き継ぐ。
     * @param carryO プレイヤーOの持ち越し数
     * @param carryX プレイヤーXの持ち越し数
     */
    public void setup(int carryO, int carryX) {
        this.carriedO = carryO;
        this.carriedX = carryX;
    }

    /**
     * トラップフェーズ開始時の初期化処理。
     * プレイヤーをOに設定し、Field参照を確認し、盤面上の既存トラップを内部リストに読み込み、
     * タイマーをリセットし、最初のターン情報を表示する。
     */
    @Override
    public void onStart(){
        player = 1; // 最初のプレイヤーはO

        // Fieldオブジェクトが設定されているか確認
        if (this.field == null) {
            System.err.println("TrapFaseManager: Field がセットされていません！ GameManagerからの参照渡しを確認してください。");
            return; // Fieldがないと続行不可
        }

        // 内部のトラップビジュアルリストをクリア
        currentTraps.clear();
        // Fieldオブジェクトから現在のトラップ配置(TrapPiece配列)を取得
        TrapPiece[][] trapPieces = field.getTrapPiecesArray(); // (注: Field側にgetTrapPiecesArrayが必要)
        // 盤面を走査し、存在するTrapPieceを内部リスト(currentTraps)に追加
        for(int col = 0; col < field.getSize(); col++) {
             for(int row = 0; row < field.getSize(); row++) {
                TrapPiece trapPiece = trapPieces[col][row];
                if (trapPiece != null) { // TrapPieceが存在すれば
                    int owner = trapPiece.getPlayer(); // 所有者を取得
                    // TrapVisualオブジェクトを作成してリストに追加
                    currentTraps.add(new TrapVisual(owner, trapPiece, new TrapCoordinate(row, col, owner)));
                }
             }
        }

        // BGMを作成
        createBgm();

        // playerUI追加
        createPlayerUI();

        //TimerUIを作成してシーンに追加
        createTimerUI();

        // 決定ボタンを作成してシーンに追加 ---
        createConfirmButton();

        // タイマーをリセット
        resetTimer();

        // プレイヤーOの設置可能数を計算 (通常1 + 持ち越し分 ※BO3モード時)
        int oCanPlace = gameManager.isBO3Mode() ? (1 + carriedO) : 1;
        // 開始メッセージを表示
        System.out.println("---");
        System.out.println("Oのトラップ設置ターン (最大 " + oCanPlace + " 個設置可能)");
        System.out.println("クリックで設置, 再クリックでキャンセル, [Space]キーでターン終了");

        // 現在のプレイヤー(O)のトラップのみを表示状態にする
        updateTrapVisuals();
    }

    //Bgmを作成するメソッド
    private void createBgm() {
        trapPhaseBgm = new TrapPhaseBgm(); // 引数なしで生成
        SceneManager.I().current().add(trapPhaseBgm); // シーンに追加
    }

    //TimerUIを作成するメソッド 
    private void createTimerUI() {
        this.timerUI = new TrapTimerUI(); // 引数なしで生成
        // Transformコンポーネントを取得して位置とスケールを設定
        Transform t = this.timerUI.getComponent(Transform.class);
        if (t != null) {

            // ☆☆TimerUIの座標指定
            double timerX = 960; // ☆TimerUI X座標
            double timerY = 460; // ☆TimerUI Y座標
            t.position = new Position(timerX, timerY);
            t.scale = new Scale(1.2, 1.2); // 調整済みのスケール
        }
        SceneManager.I().current().add(this.timerUI); // シーンに追加
    }

    // 決定ボタンを作成するメソッド 
    /**
     * ターン決定ボタンを作成し、シーンに追加する。
     */
    private void createConfirmButton() {
        // this (TrapFaseManager自身) を渡してボタンを生成
        this.confirmButton = new ConfirmTurnButton(this); 
        
        // Transformコンポーネントを取得して位置とスケールを設定
        Transform t = this.confirmButton.getComponent(Transform.class);
        if (t != null) {
             
            // ☆☆ConfirmTurnButtonの座標指定
            double buttonX = 320; // ☆ConfirmButton X座標
            double buttonY = 240; // ☆ConfirmButton Y座標

            t.position = new Position(buttonX, buttonY);
        }
        SceneManager.I().current().add(this.confirmButton); // シーンに追加
    }

    // PlayerUI
    private void createPlayerUI(){
        SceneManager.I().current().add(new SoilFrame());
        playerUI = SceneManager.I().current().add(new PlayerUI(player));
    }

    /**
     * タイマーを30秒にリセットし、時間切れフラグを解除する。
     */
    private void resetTimer() {
        this.phaseTimer = 30.0;
        this.timedOut = false; // 時間切れフラグもリセット
        System.out.println("Timer reset to 30.0s"); // デバッグログ
        if (timerUI != null) {
            timerUI.updateTimer(this.phaseTimer);
        }
    }

    /**
     * 毎フレームの更新処理。
     * 時間切れでなければタイマーを更新し、時間切れ判定を行う。
     * 現在のプレイヤーのトラップ表示を更新し、スペースキーによるターン/フェーズ終了を検知する。
     * @param dt 前フレームからの経過時間（秒）
     */
    @Override
    public void onUpdate(double dt){
        // 時間切れが発生済みなら、以降の処理は行わない
        if (timedOut) return;

        // タイマー処理
        phaseTimer -= dt; // 残り時間を減算

        // TimerUIの表示を更新
        if (timerUI != null) {
            timerUI.updateTimer(phaseTimer); // ロジック側の時間をUIに渡す
        }

        // System.out.printf("Time remaining: %.1f%n", phaseTimer); // 必要ならデバッグログ表示
        
        // 残り時間をコンソールに出力
        //System.out.printf("Trap Phase Time remaining: %.1f%n", Math.max(0.0, phaseTimer));

        // 時間切れ判定
        if (phaseTimer <= 0) {
            handleTimeout(); // 時間切れ処理を実行
            return; // 時間切れ後は他の処理をしない
        }

        // 現在のプレイヤーのトラップのみを表示するように更新
        updateTrapVisuals();

        /* スペースキー入力を削除、終了の処理を外部から呼び出し可能なターン決定メソッドに移動(public void onConfirmTurn())
        // スペースキー入力によるターン/フェーズ終了判定
        if (player > 0) { // Oのターン
            if (Input.isTrigger(KeyCode.SPACE)) { // スペースキーが押された瞬間
                hideAllTrapVisuals(); // Oのトラップを非表示にしてから
                changeTurn();         // Xのターンへ交代
            }
        }
        else if (player < 0) { // Xのターン
            if (Input.isTrigger(KeyCode.SPACE)) { // スペースキーが押された瞬間
                System.out.println("トラップ設置完了。先行後攻の抽選に移行します。");
                hideAllTrapVisuals();           // Xのトラップを非表示にしてから
                deactivateTimerUI();            // フェーズ移行時にタイマーUIを非表示
                gameManager.startLotteryPhase(); // GameManagerに抽選フェーズ開始を指示
            }
        }
        */
        
    }


    // 外部から呼び出し可能なターン決定メソッド
    /**
     * トラップ設置のターンを決定（確定）する。
     */
    public void onConfirmTurn() {
        // 時間切れ後、または交代画面表示中は実行しない
        if (timedOut || player == 0) return;

        if (player > 0) { // Oのターンだった場合
            System.out.println("Oのターンが決定されました。"); // ログ追加
            hideAllTrapVisuals(); // Oのトラップを非表示にしてから
            changeTurn();
        }
        else if (player < 0) { // Xのターンだった場合
            System.out.println("トラップ設置完了。先行後攻の抽選に移行します。");
            hideAllTrapVisuals();           // Xのトラップを非表示にしてから
            
            deactivatePhaseUI(); // タイマーUIとボタンを非表示
            
            gameManager.startLotteryPhase(); // GameManagerに抽選フェーズ開始を指示
        }
    }
    

    /**
     * 時間切れ処理。
     * 設置中の（現在のプレイヤーが表示している）トラップをすべてキャンセルし、
     * 設置フラグなどをリセットした後、強制的に次のターンまたはフェーズに移行する。
     */
    private void handleTimeout() {
        System.out.println("時間切れ！ トラップは設置されません。");
        timedOut = true; // 時間切れフラグを立て、以降のonUpdateやonFieldClickを停止させる

        // 設置しようとしていた（現在表示されている）トラップをキャンセルする
        List<TrapVisual> toRemoveVisuals = new ArrayList<>(); // 内部リストから削除するTrapVisual
        List<TrapCoordinate> toRemoveData = new ArrayList<>(); // GameManagerのリストから削除するTrapCoordinate
        for (TrapVisual tv : currentTraps) {
            // 現在のプレイヤーが表示しているトラップを探す
            if (tv.owner == player) {
                // ビジュアルを非表示にする
                if (tv.visual != null) {
                    tv.visual.active = false;
                }
                // Fieldオブジェクトからトラップピースを削除
                field.removeTrapPiece(tv.data.col, tv.data.row); // (Field側にremoveTrapPieceが必要)
                // 削除対象リストに追加
                toRemoveVisuals.add(tv);
                toRemoveData.add(tv.data);
                System.out.println("時間切れキャンセル: (" + tv.data.row + ", " + tv.data.col + ")");
            }
        }
        currentTraps.removeAll(toRemoveVisuals); // 内部ビジュアルリストから削除
        gameManager.activeTraps.removeAll(toRemoveData); // GameManagerのデータリストから削除

        // 設置フラグと持ち越し使用フラグをリセット
        if (player == 1) { // Oのターンだった場合
            gameManager.oPlacedNormalTrapThisRound = false;
            oUsedCarryOver = false;
        } else if (player == -1) { // Xのターンだった場合
            gameManager.xPlacedNormalTrapThisRound = false;
            xUsedCarryOver = false;
        }

        // 次のフェーズへ（スペースキーが押されたのと同じ処理を実行）
        if (player == 1) { // Oのターンだった場合
            hideAllTrapVisuals(); // 念のため全ビジュアルを非表示
            changeTurn(); // Xのターンへ交代
        } else if (player == -1) { // Xのターンだった場合
            hideAllTrapVisuals(); // 念のため全ビジュアルを非表示
            deactivatePhaseUI();// フェーズ移行時にタイマーUIを非表示
            gameManager.startLotteryPhase(); // 抽選フェーズへ移行
        }

        //onConfirmTurn();
    }

    /**
     * 内部リスト(currentTraps)を走査し、現在のプレイヤー(player)が所有するトラップのビジュアルのみを表示(active = true)する。
     * それ以外のトラップビジュアルは非表示(active = false)にする。
     */
    private void updateTrapVisuals() {
        for (TrapVisual tv : currentTraps) {
            if (tv.visual != null) { // ビジュアルオブジェクトが存在するか確認
                 // 所有者が現在のプレイヤーと一致すれば表示、そうでなければ非表示
                 tv.visual.active = (tv.owner == player);
            }
        }
    }

    /**
     * 内部リスト(currentTraps)にある全てのトラップビジュアルを非表示(active = false)にする。
     * ターン交代時やフェーズ移行時に呼び出される。
     */
    private void hideAllTrapVisuals() {
        System.out.println("全てのトラップビジュアルを非表示にします。"); // デバッグ用ログ
        for (TrapVisual tv : currentTraps) {
            if (tv.visual != null) { // ビジュアルオブジェクトが存在するか確認
                 tv.visual.active = false; // 強制的に非表示
            }
        }
    }

    /**
     * Fieldのマスがクリックされたときの処理。
     * 時間切れでなく、クリックされたマスに自分のトラップがあればキャンセル処理、
     * 空きマスまたは相手のトラップがあれば設置上限数内で設置/上書き処理を行う。
     * @param col クリックされた列 (0-2)
     * @param row クリックされた行 (0-2)
     */
    @Override
    public void onFieldClick(int col, int row) {
        // 時間切れ中は操作無効
        if (timedOut) {
            System.out.println("時間切れのため操作できません。");
            return;
        }

        // クリックされた座標に現在プレイヤーのトラップがあるか検索
        TrapVisual existingMyTrap = findTrapVisualAt(currentTraps, col, row, player);
        //boolean placedSuccessfully = false; // 設置が成功したかのフラグ

        // ===================================
        // 1. キャンセル処理 (自分のトラップをクリックした場合)
        // ===================================
        if (existingMyTrap != null) {
            System.out.println("自分のトラップをキャンセルします (" + row + ", " + col + ")");
            // GameManagerのデータリストから該当トラップを削除
            gameManager.activeTraps.removeIf(trap -> trap != null && trap.row == row && trap.col == col && trap.owner == player);
            // 内部ビジュアルリストから削除
            currentTraps.remove(existingMyTrap);
            // ビジュアルを非表示化
            if (existingMyTrap.visual != null) {
                 existingMyTrap.visual.active = false;
            }
            // Fieldオブジェクトからトラップピースを削除
            field.removeTrapPiece(col, row); // (Field側にremoveTrapPieceが必要)

            // 設置フラグ、持ち越しフラグを復元
            if (player == 1) { // Oのターン
                // 持ち越し分をキャンセルした場合
                if (oUsedCarryOver) { oUsedCarryOver = false; gameManager.carriedOverTrapsO++; }
                // 通常分をキャンセルした場合
                else if (gameManager.oPlacedNormalTrapThisRound) { gameManager.oPlacedNormalTrapThisRound = false; }
            } else if (player == -1) { // Xのターン
                // 持ち越し分をキャンセルした場合
                if (xUsedCarryOver) { xUsedCarryOver = false; gameManager.carriedOverTrapsX++; }
                // 通常分をキャンセルした場合
                else if (gameManager.xPlacedNormalTrapThisRound) { gameManager.xPlacedNormalTrapThisRound = false; }
            }
            updateTrapVisuals(); // 表示更新
            return; // キャンセル処理完了
        }

        // ===================================
        // 2. 新規設置処理
        // ===================================
        TrapCoordinate newTrapData = null; // 設置するトラップのデータ

        // 設置可能か判定し、可能なら newTrapData を作成
        if (player == 1) { // Oのターン
            if (!gameManager.oPlacedNormalTrapThisRound) { // 通常分がまだ置かれていない場合
                System.out.println("Oの通常トラップ設置条件をチェック: OK");
                newTrapData = new TrapCoordinate(row, col, 1);
            }
            else if (gameManager.isBO3Mode() && carriedO > 0 && !oUsedCarryOver) { // 2本先取モードで持ち越しがあり、まだ使っていない場合
                System.out.println("Oの持ち越しトラップ設置条件をチェック: OK");
                newTrapData = new TrapCoordinate(row, col, 1);
            }
        }
        else if (player == -1) { // Xのターン
            if (!gameManager.xPlacedNormalTrapThisRound) { // 通常分がまだ置かれていない場合
                 System.out.println("Xの通常トラップ設置条件をチェック: OK");
                newTrapData = new TrapCoordinate(row, col, -1);
            }
            else if (gameManager.isBO3Mode() && carriedX > 0 && !xUsedCarryOver) { // 2本先取モードで持ち越しがあり、まだ使っていない場合
                 System.out.println("Xの持ち越しトラップ設置条件をチェック: OK");
                newTrapData = new TrapCoordinate(row, col, -1);
            }
        }

        // 設置可能な場合 (newTrapData が作成された場合)
        if (newTrapData != null) {
            // 相手のトラップの上書き準備 (設置が確定してから行う)
            TrapVisual existingOpponentTrap = findTrapVisualAt(currentTraps, col, row, player * -1);
            if (existingOpponentTrap != null) { // 相手のトラップが既に存在する場合
                System.out.println("相手のトラップを上書きします。");
                // 相手のビジュアルを非表示化
                if (existingOpponentTrap.visual != null) {
                    existingOpponentTrap.visual.active = false;
                }
                // Fieldオブジェクトから相手のトラップピースを削除
                field.removeTrapPiece(col, row); // (Field側にremoveTrapPieceが必要)
                // 内部ビジュアルリストから相手のトラップを削除
                currentTraps.remove(existingOpponentTrap);
                // データリスト(activeTraps)からは削除しない（重ね置きとしてデータを残す）
            }

            // Fieldオブジェクトに新しいトラップピースの設置を依頼
            TrapPiece newPieceVisual = field.setTrapPiece(newTrapData.owner, col, row); // (Field側にsetTrapPieceが必要)
            if (newPieceVisual != null) { // Fieldが正常に設置を完了した場合
                //placedSuccessfully = true; // 設置成功フラグを立てる
                // GameManagerのデータリストに新しいトラップデータを追加
                gameManager.activeTraps.add(newTrapData);
                // 内部ビジュアルリストに新しいビジュアルとデータを追加
                currentTraps.add(new TrapVisual(newTrapData.owner, newPieceVisual, newTrapData));

                // 設置成功時に設置フラグと持ち越し使用フラグを更新
                if (player == 1) { // Oのターン
                    if (oUsedCarryOver) { /* 持ち越し消費済みなら何もしない */ }
                    else if (gameManager.oPlacedNormalTrapThisRound) { // 通常分が既に置かれていた -> 今回は持ち越し分
                        oUsedCarryOver = true; // 持ち越し使用済みにする
                        System.out.println("Oが持ち越しトラップを ( " + row + ", " + col + " ) に設置");
                    }
                    else { // 通常分がまだ -> 今回は通常分
                        gameManager.oPlacedNormalTrapThisRound = true; // 通常分設置済みにする
                        System.out.println("Oが通常トラップを ( " + row + ", " + col + " ) に設置");
                    }
                } else if (player == -1) { // Xのターン
                     if (xUsedCarryOver) { /* 持ち越し消費済みなら何もしない */ }
                    else if (gameManager.xPlacedNormalTrapThisRound) { // 通常分が既に置かれていた -> 今回は持ち越し分
                        xUsedCarryOver = true; // 持ち越し使用済みにする
                        System.out.println("Xが持ち越しトラップを ( " + row + ", " + col + " ) に設置");
                    }
                    else { // 通常分がまだ -> 今回は通常分
                        gameManager.xPlacedNormalTrapThisRound = true; // 通常分設置済みにする
                        System.out.println("Xが通常トラップを ( " + row + ", " + col + " ) に設置");
                    }
                }
            } else { // Fieldが何らかの理由で設置に失敗した場合
                 System.err.println("TrapFaseManager: Field.setTrapPiece が null を返しました。");
            }
        } else { // 設置可能な条件を満たさなかった場合 (上限に達している)
             System.out.println( (player == 1 ? "O" : "X") + "はこれ以上置けません");
        }

        // 表示を更新
        updateTrapVisuals();
    }


    /**
     * 内部リスト(traps)から、指定された座標(col, row)と所有者(owner)に一致するTrapVisualを探す。
     * @param traps 検索対象の TrapVisual リスト
     * @param col 列 (0-2)
     * @param row 行 (0-2)
     * @param owner 所有者 (1 or -1)
     * @return 見つかった TrapVisual、見つからなければ null
     */
    private TrapVisual findTrapVisualAt(List<TrapVisual> traps, int col, int row, int owner) {
        for (TrapVisual tv : traps) {
            // データが存在し、座標と所有者が一致するか確認
            if (tv.data != null && tv.data.col == col && tv.data.row == row && tv.owner == owner) {
                return tv; // 一致したら返す
            }
        }
        return null; // 見つからなければ null
    }


    /**
     * ターンを交代する (O -> X)。タイマーをリセットし、Xのターン情報を表示する。
     */
    @Override
    public void changeTurn(){
        player = -1; // プレイヤーをXに設定

        // タイマーをリセット
        resetTimer();

        // Xの設置可能数を計算
        int xCanPlace = gameManager.isBO3Mode() ? (1 + carriedX) : 1;
        // Xのターン開始メッセージを表示
        System.out.println("---");
        System.out.println("Xのトラップ設置ターン (最大 " + xCanPlace + " 個設置可能)");
        System.out.println("クリックで設置, 再クリックでキャンセル, [Space]キーでフェーズ終了");

        // Xのトラップを表示状態にする
        updateTrapVisuals();

        playerUI.playerChange();         // Xのターンへ交代
    }

    //タイマーUIと決定ボタンを非アクティブにするメソッド
    private void deactivatePhaseUI() {
         if (timerUI != null) {
             timerUI.active = false;
         }
         if (confirmButton != null) {
            confirmButton.active = false;
        }
        if(trapPhaseBgm != null){
            trapPhaseBgm.stop(0.5);
            trapPhaseBgm.active = false;
        }
    }

    /**
     * トラップの座標(row, col)と所有者(owner)を保持する内部クラス。
     * GameManagerのactiveTrapsリストにも格納される。
     */
    public static class TrapCoordinate {
        public final int row;
        public final int col;
        public final int owner; // トラップを設置したプレイヤー (1 or -1)

        /**
         * コンストラクタ
         * @param row 行 (0-2)
         * @param col 列 (0-2)
         * @param owner 所有者 (1 or -1)
         */
        public TrapCoordinate(int row, int col, int owner) {
            this.row = row;
            this.col = col;
            this.owner = owner;
        }
    }

    /**
     * トラップのビジュアル(GameObject)とデータ(TrapCoordinate)を紐付けて管理する内部クラス。
     * currentTrapsリストに格納される。
     */
    private static class TrapVisual {
        public final int owner; // 所有者 (1 or -1)
        public final GameObject visual; // 表示用のGameObject (TrapPieceインスタンス)
        public final TrapCoordinate data; // 座標と所有者データ

        /**
         * コンストラクタ
         * @param owner 所有者 (1 or -1)
         * @param visual 表示用GameObject
         * @param data 座標と所有者データ
         */
        public TrapVisual(int owner, GameObject visual, TrapCoordinate data) {
            this.owner = owner;
            this.visual = visual;
            this.data = data;
        }
    }
}