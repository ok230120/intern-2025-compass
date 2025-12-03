package org.example.engine.db;

import org.example.engine.core.Rating;

import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 対戦結果を確定し、双方のレートと戦績（total/win/lose）を同一トランザクションで更新するサービス。
 */
public class MatchResultService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private static String nowIso() {
        return OffsetDateTime.now(ZoneOffset.ofHours(9)).format(FMT);
    }

    private static String uuidV4() {
        return UUID.randomUUID().toString();
    }

    public static class MatchUpdate {
        public final String idA;
        public final String idB;
        public final int beforeRateA;
        public final int beforeRateB;
        public final int afterRateA;
        public final int afterRateB;
        public final int beforeTotalA;
        public final int beforeTotalB;
        public final int beforeWinA;
        public final int beforeWinB;
        public final int beforeLoseA;
        public final int beforeLoseB;
        public final int afterTotalA;
        public final int afterTotalB;
        public final int afterWinA;
        public final int afterWinB;
        public final int afterLoseA;
        public final int afterLoseB;

        public MatchUpdate(String idA, String idB, 
                          int beforeRateA, int beforeRateB, int afterRateA, int afterRateB,
                          int beforeTotalA, int beforeTotalB, int afterTotalA, int afterTotalB,
                          int beforeWinA, int beforeWinB, int afterWinA, int afterWinB,
                          int beforeLoseA, int beforeLoseB, int afterLoseA, int afterLoseB) {
            this.idA = idA; this.idB = idB;
            this.beforeRateA = beforeRateA; this.beforeRateB = beforeRateB;
            this.afterRateA = afterRateA; this.afterRateB = afterRateB;
            this.beforeTotalA = beforeTotalA; this.beforeTotalB = beforeTotalB;
            this.afterTotalA = afterTotalA; this.afterTotalB = afterTotalB;
            this.beforeWinA = beforeWinA; this.beforeWinB = beforeWinB;
            this.afterWinA = afterWinA; this.afterWinB = afterWinB;
            this.beforeLoseA = beforeLoseA; this.beforeLoseB = beforeLoseB;
            this.afterLoseA = afterLoseA; this.afterLoseB = afterLoseB;
        }
    }

    /**
     * 対戦結果を確定する。
     * @param usernameA プレイヤーAのユーザー名（必須・空文字不可）
     * @param usernameB プレイヤーBのユーザー名（必須・空文字不可、Aと異なること）
     * @param scoreA Aの実スコア（勝ち=1.0、引き分け=0.5、負け=0.0）
     * @param k EloのK係数（例:16）
     */
    public MatchUpdate confirm(String usernameA, String usernameB, double scoreA, double k) throws SQLException {
        if (usernameA == null || usernameA.isBlank() || usernameB == null || usernameB.isBlank()) {
            throw new IllegalArgumentException("username must not be blank");
        }
        if (usernameA.length() > 10 || usernameB.length() > 10) {
            throw new IllegalArgumentException("username length must be <= 10");
        }
        if (usernameA.equals(usernameB)) {
            throw new IllegalArgumentException("two different users required");
        }
        if (scoreA < 0.0 || scoreA > 1.0) {
            throw new IllegalArgumentException("scoreA must be 0.0, 0.5, or 1.0 range");
        }

        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String now = nowIso();

                // A を取得/復活/新規
                UserRow a = getOrReviveOrCreate(conn, usernameA, now);
                // B を取得/復活/新規
                UserRow b = getOrReviveOrCreate(conn, usernameB, now);

                // レート計算
                int roA = a.rate;
                int roB = b.rate;
                double scoreB = 1.0 - scoreA; // 引き分け時は 0.5
                int rnA = Rating.newRatingInt(roA, roB, scoreA, k);
                int rnB = Rating.newRatingInt(roB, roA, scoreB, k);

                // A 更新
                int winIncA = (scoreA >= 0.999) ? 1 : 0;
                int loseIncA = (scoreA <= 0.001) ? 1 : 0;
                int newTotalA = a.total + 1;
                int newWinA = a.win + winIncA;
                int newLoseA = a.lose + loseIncA;
                updateUser(conn, a.id, rnA, newTotalA, newWinA, newLoseA, now);

                // B 更新
                int winIncB = (scoreB >= 0.999) ? 1 : 0;
                int loseIncB = (scoreB <= 0.001) ? 1 : 0;
                int newTotalB = b.total + 1;
                int newWinB = b.win + winIncB;
                int newLoseB = b.lose + loseIncB;
                updateUser(conn, b.id, rnB, newTotalB, newWinB, newLoseB, now);

                conn.commit();
                return new MatchUpdate(a.id, b.id, 
                                     roA, roB, rnA, rnB,
                                     a.total, b.total, newTotalA, newTotalB,
                                     a.win, b.win, newWinA, newWinB,
                                     a.lose, b.lose, newLoseA, newLoseB);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public MatchUpdate confirm(String usernameA, String usernameB, double scoreA) throws SQLException {
        return confirm(usernameA, usernameB, scoreA, 16.0);
    }

    // 未削除 > 削除済み復活 > 新規の順で取得/作成
    private UserRow getOrReviveOrCreate(Connection conn, String username, String now) throws SQLException {
        // 未削除
        String sel = "SELECT id, rate, total, win, lose FROM user_stats WHERE username = ? AND deleted_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sel)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
            return new UserRow(
                rs.getString("id"),
                rs.getInt("rate"),
                rs.getInt("total"),
                rs.getInt("win"),
                rs.getInt("lose")
            );
                }
            }
        }
        // 削除済み
        String selDel = "SELECT id, rate, total, win, lose FROM user_stats WHERE username = ? AND deleted_at IS NOT NULL";
        try (PreparedStatement ps = conn.prepareStatement(selDel)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String id = rs.getString("id");
                    // 復活 (既存値は保持するポリシー)
                    String upd = "UPDATE user_stats SET deleted_at = NULL, edited_at = ? WHERE id = ?";
                    try (PreparedStatement ups = conn.prepareStatement(upd)) {
                        ups.setString(1, now);
                        ups.setString(2, id);
                        ups.executeUpdate();
                    }
            return new UserRow(
                id,
                rs.getInt("rate"),
                rs.getInt("total"),
                rs.getInt("win"),
                rs.getInt("lose")
            );
                }
            }
        }
        // 新規作成 (rate=1000)
        String id = uuidV4();
        String ins = "INSERT INTO user_stats (id, username, rate, total, win, lose, created_at, edited_at, deleted_at) VALUES (?,?,?,?,?,?,?,?,NULL)";
        try (PreparedStatement ps = conn.prepareStatement(ins)) {
            ps.setString(1, id);
            ps.setString(2, username);
            ps.setInt(3, 1000);
            ps.setInt(4, 0);
            ps.setInt(5, 0);
            ps.setInt(6, 0);
            ps.setString(7, now);
            ps.setString(8, now);
            ps.executeUpdate();
        }
        return new UserRow(id, 1000, 0, 0, 0);
    }

    private void updateUser(Connection conn, String id, int rate, int total, int win, int lose, String now) throws SQLException {
        String upd = "UPDATE user_stats SET rate=?, total=?, win=?, lose=?, edited_at=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setInt(1, rate);
            ps.setInt(2, total);
            ps.setInt(3, win);
            ps.setInt(4, lose);
            ps.setString(5, now);
            ps.setString(6, id);
            ps.executeUpdate();
        }
    }

    private static class UserRow {
        final String id; final int rate; final int total; final int win; final int lose;
        UserRow(String id, int rate, int total, int win, int lose) {
            this.id = id; this.rate = rate; this.total = total; this.win = win; this.lose = lose;
        }
    }
}
