//================================================================
//タイトルシーン
//制作者：梅田颯斗
//================================================================
package org.example.scenes;

import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.scene.Scene;
import org.example.entities.objects.BG;
import org.example.entities.objects.title.Tile;
import org.example.entities.objects.title.TitleBgm;
import org.example.entities.objects.title.TitleButton;
import org.example.entities.objects.title.TitleLogo;
import org.example.entities.objects.title.TitleLogoBg;
import org.example.entities.objects.title.TitleSlaimAnm;
import org.example.entities.objects.title.TitleSlaimBAnm;
import org.example.entities.objects.title.TitleTrap;


public class TitleScene extends Scene{

    @Override
    public void onEnter(){
        /* カメラ初期化設定 */
        camera.setPosition(0, 0);

        TitleBgm bgm=add(new TitleBgm());
        bgm.play(1.0);

         /* 背景 */
        add(new BG());

        /*タイトル背景 */
        add(new TitleLogoBg());
        /*タイトルロゴ */
        add(new TitleLogo());

        /*右タイル */
        add(new Tile());
        add(new TitleTrap());
        /*左タイル */
        GameObject p = add(new Tile());
        p.transform().position = new Position(-500, +150);

        /*左トラップ */
        add(new TitleTrap());
        /* 右スライム＆左スライム*/
        add(new TitleSlaimAnm());
        add(new TitleSlaimBAnm());
        
        add(new TitleButton());
    }
}
