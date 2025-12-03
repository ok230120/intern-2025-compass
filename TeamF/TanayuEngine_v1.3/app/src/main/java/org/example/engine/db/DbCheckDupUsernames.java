package org.example.engine.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * username の重複（論理削除含む）をチェックするユーティリティ。
 */
public class DbCheckDupUsernames {
    public static void main(String[] args) throws Exception {
        Database.initialize();
        try (Connection c = Database.getConnection()) {
            String dupSql = "SELECT username, COUNT(*) AS cnt FROM user_stats GROUP BY username HAVING cnt > 1";
            try (PreparedStatement ps = c.prepareStatement(dupSql); ResultSet rs = ps.executeQuery()) {
                List<String> dups = new ArrayList<>();
                while (rs.next()) {
                    dups.add(rs.getString(1));
                }
                if (dups.isEmpty()) {
                    System.out.println("No duplicate usernames found.");
                    return;
                }
                System.out.println("Duplicate usernames found: " + dups.size());
                for (String u : dups) {
                    System.out.println("- " + u);
                    printRowsFor(c, u);
                }
            }
        }
    }

    private static void printRowsFor(Connection c, String username) throws Exception {
        String rows = "SELECT id, username, rate, total, win, lose, created_at, edited_at, deleted_at " +
                      "FROM user_stats WHERE username = ? ORDER BY created_at";
        try (PreparedStatement ps = c.prepareStatement(rows)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("  id=%s, del=%s, created=%s, rate=%d, total=%d, win=%d, lose=%d%n",
                        rs.getString("id"), rs.getString("deleted_at"), rs.getString("created_at"),
                        rs.getInt("rate"), rs.getInt("total"), rs.getInt("win"), rs.getInt("lose"));
                }
            }
        }
    }
}
