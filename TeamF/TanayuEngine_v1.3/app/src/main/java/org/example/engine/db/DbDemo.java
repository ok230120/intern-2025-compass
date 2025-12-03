package org.example.engine.db;

/**
 * getOrCreateByUsername のデモ用CLI。
 * 使い方: Gradle タスク :app:dbDemo から起動（username はプロパティで渡せます）。
 */
public class DbDemo {
    public static void main(String[] args) {
        // DB初期化
        Database.initialize();
        String username = args != null && args.length > 0 && args[0] != null && !args[0].isBlank()
                ? args[0]
                : "player_demo";
        try {
            UserStatsDao dao = new UserStatsDao();
            // 1回目: なければ作成→返す、あればそのまま返す
            UserStats u1 = dao.getOrCreateByUsername(username);
            print("getOrCreate #1", u1);

            // 2回目: 既存を取得するはず（同じid）
            UserStats u2 = dao.getOrCreateByUsername(username);
            print("getOrCreate #2", u2);

            System.out.println("Same ID? " + (u1.getId().equals(u2.getId())));
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void print(String label, UserStats u) {
        System.out.println("[" + label + "] id=" + u.getId() +
                ", username=" + u.getUsername() +
                ", rate=" + u.getRate() +
                ", total=" + u.getTotal() +
                ", win=" + u.getWin() +
                ", lose=" + u.getLose() +
                ", created_at=" + u.getCreatedAt() +
                ", edited_at=" + u.getEditedAt() +
                ", deleted_at=" + u.getDeletedAt());
    }
}
