# Local 2PC Net API（Host/Join 最小）

このドキュメントは **UI担当がボタンからローカル通信を繋ぐ**ための使い方メモです。  
ネットワーク実装は `net.GameNetService` にまとまっています。

---

## 公開API（UIが呼ぶもの）
- 接続開始  
  - **Host（募集）**：`service.setListener(l);` → **別スレッドで** `service.startHostBlocking();`  
  - **Client（参加）**：`service.setListener(l); service.startClient("<host-ip>");`
- 毎フレーム更新：`service.update();`
- 一手送信：`service.requestMove(cellIndex);`
- 参照系：`service.getCells()`, `service.getTurn()`, `service.isMyTurn()`, `service.isConnected()`
- 終了：`service.close();`

> **注意**：`startHostBlocking()` はブロッキングなので**必ず別スレッド**で呼んでください（UIスレッドを止めない）。

---

## 使い方サンプル（UI側）

```java
// 例：どこかの初期化コード（タイトル→ゲーム遷移前後）
var svc = net.NetLocator.service; // 共有インスタンス、なければ new GameNetService()

// 1) リスナー（UI更新）をセット
svc.setListener(new net.NetListener() {
  @Override public void onConnected(net.GameNetService.Role role) {
    // 「接続中→接続済み」UIの切替など
  }
  @Override public void onStart(String cells, int turn, int moveNo) {
    // 盤面を初期化（cells は 'E','X','O' の9文字）
  }
  @Override public void onApply(String cells, int turn, int moveNo) {
    // 盤面更新（描画に反映）
  }
  @Override public void onError(String reason) {
    // トースト/ダイアログ表示
  }
  @Override public void onDisconnected(String cause) {
    // タイトルに戻すなど
  }
});

// 2) Host/Client の開始（ボタンクリック時）
new Thread(() -> {
  try { svc.startHostBlocking(); } catch (Exception e) { /* show error */ }
}).start();
// or
new Thread(() -> {
  try { svc.startClient("<host-ip>"); } catch (Exception e) { /* show error */ }
}).start();

// 3) ゲームループ（毎フレーム）
svc.update();

// 4) マウスクリック等の入力
if (svc.isMyTurn()) {
  svc.requestMove(cellIndex);  // 0..8
}

// 5) 描画（例）
String cells = svc.getCells(); // 'E','X','O'
int turn = svc.getTurn();      // 0=HOST, 1=CLIENT
