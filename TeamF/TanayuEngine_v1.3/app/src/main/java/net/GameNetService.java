package net;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * ゲーム側から使うネット同期サービス（ローカル2PC）。
 * - 接続/送受信/状態保持
 * - UIへは NetListener でイベント通知
 *
 * 以降の startHostBlocking()/startClient()/update()/close() はそのまま使えます。
 */
public class GameNetService {

    // ===================== 公開型 =====================
    /** 自分が HOST（募集側）か CLIENT（参加側）か */
    public enum Role { HOST, CLIENT }

    // ===================== 定数 ======================
    /** 既定の待受ポート（必要なら後で設定化） */
    private static final int DEFAULT_PORT = 50500;

    // =============== 接続（ネットワーク）状態 ===============
    /** 使用ポート（コンストラクタで確定） */
    private final int port;
    /** 役割（未接続時は null） */
    private volatile Role role = null;
    /** 現在のコネクション（null = 未接続/切断） */
    private volatile NetConnection conn = null;
    /** HOST 用の ServerSocket（1クライアント専用） */
    private ServerSocket server = null;

    // ================== ゲーム状態（最小） ==================
    /** 盤面：'E'空, 'X'=HOST, 'O'=CLIENT（左上→右下の9文字） */
    private volatile String cells = "EEEEEEEEE";
    /** 手番：0=HOST, 1=CLIENT */
    private volatile int turn = 0;
    /** 何手目か */
    private volatile int moveNo = 0;

    // =================== リスナー（UI通知） ===================
    private volatile NetListener listener;
    private void firePhase() { if (listener != null) listener.onPhase(phase, turn, set, oSet, xSet, bo); }

    public String getPhase() { return phase; }
    public int getSet() { return set; }
    public int getOSet() { return oSet; }
    public int getXSet() { return xSet; }
    public int getBo() { return bo; }
    public String getOName() { return oName; }
    public String getXName() { return xName; }

    private void fireResult(String winner, String reason) { if (listener != null) listener.onResult(winner, reason, set, oSet, xSet); }
    private void fireMatchEnd(String winner) { if (listener != null) listener.onMatchEnd(winner, oSet, xSet); }
    private void fireReset() { if (listener != null) listener.onReset(set); }

    /** UI側が呼ぶ：イベント受け取り先を登録 */
    public void setListener(NetListener l) { this.listener = l; }

    /** 接続確立通知 */
    private void fireConnected() { if (listener != null) listener.onConnected(role); }
    /** 初期化/リセット通知 */
    private void fireStart()     { if (listener != null) listener.onStart(cells, turn, moveNo); }
    /** 盤面確定通知 */
    private void fireApply()     { if (listener != null) listener.onApply(cells, turn, moveNo); }
    /** エラー通知 */
    private void fireError(String reason) { if (listener != null) listener.onError(reason); }
    /** 切断通知 */
    private void fireDisconnected(String cause) { if (listener != null) listener.onDisconnected(cause); }

    // =================== コンストラクタ ===================
    /** 既定ポートで作る */
    public GameNetService() { this(DEFAULT_PORT); }

    /** ポートを指定して作る（将来 UI から設定したい場合用） */
    public GameNetService(int port) {
        this.port = port;
        resetBoard();
    }

    // =================== 便利ゲッター（UI向け） ===================
    public Role getRole()            { return role; }
    public boolean isConnected()     { return conn != null; }
    public String getCells()         { return cells; }   // 9文字
    public int getTurn()             { return turn; }    // 0=HOST, 1=CLIENT
    public int getMoveNo()           { return moveNo; }
    public boolean isMyTurn() {
        if (role == Role.HOST)   return turn == 0;
        if (role == Role.CLIENT) return turn == 1;
        return false;
    }

    // =================== 内部ユーティリティ ===================
    /** 盤面を初期化（START/RESET 時に再利用） */
    private void resetBoard() {
        this.cells = "EEEEEEEEE";
        this.turn = 0;
        this.moveNo = 0;
    }

    // 進行管理
    private volatile String phase = "TRAP_O"; // TRAP_O, TRAP_X, ROLL, PLAY, RESULT
    private volatile int set = 1, oSet = 0, xSet = 0, bo = 1; // 1 or 2
    private volatile String oName = "O", xName = "X";

