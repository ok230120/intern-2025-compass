// src/main/java/org/example/engine/physics/Physics.java
package org.example.engine.physics;

import java.util.*;

import org.example.engine.physics.colliders.Collider;

public final class Physics {
    private static final Physics I = new Physics();
    public static Physics I() { return I; }

    private final List<Collider> colliders = new ArrayList<>();
    // 直前フレームの接触状態（Enter/Exit検出用）
    private final Set<Long> lastContacts = new HashSet<>();

    private Physics(){}

    /* 登録・解除（Colliderが onStart で register、終了時に unregister する想定） */
    public void register(Collider c){ if (!colliders.contains(c)) colliders.add(c); }
    public void unregister(Collider c){ colliders.remove(c); }

    // レイヤーマスク: AがBと衝突するか
    private static boolean layerHit(Collider a, Collider b) {
        return ((a.mask() & (1 << b.layer())) != 0) && ((b.mask() & (1 << a.layer())) != 0);
    }

    // ペアID（順不同）: 32bit + 32bit
    private static long pairKey(Collider a, Collider b) {
        long idA = a.id(), idB = b.id();
        return (idA < idB) ? (idA << 32) | idB : (idB << 32) | idA;
    }

    public void update(double dt) {
        Set<Long> nowContacts = new HashSet<>();

        // 全対全（小規模用）: 後で空間分割に差し替え可
        int n = colliders.size();
        for (int i = 0; i < n; i++) {
            Collider a = colliders.get(i);
            if (!a.enabled()) continue;
            for (int j = i + 1; j < n; j++) {
                Collider b = colliders.get(j);
                if (!b.enabled()) continue;
                if (!layerHit(a, b)) continue;

                boolean hit = Intersections.overlap(a, b); // 下に実装
                long key = pairKey(a, b);

                if (hit) {
                    nowContacts.add(key);
                    if (!lastContacts.contains(key)) {
                        a.onCollisionEnter(b);
                        b.onCollisionEnter(a);
                    } else {
                        a.onCollisionStay(b);
                        b.onCollisionStay(a);
                    }
                    // ★ 物理解決は未実装（検出のみ）
                } else {
                    if (lastContacts.contains(key)) {
                        a.onCollisionExit(b);
                        b.onCollisionExit(a);
                    }
                }
            }
        }
        lastContacts.clear();
        lastContacts.addAll(nowContacts);
    }
}
