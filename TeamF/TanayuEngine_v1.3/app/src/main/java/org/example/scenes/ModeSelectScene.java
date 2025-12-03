//================================================================
//タイトルシーン
//制作者：梅田颯斗
//================================================================
package org.example.scenes;

import org.example.engine.core.GameObject;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.scene.Scene;
import org.example.entities.objects.BG;
import org.example.entities.objects.modeselect.CPUModeButton;
import org.example.entities.objects.modeselect.LocalIcon;
import org.example.entities.objects.modeselect.LocalModeButton;
import org.example.entities.objects.modeselect.ModeSelectBgm;
import org.example.entities.objects.modeselect.ModeSelectIcon;
import org.example.entities.objects.modeselect.OffLineModeButton;
import org.example.entities.objects.modeselect.SlaimIdleAnm;
import org.example.entities.objects.modeselect.SlaimIdleBAnm;
import org.example.entities.objects.modeselect.VsEf;
import org.example.entities.objects.modeselect.WfEf;
import org.example.entities.objects.title.TitleSlaimBAnm;


public class ModeSelectScene extends Scene{
    @Override
    public void onEnter(){
        /* カメラ初期化設定 */
        camera.setPosition(0, 0);
        ModeSelectBgm bgm=add(new ModeSelectBgm());
        bgm.play(1.0);

         /* 背景 */
        add(new BG());
        add(new ModeSelectIcon());
        add(new LocalIcon());
        /*左タイル */
        GameObject p = add(new LocalIcon());
        p.transform().position = new Position(0, -30);
        GameObject pB = add(new LocalIcon());
        pB.transform().position = new Position(+400, -30);

        add(new SlaimIdleAnm());
        
        GameObject b=add(new TitleSlaimBAnm());
        b.transform().position=new Position(-485,35);
        b.transform().scale=new Scale(0.7, 0.7);
        add(new SlaimIdleBAnm());
        add(new VsEf());

        GameObject c=add(new TitleSlaimBAnm());
        c.transform().position=new Position(+340,15);
        c.transform().scale=new Scale(0.7, 0.7);
       
        GameObject d=add(new SlaimIdleBAnm());
        d.transform().position=new Position(+460,15);
        d.transform().scale=new Scale(0.7, 0.7);

        add(new WfEf());
        GameObject e=add(new WfEf());
        e.transform().position=new Position(+460,-70);
        e.transform().scale=new Scale(0.7, 0.7);

        /* ボタン達 */
        add(new LocalModeButton());
        add(new OffLineModeButton());
        add(new CPUModeButton());
    }
}
