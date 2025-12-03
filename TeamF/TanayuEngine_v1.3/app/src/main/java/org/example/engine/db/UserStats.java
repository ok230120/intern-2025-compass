package org.example.engine.db;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * user_stats テーブルの行モデル。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStats {
    private String id;          // TEXT PRIMARY KEY (UUID 文字列)
    private String username;    // TEXT NOT NULL
    private int rate;           // INTEGER
    private int total;          // INTEGER
    private int win;            // INTEGER
    private int lose;           // INTEGER
    private String createdAt;   // ISO-8601文字列 (TEXT)
    private String editedAt;    // ISO-8601文字列 (TEXT)
    private String deletedAt;   // ISO-8601文字列 (TEXT)
}
