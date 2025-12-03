package org.example.engine.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * シンプルな SQLite 接続管理クラス。
 * DB ファイルは実行ディレクトリ直下の "game.db" とします。
 */
public final class Database {
    private static final String DB_FILE = "game.db";
    private static final String JDBC_URL = "jdbc:sqlite:" + DB_FILE;

    private Database() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL);
    }

    /**
     * 初期化: DBファイルの存在確認と、マイグレーション実行。
     */
    public static void initialize() {
        try {
            // Ensure file exists (SQLite will create automatically on first connection)
            Path p = Paths.get(DB_FILE);
            if (!Files.exists(p)) {
                Files.createFile(p);
            }
        } catch (Exception ignored) {
            // If file creation fails, SQLite will still attempt to create on connection
        }

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            Migrations.apply(conn);
            conn.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }
}
