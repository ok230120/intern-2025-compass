package org.example.entities.components;

import java.util.ArrayList;
import java.util.List;
import java.util.Random; // ランダム設置のためにインポート

import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;
import org.example.entities.objects.BattlePhaseBgm;
import org.example.entities.objects.Field;
import org.example.entities.objects.TimerUI; // TimerUIをインポート
import org.example.entities.objects.game.PlayerUI;
import org.example.entities.objects.game.SoilFrame;

/**
 * バトルフェーズ（コマの設置）を管理するコンポーネント。
 * GameManagerから生成され、ターン進行、コマ設置、勝敗判定、時間切れ処理を行う。
 */
public class BattleFaseManager extends FaseManager {

    // 有効なトラップの座標リスト（GameManagerから受け取る）
    private List<TrapFaseManager.TrapCoordinate> activeTraps = new ArrayList<>();
    // 盤面の状態 (0: 空, 1: O, -1: X) を管理する内部データ
    private int[][] board = new int[3][3];
    // 盤面オブジェクト(Field)への参照
    private Field field;
    // このラウンドの先行プレイヤー (1: O, -1: X) - GameManagerから抽選結果を受け取る
    private int firstPlayer = 1; // デフォルトはO先行

    // --- タイマー関連 ---
    private double phaseTimer = 30.0; // ターンごとの制限時間（秒）
    private Random randomGenerator = new Random(); // ランダム設置用の乱数生成器
    private boolean timedOut = false; // 時間切れが発生したかどうかのフラグ
    // Bgmへの参照
    private BattlePhaseBgm battlePhaseBgm;
    // TimerUIへの参照を追加
    private TimerUI timerUI;
    private PlayerUI playerUI;
    // 画面サイズをハードコード
    private static final double SCREEN_WIDTH = 1280;
    private static final double SCREEN_HEIGHT = 720;

    /**
     * GameManagerから有効なトラップのリストを受け取り、フィールドに設定する。
     * @param traps 有効なトラップ座標のリスト
     */
    public void setTraps(List<TrapFaseManager.TrapCoordinate> traps) {
        this.activeTraps = traps;
        System.out.println("バトルフェーズに " + traps.size() + " 個のトラップが引き継まれました。");
    }

    /**
     * GameManagerから先行プレイヤー情報を受け取り、フィールドに設定する。
     * @param isOFirst Oが先行なら true, Xが先行なら false
     */
    public void setFirstPlayer(boolean isOFirst) {
        this.firstPlayer = isOFirst ? 1 : -1;
    }

