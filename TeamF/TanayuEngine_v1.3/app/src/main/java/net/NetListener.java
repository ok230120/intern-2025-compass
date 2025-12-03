package net;

/** UIやゲームシーンに通知するためのコールバック。 */
public interface NetListener {
    default void onConnected(GameNetService.Role role) {}
    default void onStart(String cells, int turn, int moveNo) {}
    default void onApply(String cells, int turn, int moveNo) {}
    default void onError(String reason) {}
    default void onDisconnected(String cause) {}
    default void onPhase(String phase, int turn, int set, int oSet, int xSet, int bo) {}
    default void onTrapApplied(Integer cell, String type, String nextPhase) {}
    default void onRollResult(String first) {}
    default void onResult(String winner, String reason, int set, int oSet, int xSet) {}
    default void onMatchEnd(String winner, int oSet, int xSet) {}
    default void onReset(int nextSet) {}
}
