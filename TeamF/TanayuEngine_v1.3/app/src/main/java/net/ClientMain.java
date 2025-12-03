package net;

import java.io.IOException;
import java.net.Socket;

/**
 * 最小実装のクライアント側。
 * - 起動すると Host(IP: 既定は 127.0.0.1) に接続
 * - HELLO を送信
 * - START を受け取ったら、デモとして "MOVE cell=4" を1回送る
 * - 以後、受信メッセージを表示し続ける（Enterで終了）
 *
 * 依存：同パッケージの NetConnection
 */
public class ClientMain {

    private static final int PORT = 50500;

    public static void main(String[] args) {
        String hostIp = (args.length >= 1) ? args[0] : "127.0.0.1";
        System.out.println("[CLIENT] connect to " + hostIp + ":" + PORT);

        try (Socket raw = new Socket(hostIp, PORT);
             NetConnection conn = new NetConnection(raw)) {

            // 1) HELLO を送る
            conn.send("HELLO version=1 name=PlayerA");

            // 2) WELCOME を（最大5秒）待つ（来たらログ、来なくても続行は可能）
            try {
                String welcome = waitMsg(conn, 5000);
                System.out.println("[CLIENT] first recv: " + welcome);
                // WELCOMEでなかったら、そのままログに出すだけ（厳密な型チェックはあとで）
            } catch (Exception e) {
                System.out.println("[CLIENT] (note) no first message in time: " + e.getMessage());
            }

            // 3) START を待つ（ここで turn や cells を受け取る）
            String start = waitMsg(conn, 5000);
            System.out.println("[CLIENT] recv START: " + start);

            // 4) デモ：cell=4 に一手だけ置いてみる
            //    HostMain 側が turn=1（=CLIENTの番）で START を出している想定なので、そのまま打てる
            Thread.sleep(500); // 少し待ってから送る（ログが見やすいように）
            conn.send("MOVE cell=4");

            System.out.println("[CLIENT] Enterで終了（受信は継続表示）");
            // 5) 受信表示ループ（Enter が押されるまで）
            while (System.in.available() == 0) {
                String msg = conn.poll();
                if (msg != null) {
                    System.out.println("[CLIENT] recv: " + msg);
                } else {
                    try { Thread.sleep(10); } catch (InterruptedException ignored) {}
                }
            }

        } catch (IOException e) {
            System.out.println("[CLIENT] io error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("[CLIENT] error: " + e.getMessage());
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
}