    /**
     * バトルフェーズ開始時の初期化処理。
     * 先行プレイヤーを設定し、Fieldへの参照を取得し、内部盤面データをリセットする。
     * 最初のターンのタイマーを開始する。
     */
    @Override
    public void onStart(){
        // GameManagerから受け取った先行プレイヤーで開始
        player = this.firstPlayer;

        // シーンからFieldオブジェクトを取得
        this.field = SceneManager.I().current().getFirstClassObject(Field.class);
        if (this.field == null) {
            System.err.println("BattleFaseManager: Field が見つかりません！");
            return; // Fieldがないと続行不可
        }

        // 内部盤面データ配列をリセット (0で埋める)
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                board[i][j] = 0;
            }
        }

        // Bgmを追加
        createBattleBgm();

        //TimerUIを作成してシーンに追加 
        createTimerUI();

        createPlayerUI();

        // 最初のターンタイマーを開始し、ターン表示
        resetTimerAndPrintTurn();
    }

    //TimerUIを作成するメソッド
    private void createTimerUI() {
        this.timerUI = new TimerUI(); // 引数なしで生成
        // Transformコンポーネントを取得して位置とスケールを設定
        Transform t = this.timerUI.getComponent(Transform.class);
        if (t != null) {
            double timerX = SCREEN_WIDTH - 320; // 調整済みのX座標
            double timerY = SCREEN_HEIGHT - 200; // 調整済みのY座標
            t.position = new Position(timerX, timerY);
            t.scale = new Scale(2, 2); // 調整済みのスケール
        }
        SceneManager.I().current().add(this.timerUI); // シーンに追加
    }
    //BattleBgmを作成するメソッド
    private void createBattleBgm() {
        battlePhaseBgm = new BattlePhaseBgm(); // 引数なしで生成
        SceneManager.I().current().add(battlePhaseBgm); // シーンに追加
    }

    // PlayerUI
    private void createPlayerUI(){
        SceneManager.I().current().add(new SoilFrame());
        playerUI = SceneManager.I().current().add(new PlayerUI(player));
    }

    /**
     * 毎フレームの更新処理。タイマーのカウントダウンと時間切れ判定を行う。
     * @param dt 前フレームからの経過時間（秒）
     */
    @Override
    public void onUpdate(double dt){
        // ゲーム終了後、または時間切れ後は処理しない 
        if (timedOut || (gameManager != null && gameManager.getNowState() == GameManager.State.GameEnd)) {
            return;
        }

        // タイマーの残り時間を減算
        phaseTimer -= dt;

        // 残り時間をコンソールに出力 
        //System.out.printf("Battle Phase Time remaining: %.1f%n", Math.max(0.0, phaseTimer));

        // タイマーUI表示更新
        if (timerUI != null) {
            timerUI.updateTimer(phaseTimer); // ロジック側の時間をUIに渡す
        }

        // 時間切れ判定
        if (phaseTimer <= 0) {
            handleTimeout(); // 時間切れ処理を実行
        }
    }

    /**
     * 時間切れ処理（ランダム設置）。
     * 空きマスを探し、ランダムに1マス選んでコマを強制設置する。
     */
    private void handleTimeout() {
        System.out.println("時間切れ！ ランダムな空きマスに設置します。");
        timedOut = true; // 時間切れフラグを立て、以降のonUpdateやonFieldClickを停止させる

        // 1. 空きマスを探し、リスト(emptyCells)に座標(int[]{列, 行})を追加
        List<int[]> emptyCells = new ArrayList<>();
        for (int c = 0; c < 3; c++) {
            for (int r = 0; r < 3; r++) {
                if (board[c][r] == 0) { // マスが空(0)の場合
                    emptyCells.add(new int[]{c, r});
                }
            }
        }

        // 空きマスがなければ引き分けとしてラウンド終了 (通常は起こらないはず)
        if (emptyCells.isEmpty()) {
            System.out.println("空きマスがないため引き分けとします。");
            gameManager.onRoundEnd(0);
            return;
        }

        // 2. 空きマスリストからランダムに1つの座標を選ぶ
        int[] randomCell = emptyCells.get(randomGenerator.nextInt(emptyCells.size()));
        int col = randomCell[0]; // 選ばれた列
        int row = randomCell[1]; // 選ばれた行

        // 3. 選ばれたマスに対して、通常のクリック処理と同様の設置処理を強制実行する
        System.out.println("ランダム設置先: (" + col + ", " + row + ")");
        placePieceAndCheckWin(col, row); // 設置、勝敗判定、ターン交代を行う
    }

    // タイマーUIを非アクティブにするメソッド
    public void deactivateTimerUI() {
         if (timerUI != null) {
             timerUI.active = false;
         }
         if (battlePhaseBgm != null){
            battlePhaseBgm.stop(1);
            battlePhaseBgm.active = false;
         }
    }

    /**
     * Fieldのマスがクリックされたときの処理。
     * 時間切れでない場合、指定されたマスが空いていれば設置処理を実行する。
     * @param col クリックされた列 (0-2)
     * @param row クリックされた行 (0-2)
     */
    @Override
    public void onFieldClick(int col, int row) {
        // ☆☆☆ゲーム終了後、コマの設置を受け付けない
        if (timedOut || (gameManager != null && gameManager.getNowState() == GameManager.State.GameEnd)) {
            System.out.println("ゲーム終了後のため、クリックは無効です。");
            return;
        }

        // 既にコマが置かれているかチェック
        if (board[col][row] != 0) {
            System.out.println("そのマスはすでに埋まっています");
            return;
        }

        // 設置処理を実行
        placePieceAndCheckWin(col, row);
    }

    /**
     * 指定されたマスにコマを置き、トラップ判定、勝敗判定、ターン交代を行う内部メソッド。
     * onFieldClick と handleTimeout から呼び出される。
     * @param col コマを置く列 (0-2)
     * @param row コマを置く行 (0-2)
     */
    private void placePieceAndCheckWin(int col, int row) {

        // 1. トラップ判定: 指定された座標にトラップがあるか確認し、反転回数をカウント
        int flipCount = 0;
        for (TrapFaseManager.TrapCoordinate trap : activeTraps) {
             // TrapCoordinateが存在し、かつ座標が一致する場合
             if (trap != null && trap.row == row && trap.col == col) {
                System.out.println("トラップ発動！マークが反転します。 (Owner: " + trap.owner + ")");
                flipCount++;
             }
        }

        // 2. 最終的なマークを決定: 反転回数が奇数ならプレイヤーを反転
        int placedMark = this.player; // 現在のプレイヤーのマーク
        if (flipCount % 2 == 1) { // 反転回数が奇数なら
            placedMark *= -1; // マークを反転 (1 -> -1, -1 -> 1)
        }
        System.out.printf("(%d, %d) に %s が置かれました (反転:%d回)\n", row, col, (placedMark > 0 ? "O" : "X"), flipCount);

        // 3. 内部盤面データに書き込む
        board[col][row] = placedMark;

        // 4. Fieldオブジェクトにビジュアル（コマ）の配置を指示
        field.setPiece(placedMark, col, row);

        // 5. 勝敗判定
        boolean oWin = checkWin(1); // Oが勝利したか？
        boolean xWin = checkWin(-1); // Xが勝利したか？

        // ラウンド終了時にタイマーUIを非表示にする
        if (oWin || xWin || isBoardFull()) {
             deactivateTimerUI();
        }

        // 6. ラウンド終了判定
        // 同時勝利は引き分け
        if (oWin && xWin) { gameManager.onRoundEnd(0); return; }
        // Oの勝利
        if (oWin) { gameManager.onRoundEnd(1); return; }
        // Xの勝利
        if (xWin) { gameManager.onRoundEnd(-1); return; }
        // 盤面がすべて埋まったら引き分け
        if (isBoardFull()) { gameManager.onRoundEnd(0); return; }

        // 7. ゲーム続行：ターン交代
        changeTurn(); // ここでタイマーがリセットされる
    }


    /**
     * ターンを交代する。プレイヤーを反転させ、タイマーをリセットする。
     */
    @Override
    public void changeTurn(){
        player *= -1; // プレイヤーを反転 (1 <-> -1)
        // タイマーリセットとターン表示
        resetTimerAndPrintTurn();
        playerUI.playerChange();
    }

    /**
     * ターン交代時にタイマーをリセットし、メッセージを表示する内部メソッド。
     */
    private void resetTimerAndPrintTurn() {
        // タイマーリセット処理
        this.phaseTimer = 30.0; // 制限時間を30秒に戻す
        this.timedOut = false; // 時間切れフラグもリセット
        System.out.println("Timer reset to 30.0s"); // デバッグログ

        // ターン表示
        System.out.println( (player > 0 ? "O" : "X") + " のターンです");
    
        // タイマーUI表示更新
        if (timerUI != null) {
            timerUI.updateTimer(this.phaseTimer); // 30.0を表示
        }
    
    }

    /**
     * 指定されたプレイヤーが勝利したか判定する（縦・横・斜め）。
     * @param p 判定するプレイヤー (1 or -1)
     * @return 勝利していれば true
     */
    private boolean checkWin(int p) {
        // 縦横3列をチェック
        for (int i = 0; i < 3; i++) {
            if (board[i][0] == p && board[i][1] == p && board[i][2] == p) return true; // 縦[i]列
            if (board[0][i] == p && board[1][i] == p && board[2][i] == p) return true; // 横[i]行
        }
        // 斜め2列をチェック
        if (board[0][0] == p && board[1][1] == p && board[2][2] == p) return true; // 左上から右下 (\)
        if (board[0][2] == p && board[1][1] == p && board[2][0] == p) return true; // 右上から左下 (/)
        return false; // 上記いずれにも当てはまらなければ勝利していない
    }

    /**
     * 盤面がすべて埋まっているか（空きマスがないか）判定する。
     * @return すべて埋まっていれば true （引き分け判定用）
     */
    private boolean isBoardFull() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (board[i][j] == 0) return false; // 一つでも空きマス(0)があれば false
            }
        }
        return true; // 空きマスがなければ true
    }
}