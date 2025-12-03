package org.example.engine.db;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 初期テーブル定義とスキーマ移行（id を TEXT PRIMARY KEY に変更）。
 */
final class Migrations {
    private Migrations() {}

    static void apply(Connection conn) throws SQLException {
        // テーブルが存在しなければ、新スキーマで作成
        if (!tableExists(conn, "user_stats")) {
            createUserStatsTableV2(conn);
        } else {
            // 既存テーブルの id 型を確認して、INTEGER なら TEXT へ移行
            String idType = getIdColumnType(conn, "user_stats");
            if (idType != null && idType.equalsIgnoreCase("INTEGER")) {
                migrateUserStatsIdToText(conn);
            } else {
                // 念のためインデックスを保証
                ensureIndexes(conn);
            }
        }
        // username 長さ<=10 の制約をトリガで保証（既存テーブル向け）
        ensureUsernameLengthLimit(conn);
    }

    private static boolean tableExists(Connection conn, String table) throws SQLException {
        String sql = "SELECT name FROM sqlite_master WHERE type='table' AND name=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static String getIdColumnType(Connection conn, String table) throws SQLException {
        String sql = "PRAGMA table_info(" + table + ")";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String name = rs.getString("name");
                if ("id".equalsIgnoreCase(name)) {
                    return rs.getString("type");
                }
            }
        }
        return null;
    }

    private static void createUserStatsTableV2(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS user_stats (" +
                    "id TEXT PRIMARY KEY NOT NULL CHECK (" +
                        "length(id) = 36 AND " +
                        "substr(lower(id), 9, 1) = '-' AND " +
                        "substr(lower(id),14, 1) = '-' AND " +
                        "substr(lower(id),19, 1) = '-' AND " +
                        "substr(lower(id),24, 1) = '-' AND " +
                        "substr(lower(id),15, 1) = '4' AND " +
                        "substr(lower(id),20, 1) IN ('8','9','a','b')" +
                    ")," +
                    "username TEXT NOT NULL CHECK (length(username) <= 10)," +
                    "rate INTEGER NOT NULL DEFAULT 0," +
                    "total INTEGER NOT NULL DEFAULT 0," +
                    "win INTEGER NOT NULL DEFAULT 0," +
                    "lose INTEGER NOT NULL DEFAULT 0," +
                    "created_at TEXT NOT NULL," +
                    "edited_at TEXT," +
                    "deleted_at TEXT" +
                ");"
            );
        }
        ensureIndexes(conn);
    }

    private static void ensureIndexes(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            // 旧インデックス（非ユニーク/部分ユニーク）があれば削除
            st.executeUpdate("DROP INDEX IF EXISTS idx_user_stats_username;");
            st.executeUpdate("DROP INDEX IF EXISTS ux_user_stats_username;");
            // 論理削除済みも含めた完全ユニーク
            st.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS ux_user_stats_username_all ON user_stats(username);");
        }
    }

    private static void migrateUserStatsIdToText(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS user_stats_new (" +
                    "id TEXT PRIMARY KEY NOT NULL CHECK (" +
                        "length(id) = 36 AND " +
                        "substr(lower(id), 9, 1) = '-' AND " +
                        "substr(lower(id),14, 1) = '-' AND " +
                        "substr(lower(id),19, 1) = '-' AND " +
                        "substr(lower(id),24, 1) = '-' AND " +
                        "substr(lower(id),15, 1) = '4' AND " +
                        "substr(lower(id),20, 1) IN ('8','9','a','b')" +
                    ")," +
                    "username TEXT NOT NULL CHECK (length(username) <= 10)," +
                    "rate INTEGER NOT NULL DEFAULT 1000," +
                    "total INTEGER NOT NULL DEFAULT 0," +
                    "win INTEGER NOT NULL DEFAULT 0," +
                    "lose INTEGER NOT NULL DEFAULT 0," +
                    "created_at TEXT NOT NULL," +
                    "edited_at TEXT," +
                    "deleted_at TEXT" +
                ");"
            );
        }

        // 旧データを読み出して UUID を付与してコピー
        List<Row> rows = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT username, rate, total, win, lose, created_at, edited_at, deleted_at FROM user_stats")) {
            while (rs.next()) {
                Row r = new Row();
                r.username = rs.getString(1);
                r.rate = rs.getInt(2);
                r.total = rs.getInt(3);
                r.win = rs.getInt(4);
                r.lose = rs.getInt(5);
                r.createdAt = rs.getString(6);
                r.editedAt = rs.getString(7);
                r.deletedAt = rs.getString(8);
                rows.add(r);
            }
        }

        String ins = "INSERT INTO user_stats_new (id, username, rate, total, win, lose, created_at, edited_at, deleted_at) VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(ins)) {
            for (Row r : rows) {
                String uuid = UUID.randomUUID().toString();
                ps.setString(1, uuid);
                ps.setString(2, r.username);
                ps.setInt(3, r.rate);
                ps.setInt(4, r.total);
                ps.setInt(5, r.win);
                ps.setInt(6, r.lose);
                ps.setString(7, r.createdAt);
                ps.setString(8, r.editedAt);
                ps.setString(9, r.deletedAt);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (Statement st = conn.createStatement()) {
            st.executeUpdate("DROP TABLE user_stats");
            st.executeUpdate("ALTER TABLE user_stats_new RENAME TO user_stats");
        }

        ensureIndexes(conn);
    }

    // 既存テーブルに対し、username 長さを 10 以内に制約するトリガを保証
    private static void ensureUsernameLengthLimit(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("CREATE TRIGGER IF NOT EXISTS trg_user_stats_username_len_ins " +
                    "BEFORE INSERT ON user_stats " +
                    "FOR EACH ROW WHEN length(NEW.username) > 10 " +
                    "BEGIN SELECT RAISE(ABORT, 'username too long (max 10)'); END;");

            st.executeUpdate("CREATE TRIGGER IF NOT EXISTS trg_user_stats_username_len_upd " +
                    "BEFORE UPDATE OF username ON user_stats " +
                    "FOR EACH ROW WHEN length(NEW.username) > 10 " +
                    "BEGIN SELECT RAISE(ABORT, 'username too long (max 10)'); END;");
        }
    }

    private static class Row {
        String username;
        int rate;
        int total;
        int win;
        int lose;
        String createdAt;
        String editedAt;
        String deletedAt;
    }
}
