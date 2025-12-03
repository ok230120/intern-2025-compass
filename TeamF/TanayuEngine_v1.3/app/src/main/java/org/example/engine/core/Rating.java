package org.example.engine.core;

/**
 * Elo レーティング計算ユーティリティ。
 *
 * 公式:
 *   Rn = Ro + K * (S - E)
 *   E  = 1 / (1 + 10^((Rp - Ro) / 400))
 *
 * 用語:
 *   Ro: 自分の現在レート
 *   Rp: 相手のレート
 *   S : 実スコア (勝ち=1, 引き分け=0.5, 負け=0)
 *   K : 変動係数 (標準は 16 など)
 *   Rn: 変動後レート
 */
public final class Rating {
    private Rating() {}

    /** 期待勝率 E を計算 (double)。 */
    public static double expectedScore(int ro, int rp) {
        double exponent = (rp - ro) / 400.0;
        return 1.0 / (1.0 + Math.pow(10.0, exponent));
    }

    /**
     * 変動後レート Rn を計算 (double)。
     * 丸めは行わず実数のまま返します。
     */
    public static double newRating(double ro, double rp, double s, double k) {
        double e = expectedScore((int) Math.round(ro), (int) Math.round(rp));
        return ro + k * (s - e);
    }

    /**
     * 変動後レート Rn を計算して四捨五入した int を返す（標準K=16）。
     */
    public static int newRatingInt(int ro, int rp, double s) {
        return newRatingInt(ro, rp, s, 16.0);
    }

    /**
     * 変動後レート Rn を計算して四捨五入した int を返す（K 指定）。
     */
    public static int newRatingInt(int ro, int rp, double s, double k) {
        double rn = newRating(ro, rp, s, k);
        return (int) Math.round(rn);
    }
}
