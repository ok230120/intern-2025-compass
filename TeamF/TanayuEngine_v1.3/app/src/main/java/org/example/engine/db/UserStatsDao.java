package org.example.engine.db;

import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserStatsDao {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    // 現在の JST 時刻を ISO-8601 形式で取得
    private static String nowIso() {
        return OffsetDateTime.now(ZoneOffset.ofHours(9)).format(FMT);
    }

    // データベースに新しい user_stats レコードを挿入し、生成された UUID を返す
    // 平たく言うとデータベース更新用の関数(新規作成も兼ねてる)
    public String insert(UserStats u) throws SQLException {
    if (u.getUsername() != null) validateUsername(u.getUsername());
        String sql = "INSERT INTO user_stats (id, username, rate, total, win, lose, created_at, edited_at, deleted_at) VALUES (?,?,?,?,?,?,?,?,?)";
        String id = (u.getId() != null && !u.getId().isEmpty()) ? u.getId() : uuidV4();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String now = nowIso();
            String username = (u.getUsername() != null && !u.getUsername().isBlank())
                    ? u.getUsername()
                    : generateDefaultUsername(c);
        validateUsername(username);

            ps.setString(1, id);
            ps.setString(2, username);
            ps.setInt(3, u.getRate());
            ps.setInt(4, u.getTotal());
            ps.setInt(5, u.getWin());
            ps.setInt(6, u.getLose());
            ps.setString(7, u.getCreatedAt() != null ? u.getCreatedAt() : now);
            ps.setString(8, now);
            ps.setString(9, u.getDeletedAt());
            ps.executeUpdate();
            return id;
        }
    }

    // username 未指定時のデフォルト（"user" + 連番）を生成
    private static String generateDefaultUsername(Connection c) throws SQLException {
        String sql = "SELECT username FROM user_stats WHERE username LIKE 'user%'";
        int max = 0;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (name == null) continue;
                if (!name.startsWith("user")) continue;
                String suffix = name.substring(4); // after 'user'
                if (suffix.isEmpty()) continue;
                boolean digits = true;
                for (int i = 0; i < suffix.length(); i++) {
                    if (!Character.isDigit(suffix.charAt(i))) { digits = false; break; }
                }
                if (!digits) continue;
                try {
                    int n = Integer.parseInt(suffix);
                    if (n > max) max = n;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String candidate = "user" + (max + 1);
        if (candidate.length() > 10) {
            throw new SQLException("generated default username exceeds 10 chars: " + candidate);
        }
        return candidate;
    }

    // UUID v4 文字列を生成
    private static String uuidV4() {
        // JavaのUUID#randomUUIDは RFC 4122 の Version 4 を生成
        return UUID.randomUUID().toString();
    }

    // IDで user_stats レコードを取得（deleted_at が NULL のもののみ）
    public Optional<UserStats> findById(String id) throws SQLException {
        String sql = "SELECT id, username, rate, total, win, lose, created_at, edited_at, deleted_at FROM user_stats WHERE id = ? AND deleted_at IS NULL";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        }
        return Optional.empty();
    }

    // 全 user_stats レコードを取得（deleted_at が NULL のもののみ）
    public List<UserStats> listAll() throws SQLException {
        String sql = "SELECT id, username, rate, total, win, lose, created_at, edited_at, deleted_at FROM user_stats WHERE deleted_at IS NULL ORDER BY id";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<UserStats> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    // username から id を取得（論理削除されていないもの）。
    public Optional<String> getIdByUsername(String username) throws SQLException {
        String sql = "SELECT id FROM user_stats WHERE username = ? AND deleted_at IS NULL ORDER BY created_at DESC";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(rs.getString(1));
                return Optional.empty();
            }
        }
    }

    // username を受け取り、存在すればその UserStats を返す。
    // 存在しなければデフォルト値で新規作成して返す。
    // デフォルト: rate/total/win/lose は 0、created_at/edited_at は現在時刻、deleted_at は NULL。
    public UserStats getOrCreateByUsername(String username) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);

            String uname = (username != null && !username.isBlank())
                    ? username
                    : generateDefaultUsername(c);
            validateUsername(uname);

            // 既存取得（未削除）
            String sel = "SELECT id, username, rate, total, win, lose, created_at, edited_at, deleted_at " +
                         "FROM user_stats WHERE username = ? AND deleted_at IS NULL";
            try (PreparedStatement ps = c.prepareStatement(sel)) {
                ps.setString(1, uname);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        UserStats found = map(rs);
                        c.commit();
                        return found;
                    }
                }
            }

            // 削除済みが存在するなら復活させて返す
            String selDel = "SELECT id FROM user_stats WHERE username = ? AND deleted_at IS NOT NULL";
            try (PreparedStatement ps = c.prepareStatement(selDel)) {
                ps.setString(1, uname);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String reviveId = rs.getString(1);
                        String upd = "UPDATE user_stats SET deleted_at = NULL, edited_at = ? WHERE id = ?";
                        try (PreparedStatement ups = c.prepareStatement(upd)) {
                            ups.setString(1, nowIso());
                            ups.setString(2, reviveId);
                            ups.executeUpdate();
                        }
                        // 復活後を取得して返す
                        try (PreparedStatement ps2 = c.prepareStatement(sel)) {
                            ps2.setString(1, uname);
                            try (ResultSet rs2 = ps2.executeQuery()) {
                                if (rs2.next()) {
                                    UserStats revived = map(rs2);
                                    c.commit();
                                    return revived;
                                }
                            }
                        }
                    }
                }
            }

            // なければ作成
            String now = nowIso();
            String id = uuidV4();
            String ins = "INSERT INTO user_stats (id, username, rate, total, win, lose, created_at, edited_at, deleted_at) " +
                         "VALUES (?,?,?,?,?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(ins)) {
                ps.setString(1, id);
                ps.setString(2, uname);
                ps.setInt(3, 1000);
                ps.setInt(4, 0);
                ps.setInt(5, 0);
                ps.setInt(6, 0);
                ps.setString(7, now);
                ps.setString(8, now);
                ps.setString(9, null);
                ps.executeUpdate();
            } catch (SQLException e) {
                // UNIQUE制約競合（同時作成 or 削除済みが存在）
                String msg = e.getMessage();
                if (msg != null && msg.toLowerCase().contains("unique")) {
                    // 1) 未削除が出来上がっていればそれを返す
                    try (PreparedStatement ps = c.prepareStatement(sel)) {
                        ps.setString(1, uname);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                UserStats found = map(rs);
                                c.commit();
                                return found;
                            }
                        }
                    }
                    // 2) それでも無ければ、削除済みを復活させて返す
                    try (PreparedStatement ps = c.prepareStatement(selDel)) {
                        ps.setString(1, uname);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                String reviveId = rs.getString(1);
                                String upd = "UPDATE user_stats SET deleted_at = NULL, edited_at = ? WHERE id = ?";
                                try (PreparedStatement ups = c.prepareStatement(upd)) {
                                    ups.setString(1, nowIso());
                                    ups.setString(2, reviveId);
                                    ups.executeUpdate();
                                }
                                try (PreparedStatement ps2 = c.prepareStatement(sel)) {
                                    ps2.setString(1, uname);
                                    try (ResultSet rs2 = ps2.executeQuery()) {
                                        if (rs2.next()) {
                                            UserStats revived = map(rs2);
                                            c.commit();
                                            return revived;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                c.rollback();
                throw e;
            }

            // 作成した行を返す（確定値）
            try (PreparedStatement ps = c.prepareStatement(sel)) {
                ps.setString(1, uname);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        UserStats created = map(rs);
                        c.commit();
                        return created;
                    }
                }
            }

            // ここに来ることはない想定だが安全のため
            c.commit();
            return UserStats.builder()
                    .id(id)
                    .username(uname)
                    .rate(0)
                    .total(0)
                    .win(0)
                    .lose(0)
                    .createdAt(now)
                    .editedAt(now)
                    .deletedAt(null)
                    .build();
        }
    }

    // usernameからデータベースを更新（存在すれば更新、なければ挿入）
    public void upsertByUsername(UserStats u) throws SQLException {
        validateUsername(u.getUsername());
        // username で存在確認して更新 or 挿入
        String select = "SELECT id FROM user_stats WHERE username = ? AND deleted_at IS NULL";
        String selectDeleted = "SELECT id FROM user_stats WHERE username = ? AND deleted_at IS NOT NULL";
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            String existingId = null;
            try (PreparedStatement ps = c.prepareStatement(select)) {
                ps.setString(1, u.getUsername());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) existingId = rs.getString(1);
                }
            }
            String now = nowIso();
            if (existingId == null) {
                // 削除済みがあれば復活して上書き更新
                String deletedId = null;
                try (PreparedStatement ps = c.prepareStatement(selectDeleted)) {
                    ps.setString(1, u.getUsername());
                    try (ResultSet rs = ps.executeQuery()) { if (rs.next()) deletedId = rs.getString(1); }
                }
                if (deletedId != null) {
                    // 復活のみ（既存値は保持）
                    String revive = "UPDATE user_stats SET deleted_at = NULL, edited_at = ? WHERE id = ?";
                    try (PreparedStatement ps = c.prepareStatement(revive)) {
                        ps.setString(1, now);
                        ps.setString(2, deletedId);
                        ps.executeUpdate();
                    }
                } else {
                    // 新規作成
                    String ins = "INSERT INTO user_stats (id, username, rate, total, win, lose, created_at, edited_at, deleted_at) VALUES (?,?,?,?,?,?,?,?,?)";
                    try (PreparedStatement ps = c.prepareStatement(ins)) {
                        String id = (u.getId() != null && !u.getId().isBlank()) ? u.getId() : uuidV4();
                        String username = (u.getUsername() != null && !u.getUsername().isBlank())
                                ? u.getUsername()
                                : generateDefaultUsername(c);
                        validateUsername(username);
                        ps.setString(1, id);
                        ps.setString(2, username);
                        ps.setInt(3, u.getRate());
                        ps.setInt(4, u.getTotal());
                        ps.setInt(5, u.getWin());
                        ps.setInt(6, u.getLose());
                        ps.setString(7, u.getCreatedAt() != null ? u.getCreatedAt() : now);
                        ps.setString(8, u.getEditedAt());
                        ps.setString(9, u.getDeletedAt());
                        ps.executeUpdate();
                    }
                }
            } else {
                String upd = "UPDATE user_stats SET rate=?, total=?, win=?, lose=?, edited_at=? WHERE id=?";
                try (PreparedStatement ps = c.prepareStatement(upd)) {
                    ps.setInt(1, u.getRate());
                    ps.setInt(2, u.getTotal());
                    ps.setInt(3, u.getWin());
                    ps.setInt(4, u.getLose());
                    ps.setString(5, now);
                    ps.setString(6, existingId);
                    ps.executeUpdate();
                }
            }
            c.commit();
        }
    }

    // 論理削除（deleted_at に現在時刻をセット）
    public void softDelete(String id) throws SQLException {
        String sql = "UPDATE user_stats SET deleted_at = ? WHERE id = ? AND deleted_at IS NULL";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nowIso());
            ps.setString(2, id);
            ps.executeUpdate();
        }
    }

    /**
     * username で指定したユーザーの特定フィールドを部分更新する。
     * null の場合はそのフィールドを更新しない。
     * @param username 更新対象のユーザー名
     * @param rate 新しいレート（null の場合は更新しない）
     * @param total 新しい総対戦数（null の場合は更新しない）
     * @param win 新しい勝利数（null の場合は更新しない）
     * @param lose 新しい敗北数（null の場合は更新しない）
     * @return 更新された行数（0の場合は対象ユーザーが存在しない）
     */
    public int updateByUsername(String username, Integer rate, Integer total, Integer win, Integer lose) throws SQLException {
        validateUsername(username);
        
        // 更新するフィールドを動的に構築
        List<String> setClauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        
        if (rate != null) {
            setClauses.add("rate = ?");
            params.add(rate);
        }
        if (total != null) {
            setClauses.add("total = ?");
            params.add(total);
        }
        if (win != null) {
            setClauses.add("win = ?");
            params.add(win);
        }
        if (lose != null) {
            setClauses.add("lose = ?");
            params.add(lose);
        }
        
        if (setClauses.isEmpty()) {
            return 0; // 更新するフィールドがない
        }
        
        // edited_at は常に更新
        setClauses.add("edited_at = ?");
        params.add(nowIso());
        
        String sql = "UPDATE user_stats SET " + String.join(", ", setClauses) + 
                     " WHERE username = ? AND deleted_at IS NULL";
        params.add(username);
        
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return ps.executeUpdate();
        }
    }

    // ResultSet から UserStats オブジェクトにマッピング
    private static UserStats map(ResultSet rs) throws SQLException {
        UserStats u = new UserStats();
        u.setId(rs.getString("id"));
        u.setUsername(rs.getString("username"));
        u.setRate(rs.getInt("rate"));
        u.setTotal(rs.getInt("total"));
        u.setWin(rs.getInt("win"));
        u.setLose(rs.getInt("lose"));
        u.setCreatedAt(rs.getString("created_at"));
        u.setEditedAt(rs.getString("edited_at"));
        u.setDeletedAt(rs.getString("deleted_at"));
        return u;
    }

    private static void validateUsername(String username) {
        if (username == null) return;
        if (username.length() > 10) {
            throw new IllegalArgumentException("username length must be <= 10: '" + username + "'");
        }
    }
}
