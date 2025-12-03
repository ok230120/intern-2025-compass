package org.example.engine.db;

import java.util.List;

/**
 * SQLite の中身確認用 簡易CLI。
 * - user_stats を一覧表示
 */
public class DbTool {
    public static void main(String[] args) {
        // 初期化（テーブルがなければ作成）
        Database.initialize();
        try {
            UserStatsDao dao = new UserStatsDao();
            List<UserStats> list = dao.listAll();
            if (list.isEmpty()) {
                System.out.println("user_stats is empty");
            } else {
                System.out.println("id(UUID)\tusername\trate\ttotal\twin\tlose\tcreated_at\tedited_at\tdeleted_at");
                for (UserStats u : list) {
                    System.out.printf("%s\t%s\t%d\t%d\t%d\t%d\t%s\t%s\t%s%n",
                        nvl(u.getId()), u.getUsername(), u.getRate(), u.getTotal(), u.getWin(), u.getLose(),
                        nvl(u.getCreatedAt()), nvl(u.getEditedAt()), nvl(u.getDeletedAt()));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static String nvl(String s) { return s == null ? "" : s; }
}