    // Host側タイムアウト管理
    private volatile long deadlineMs = 0; // 0=無効
    private static final long TURN_LIMIT = 30_000L; // 30秒

    

     // =================== ここから機能本体 ===================


    /** Host開始（ブロッキング）：1クライアントを受け付け、HELLO→WELCOME/START を流す */
    public void startHostBlocking() throws Exception {
        role = Role.HOST;
        server = new ServerSocket(port);
        Socket raw = server.accept();             // 最小版：1接続を受けたら閉じる
        conn = new NetConnection(raw);

        // HELLO を待つ（簡易）
        String hello = waitMsg(5000);
        System.out.println("[NET-SVC] HELLO: " + hello);

        // クライアントの名前を取り出して oName に（デフォルトは "O"）
        oName = getValue(hello, "name", "O");
        // ホスト名は仮で "X"（必要ならUIから設定して後で差し替え可）
        xName = "X";
        // 先取本数は今は 1 に固定（後でUIから設定したら bo を差し替える）
        bo = 1;

        // 初期通知：デモ用に CLIENT を先手にしておく（turn=1）
        send("WELCOME side=HOST seed=12345 oName=" + oName + " xName=" + xName + " bo=" + bo);
        turn = 1; moveNo = 0; cells = "EEEEEEEEE"; phase = "TRAP_O"; set = 1; oSet = 0; xSet = 0;
        send("START cells=" + cells + " phase=" + phase + " turn=" + turn + " moveNo=" + moveNo
                + " set=" + set + " oSet=" + oSet + " xSet=" + xSet);
        
        armTurnDeadline();
        fireConnected();
        fireStart();
        firePhase();

        // server は1接続運用なので閉じておく
        server.close(); server = null;
    }

    /** Client開始：HostのIPに接続してHELLO送信 */
    public void startClient(String hostIp) throws Exception {
        role = Role.CLIENT;
        Socket raw = new Socket(hostIp, port);
        conn = new NetConnection(raw);
        send("HELLO version=1 name=PlayerA");
        fireConnected();
    }

