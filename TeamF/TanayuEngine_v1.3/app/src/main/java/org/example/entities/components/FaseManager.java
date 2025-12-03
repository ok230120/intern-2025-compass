package org.example.entities.components;

import org.example.engine.core.Component;

/**
 * ゲームの各フェーズ（トラップ設置、バトルなど）を管理する基底クラス。
 * TrapFaseManager や BattleFaseManager はこのクラスを継承する。
 */
public class FaseManager extends Component {

    /** 現在のターンプレイヤー (0: なし, 1: プレイヤーO, -1: プレイヤーX) */
    protected int player = 0;
    /** (未使用) ターンごとの残り時間（秒） - 将来的にサブクラスで利用される可能性あり */
    protected float remainTime;
    /** ゲーム全体の進行を管理する GameManager への参照 */
    protected GameManager gameManager;

    /**
     * ☆☆☆ここで現在のターンを取得
     *（0:マルのターン, -1:バツのターン）
     * 現在のターンプレイヤーを取得する。
     * @return 現在のプレイヤー (0, 1, or -1)
     */
    public int getNowPlayer(){return player;}

    /**
     *  残り時間を取得する。
     * @return 残り時間（秒）
     */
    public float getRemainTime(){return remainTime;}

    /**
     * GameManager への参照を設定する。GameManager から呼び出される。
     * @param gm GameManager のインスタンス
     */
    public void setGameManager(GameManager gm){gameManager = gm;}

    /**
     * ターンを交代する処理（サブクラスで実装される）。
     * この基底クラスでは具体的な処理は定義しない。
     */
    public void changeTurn(){}

    /**
     * Field オブジェクトからクリックイベントを受け取るためのメソッド。
     * どのマスがクリックされたかをサブクラスに通知する。
     * 中身は TrapFaseManager / BattleFaseManager がそれぞれ実装する。
     * @param col クリックされた列 (0-2)
     * @param row クリックされた行 (0-2)
     */
    public void onFieldClick(int col, int row) {}
}