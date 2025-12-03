package net;

public class ClientHarness {
    public static void main(String[] args) throws Exception {
        GameNetService svc = new GameNetService();

        // （任意）ログを見やすくする簡易リスナー
        svc.setListener(new NetListener() {
            @Override public void onConnected(GameNetService.Role role) {
                System.out.println("[LIS] connected role=" + role);
            }
            @Override public void onStart(String cells, int turn, int moveNo) {
                System.out.println("[LIS] START cells=" + cells + " turn=" + turn + " moveNo=" + moveNo);
            }
            @Override public void onApply(String cells, int turn, int moveNo) {
                System.out.println("[LIS] APPLY cells=" + cells + " turn=" + turn + " moveNo=" + moveNo);
            }
            @Override public void onError(String reason) {
                System.out.println("[LIS] ERROR " + reason);
            }
            @Override public void onDisconnected(String cause) {
                System.out.println("[LIS] DISCONNECTED " + cause);
            }
        });

        // === ここまで初期化 ===

        // ★ ホストに接続（自分の環境のホストIPに合わせてね）
        System.out.println("[CLIENT] connect to 127.0.0.1:50500");
        svc.startClient("127.0.0.1");

        // ★★★ ここに “自動で数手打つスレッド” を追加 ★★★
        new Thread(() -> {
            try {
                Thread.sleep(200);  // STARTを受けてから
                svc.requestMove(4); // O at 4（中央）

                Thread.sleep(400);  // Hostの1手目(2番)を待つ
                svc.requestMove(8); // O at 8（右下）

                Thread.sleep(600);  // Hostの2手目を待つ（0を避けてくれる）
                svc.requestMove(0); // O at 0 → 0,4,8 の対角で O 勝ち
            } catch (InterruptedException ignored) {}
        }).start();

        // 毎フレーム更新（簡易ループ）
        System.out.println("[CLIENT] Enterで終了（受信は継続表示）");
        while (System.in.available() == 0) {
            svc.update();
            try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        }

        svc.close();
    }
}
