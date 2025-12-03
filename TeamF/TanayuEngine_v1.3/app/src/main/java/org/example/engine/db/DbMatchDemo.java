package org.example.engine.db;

/**
 * 対戦結果確定のデモCLI。
 * 使い方: :app:dbMatchDemo -Pa=<userA> -Pb=<userB> -Ps=<scoreA> [-Pk=<k>]
 *   scoreA: 1(勝ち), 0.5(引き分け), 0(負け)
 */
public class DbMatchDemo {
    public static void main(String[] args) throws Exception {
        Database.initialize();
        String a = System.getProperty("a", "playerA");
        String b = System.getProperty("b", "playerB");
        double s = Double.parseDouble(System.getProperty("s", "1.0"));
        double k = Double.parseDouble(System.getProperty("k", "16.0"));

        MatchResultService svc = new MatchResultService();
        MatchResultService.MatchUpdate mu = svc.confirm(a, b, s, k);
        System.out.printf("A(%s): %d -> %d%n", a, mu.beforeRateA, mu.afterRateA);
        System.out.printf("B(%s): %d -> %d%n", b, mu.beforeRateB, mu.afterRateB);
    }
}
