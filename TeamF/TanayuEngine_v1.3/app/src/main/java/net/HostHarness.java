package net;

public class HostHarness {
    public static void main(String[] args) throws Exception {
        GameNetService svc = new GameNetService();
        Runtime.getRuntime().addShutdownHook(new Thread(svc::close)); // Ctrl+C 等で確実にクローズ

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

        // ここで待受（ブロック）
        svc.startHostBlocking();

        new Thread(() -> {
            try {
                // 1回目: Oの対角勝ちを邪魔しないために 2 番に置く
                Thread.sleep(350);
                if ( /* いまHOSTの番？ */ true ) {
                    svc.requestMove(2);   // X at 2
                }

                // 2回目: さらに1手打ってターンを O に返す（0は避ける）
                Thread.sleep(500);
                String cs = svc.getCells();
                int[] order = {6,1,3,5,7}; // 0 を避ける
                for (int i : order) {
                    if (cs.charAt(i) == 'E' && svc.isMyTurn()) {
                        svc.requestMove(i);
                        break;
                    }
                }
            } catch (InterruptedException ignored) {}
        }).start();



        // 受信処理ループ
        while (svc.isConnected()) {
            svc.update();
            try { Thread.sleep(16); } catch (InterruptedException ignored) { break; }
        }
        svc.close();
    }
}