    /** 毎フレ呼ぶ：受信を捌いてローカル状態を更新 */
    public void update() {
        if (conn == null) return;
        String msg;
        while ((msg = conn.poll()) != null) {
            System.out.println("[NET-SVC] recv: " + msg);

            // --- 追加: WELCOME（名前・先取本数の同期、主にクライアント側で効く） ---
            if (msg.startsWith("WELCOME")) {
                // 既定値は今のフィールドを保ちつつ、受け取れたら上書き
                String oN = getValue(msg, "oName", oName);
                String xN = getValue(msg, "xName", xName);
                int b = parseInt(msg, "bo", bo);
                oName = oN; xName = xN; bo = b;
                // WELCOME では UI に即描画させる必要は薄いので通知は省略（必要なら onPhase を呼んでもOK）
                continue;
            }

            // --- START：初期化／リセット共有 ---
            if (msg.startsWith("START")) {
                cells = getValue(msg, "cells", cells);
                phase = getValue(msg, "phase", phase);
                turn  = parseInt(msg, "turn", turn);
                moveNo= parseInt(msg, "moveNo", moveNo);
                set   = parseInt(msg, "set", set);
                oSet  = parseInt(msg, "oSet", oSet);
                xSet  = parseInt(msg, "xSet", xSet);
                fireStart();
                firePhase();
                if (role == Role.HOST) armTurnDeadline();
                continue;
            }

            // --- APPLY：確定着手の反映 ---
            if (msg.startsWith("APPLY")) {
                cells = getValue(msg, "cells", cells);
                turn  = parseInt(msg, "turn", turn);
                moveNo= parseInt(msg, "moveNo", moveNo);
                fireApply();
                if (role == Role.HOST) armTurnDeadline();
                // フェーズは PLAY のままなので firePhase は省略（必要なら呼んでもOK）
                continue;
            }

            // --- RESULT：勝敗確定 ---
            if (msg.startsWith("RESULT")) {
                // カウントやセットはメッセージで上書き
                set  = parseInt(msg, "set", set);
                oSet = parseInt(msg, "oSet", oSet);
                xSet = parseInt(msg, "xSet", xSet);
                String winner = getValue(msg, "winner", "?");
                String reason = getValue(msg, "reason", "LINE");
                fireResult(winner, reason);
                clearDeadline();
                continue;
            }

            // --- MATCH_END：BO達成で試合終了 ---
            if (msg.startsWith("MATCH_END")) {
                String mw = getValue(msg, "winner", "?");
                oSet = parseInt(msg, "oSet", oSet);
                xSet = parseInt(msg, "xSet", xSet);
                fireMatchEnd(mw);
                clearDeadline();
                continue;
            }

            // --- RESET：引き分け→次セット（盤面リセット） ---
            if (msg.startsWith("RESET")) {
                cells = getValue(msg, "cells", "EEEEEEEEE");
                phase = getValue(msg, "phase", "TRAP_O");
                set   = parseInt(msg, "set", set);
                oSet  = parseInt(msg, "oSet", oSet);
                xSet  = parseInt(msg, "xSet", xSet);
                moveNo= 0;
                // 通知
                fireReset();
                fireStart();
                firePhase();
                clearDeadline();
                continue;
            }

            // --- MOVE：Host authoritative 処理 ---
            if (msg.startsWith("MOVE")) {
                // クライアントからの一手は Host が審判＆確定
                if (role == Role.HOST) {
                    int idx = parseInt(msg, "cell", -1);

                    // 今はデモ仕様：CLIENT(O) の番だけを許可（turn==1）
                    boolean legal = (0 <= idx && idx < 9)
                            && cells.charAt(idx) == 'E'
                            && turn == 1;

                    if (legal) {
                        // 盤面更新（O を置く）
                        cells = apply(cells, idx, 'O');
                        moveNo++;
                        turn = 0; // 次はHOST（デモ仕様）

                        // 確定を全員へ配信
                        try {
                            send("APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo);
                            armTurnDeadline();
                            // 必要なら fireApply(); をここで即時発火しても良い
                        } catch (IOException e) {
                            System.out.println("[NET-SVC] send APPLY error: " + e.getMessage());
                        }

                        // --- ここから 勝敗/引き分け判定 ---
                        char w = winnerOf(cells); // 'X' or 'O' or '\0'
                        if (w == 'X' || w == 'O') {
                            // セットカウント更新
                            if (w == 'X') xSet++; else oSet++;

                            String winner = (w == 'X') ? "X" : "O";
                            try {
                                send("RESULT winner=" + winner + " reason=LINE set=" + set
                                        + " oSet=" + oSet + " xSet=" + xSet);
                                clearDeadline();
                                phase = "RESULT";
                            } catch (IOException e) {
                                System.out.println("[NET-SVC] send RESULT error: " + e.getMessage());
                            }

                            // BO 達成なら試合終了（通知のみ）
                            if (oSet >= bo || xSet >= bo) {
                                String mw = (oSet > xSet) ? "O" : "X";
                                try {
                                    send("MATCH_END winner=" + mw + " oSet=" + oSet + " xSet=" + xSet);
                                    clearDeadline();
                                    phase = "RESULT";
                                } catch (IOException ignored) {}
                            }

                        } else if (boardFull(cells)) {
                            // 引き分け → 次セットへ（盤面初期化）
                            set++;
                            cells = "EEEEEEEEE";
                            turn = 1;            // 次もデモでは CLIENT 先手に
                            moveNo = 0;
                            phase = "TRAP_O";

                            try {
                                send("RESET cells=" + cells + " phase=" + phase
                                        + " set=" + set + " oSet=" + oSet + " xSet=" + xSet);
                            } catch (IOException e) {
                                System.out.println("[NET-SVC] send RESET error: " + e.getMessage());
                            }

                            // Host側ローカルにも即反映して通知（UIが更新できるように）
                            fireReset();   // onReset(nextSet)
                            fireStart();   // 盤面初期化通知
                            firePhase();

                        }
                        // --- 勝敗/引き分け判定 ここまで ---

                    } else {
                        // 不正手
                        try {
                            send("ERROR reason=illegal_move");
                        } catch (IOException ignored) {}
                        fireError("illegal_move");
                    }
                }

                // MOVE の処理はここで完了
                continue;
            }

            // --- ERROR：エラー通知 ---
            if (msg.startsWith("ERROR")) {
                fireError(msg);
                continue;
            }

            // （将来追加予定）
            // TRAP_* / ROLL_* / RESULT / RESET / MATCH_END ... もここに else if で足していく想定
        }
        // === ターンタイムアウト（Hostのみ判定） ===
        if (role == Role.HOST
                && deadlineMs > 0
                && !"RESULT".equals(phase)   // ★ゲーム終了フェーズでは動かない
                && System.currentTimeMillis() >= deadlineMs) {
            int idx = pickRandomEmpty(cells);
            if (idx >= 0) {
                if (turn == 0) {
                    // Hostの手番が切れた → Host側の石 'X' を自動で置く
                    cells = apply(cells, idx, 'X');
                    moveNo++;
                    turn = 1;
                    try { send("APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo); }
                    catch (IOException e) { System.out.println("[NET-SVC] send APPLY error: " + e.getMessage()); }

                } else {
                    // Clientの手番が切れた → Hostが代理で 'O' を置く（Host authoritative）
                    cells = apply(cells, idx, 'O');
                    moveNo++;
                    turn = 0;
                    try { send("APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo); }
                    catch (IOException e) { System.out.println("[NET-SVC] send APPLY error: " + e.getMessage()); }
                }

                // 勝敗／引き分け判定（あなたの既存ロジックを再利用）
                char w = winnerOf(cells);
                if (w == 'X' || w == 'O') {
                    if (w == 'X') xSet++; else oSet++;
                    String winner = (w == 'X') ? "X" : "O";
                    try { send("RESULT winner=" + winner + " reason=TIME set=" + set + " oSet=" + oSet + " xSet=" + xSet); }
                    catch (IOException e) { System.out.println("[NET-SVC] send RESULT error: " + e.getMessage()); }
                    if (oSet >= bo || xSet >= bo) {
                        String mw = (oSet > xSet) ? "O" : "X";
                        try { send("MATCH_END winner=" + mw + " oSet=" + oSet + " xSet=" + xSet); } catch (IOException ignored) {}
                    }
                    clearDeadline();
                } else if (boardFull(cells)) {
                    set++; cells = "EEEEEEEEE"; turn = 1; moveNo = 0; phase = "TRAP_O";
                    try { send("RESET cells=" + cells + " phase=" + phase + " set=" + set + " oSet=" + oSet + " xSet=" + xSet); }
                    catch (IOException e) { System.out.println("[NET-SVC] send RESET error: " + e.getMessage()); }
                    fireReset(); fireStart(); firePhase();
                    armTurnDeadline(); // 次セットの最初の手番に締切
                } else {
                    // 継続ゲーム → 次の手番に締切を張り直し
                    armTurnDeadline();
                }
            } else {
                clearDeadline(); // 念のため
            }
        }

    }

    /** クリック等の入力で呼ぶ：自分の番だけ送る/確定する */
    public void requestMove(int cellIndex) {
        if (conn == null) return;
        if (!isMyTurn()) return;
        if (cellIndex < 0 || cellIndex >= 9) return;
        if (cells.charAt(cellIndex) != 'E') return;

        if (role == Role.HOST) {
            // HOSTの番：ローカルで確定し、APPLYをブロードキャスト
            cells = apply(cells, cellIndex, 'X');
            moveNo++;
            turn = 1; // 次はCLIENT
            try {
                send("APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo);
                armTurnDeadline();
            } catch (IOException e) {
                System.out.println("[NET-SVC] send APPLY error: " + e.getMessage());
            }

            // 勝敗/引き分けチェック（Host authoritative）
            char w = winnerOf(cells);
            if (w == 'X' || w == 'O') {
                if (w == 'X') xSet++; else oSet++;
                String winner = (w == 'X') ? "X" : "O";
                try {
                    send("RESULT winner=" + winner + " reason=LINE set=" + set
                            + " oSet=" + oSet + " xSet=" + xSet);
                    clearDeadline();
                    phase = "RESULT";
                } catch (IOException e) {
                    System.out.println("[NET-SVC] send RESULT error: " + e.getMessage());
                }
                if (oSet >= bo || xSet >= bo) {
                    String mw = (oSet > xSet) ? "O" : "X";
                    try { send("MATCH_END winner=" + mw + " oSet=" + oSet + " xSet=" + xSet); } catch (IOException ignored) {}
                    clearDeadline();
                    phase = "RESULT";
                }
            } else if (boardFull(cells)) {
                set++;
                cells = "EEEEEEEEE"; turn = 1; moveNo = 0; phase = "TRAP_O";
                try {
                    send("RESET cells=" + cells + " phase=" + phase
                            + " set=" + set + " oSet=" + oSet + " xSet=" + xSet);
                } catch (IOException e) {
                    System.out.println("[NET-SVC] send RESET error: " + e.getMessage());
                }
                fireReset(); fireStart(); firePhase();
            }

        } else {
            // CLIENTの番：MOVEをHostへ送る（Hostが審判）
            try {
                send("MOVE cell=" + cellIndex);
            } catch (IOException e) {
                System.out.println("[NET-SVC] send error: " + e.getMessage());
            }
        }
    }


    /** 終了処理 */
    public void close() {
        try { if (conn != null) conn.close(); } catch (Exception ignored) {}
        try { if (server != null) server.close(); } catch (Exception ignored) {}
        conn = null; server = null;
        fireDisconnected("closed");
        role = null;
    }

    // ===== 内部ヘルパ =====
    private void send(String s) throws IOException {
        if (conn != null) conn.send(s);
    }

    private String waitMsg(long timeoutMs) throws Exception {
        long end = System.currentTimeMillis() + timeoutMs;
        String m;
        while ((m = (conn != null ? conn.poll() : null)) == null) {
            if (System.currentTimeMillis() > end) throw new IOException("timeout");
            try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        }
        return m;
    }

    private static int parseInt(String s, String key, int def) {
        int i = s.indexOf(key + "=");
        if (i < 0) return def;
        int j = s.indexOf(' ', i);
        String v = (j < 0) ? s.substring(i + key.length() + 1) : s.substring(i + key.length() + 1, j);
        try { return Integer.parseInt(v); } catch (Exception e) { return def; }
    }

    private static String getValue(String s, String key, String def) {
        int i = s.indexOf(key + "=");
        if (i < 0) return def;
        int j = s.indexOf(' ', i);
        String v = (j < 0) ? s.substring(i + key.length() + 1) : s.substring(i + key.length() + 1, j);
        return v;
    }

    private static String apply(String cells, int idx, char ch) {
        char[] a = cells.toCharArray();
        a[idx] = ch;
        return new String(a);
    }

    // === 勝敗・引き分け判定 ===
    private static final int[][] LINES = {
            {0,1,2},{3,4,5},{6,7,8}, // rows
            {0,3,6},{1,4,7},{2,5,8}, // cols
            {0,4,8},{2,4,6}          // diags
    };

    private static char winnerOf(String cells) {
        for (int[] l : LINES) {
            char a=cells.charAt(l[0]), b=cells.charAt(l[1]), c=cells.charAt(l[2]);
            if (a!='E' && a==b && b==c) return a; // 'X' or 'O'
        }
        return '\0';
    }
    private static boolean boardFull(String cells) {
        return cells.indexOf('E') < 0;
    }

    // --- ターン制限管理（Hostのみ腕時計を持つ） ---
    private void armTurnDeadline() {
        if (role == Role.HOST) deadlineMs = System.currentTimeMillis() + TURN_LIMIT;
    }
    private void clearDeadline() { deadlineMs = 0L; }

    private static int pickRandomEmpty(String cells) {
        int[] idx = new int[9]; int n = 0;
        for (int i = 0; i < 9; i++) if (cells.charAt(i) == 'E') idx[n++] = i;
        if (n == 0) return -1;
        // すごく簡易な乱数（seedはWELCOMEのseedなどにしてもOK）
        int r = (int)(System.nanoTime() & 0x7fffffff);
        return idx[r % n];
    }

}
