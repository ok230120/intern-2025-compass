package net;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;


/**
 * 最小実装のホスト側エントリポイント。
 * - 50500番ポートで待受
 * - クライアントからの HELLO を受信
 * - WELCOME と START を送信（最初の手番はクライアント=1にしてデモしやすく）
 * - MOVE を受けたら合法判定して APPLY を返す
 *
 * 依存：同パッケージの NetConnection（受信専用スレッド＋キュー）
 */
public class HostMain {

    private static final int PORT = 50500;

    public static void main(String[] args) {
        System.out.println("[HOST] listen on " + PORT);

        try (ServerSocket server = new ServerSocket(PORT);
             Socket raw = server.accept();
             NetConnection conn = new NetConnection(raw)) {

            System.out.println("[HOST] connected: " + raw.getInetAddress());

            // 1) 最初の HELLO を待つ（5秒以内）
            String hello = waitMsg(conn, 5000);
            System.out.println("[HOST] first: " + hello);

            // 2) 参加受理と初期状態の通知
            conn.send("WELCOME side=HOST seed=12345");

            // 3x3 盤の初期化（'E' = empty）
            String cells = "EEEEEEEEE";

            // デモ用に、最初の手番を「クライアント=1」にしておく
            // → Client がすぐ MOVE を送ると APPLY が返るのを確認しやすい
            int turn = 1; // 0=HOST, 1=CLIENT

            conn.send("START cells=" + cells + " turn=" + turn + " moveNo=0");

            // 3) メインループ：MOVE を受けて確定し、APPLY を返す
            int moveNo = 0;
            while (true) {
                String msg = conn.poll();
                if (msg == null) {
                    // 何もなければ軽くスリープ
                    try { Thread.sleep(10); } catch (InterruptedException ignored) {}
                    continue;
                }

                System.out.println("[HOST] recv: " + msg);

                if (msg.startsWith("MOVE")) {
                    // 例: "MOVE cell=4"
                    int idx = parseInt(msg, "cell", -1);

                    // 合法判定：0..8 / 空きマス / クライアントの手番
                    if (0 <= idx && idx < 9 && cells.charAt(idx) == 'E' && turn == 1) {
                        // CLIENT は 'O'、HOST は 'X' を置く想定
                        cells = apply(cells, idx, 'O');
                        moveNo++;
                        // 手番交代：次は HOST
                        turn = 0;
                        conn.send("APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo);

                        // （必要に応じて勝敗判定→ RESULT を送る処理をここに追加予定）
                    } else {
                        conn.send("ERROR reason=illegal_move");
                    }
                }
                // 将来拡張: PING/PONG, BYE, SYNC などをここで捌く
            }

        } catch (IOException e) {
            System.out.println("[HOST] io error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("[HOST] error: " + e.getMessage());
        }
    }

    // ===== ヘルパ =====

    /** 指定ms内に1件だけ受信。来なければ例外 */
    private static String waitMsg(NetConnection c, long timeoutMs) throws Exception {
        long end = System.currentTimeMillis() + timeoutMs;
        String m;
        while ((m = c.poll()) == null) {
            if (System.currentTimeMillis() > end) throw new IOException("timeout");
            try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        }
        return m;
    }

    /** " key=123 " の 123 を抜き出す簡易パーサ */
    private static int parseInt(String s, String key, int def) {
        int i = s.indexOf(key + "=");
        if (i < 0) return def;
        int j = s.indexOf(' ', i);
        String v = (j < 0) ? s.substring(i + key.length() + 1) : s.substring(i + key.length() + 1, j);
        try { return Integer.parseInt(v); } catch (Exception e) { return def; }
    }

    /** 盤面文字列の idx に ch を置く */
    private static String apply(String cells, int idx, char ch) {
        char[] a = cells.toCharArray();
        a[idx] = ch;
        return new String(a);
    }
}
