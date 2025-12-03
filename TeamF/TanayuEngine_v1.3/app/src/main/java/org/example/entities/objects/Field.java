package org.example.entities.objects;

import org.example.engine.assets.AssetStore;
import org.example.engine.assets.Lifetime;
import org.example.engine.core.GameObject;
import org.example.engine.core.SpriteRenderer;
import org.example.engine.core.transform.Position;
import org.example.engine.core.transform.Scale;
import org.example.engine.core.transform.Transform;
import org.example.engine.scene.SceneManager;
import org.example.entities.components.FaseManager;
import org.example.entities.components.GameManager;
import org.example.engine.core.ui.UIButton;

public class Field extends GameObject{
    private final String fieldPath = "game_Tile.png";
    private final int size = 3;
    
    // 対戦ピース用の配列 (★変更なし)
    private Piece[][] pieces = new Piece[3][3]; 
    
    // ★追加: トラップピース専用の配列
    private TrapPiece[][] trapPieces = new TrapPiece[3][3]; 
    
    private final float tileX = 170;
    private final float tileY = 170;
    private final float tileSize = 170;
    private GameManagerObject gameManager;

    public Field(){
        // ... (省略) ...
        var t = addComponent(new Transform());
        t.scale = new Scale(1, 1);
        t.position = new Position(-280, 0);
        AssetStore store = AssetStore.I();
        var image = store.loadImage(fieldPath, Lifetime.SCENE, SceneManager.I().current().getId());
        addComponent(new SpriteRenderer()).setImage(image);
        setButton();
        gameManager = SceneManager.I().current().getFirstClassObject(GameManagerObject.class);
    }

    private void setButton(){
        for(int w = 0; w < size; w++){
            for(int h = 0; h < size; h++){
                var b = addComponent(new UIButton((w - 1) * tileX, (h - 1) * tileY, tileSize, tileSize));
                b.setDebugDraw(false); 
                var c = w; var r = h;
                b.setOnClick(()->fieldClick(c, r));
            }
        }
    }

    private void fieldClick(int colum, int row){
        var gm = gameManager.getComponent(GameManager.class);
        FaseManager fm = gm.getFaseManager().getComponent(FaseManager.class);

        fm.onFieldClick(colum, row);
    }

    /**
     * 【対戦フェーズ用】ピース設置：既にピースがあれば設置を拒否する
     */
    public void setPiece(int player, int colum, int row){
        if(pieces[colum][row] != null) {
            System.out.println("Field: そのマスには既にピースが置かれています");
            return; 
        }
        
        placePieceInternal(player, colum, row, Piece.class);
    }
    
    /**
     * 【トラップフェーズ用】トラップ設置：上書き・重ね置きを許可する
     */
    public TrapPiece setTrapPiece(int player, int colum, int row) {
        // 既存のトラップピースがあれば削除（アイコンの見た目を切り替えるため）
        if (trapPieces[colum][row] != null) {
            trapPieces[colum][row].active = false; 
            trapPieces[colum][row] = null;
        }
        
        // 新しいトラップピースを設置
        return placePieceInternal(player, colum, row, TrapPiece.class);
    }
    
    /**
     * Piece/TrapPieceの生成と配列への格納を行う内部共通ロジック
     */
    private <T extends GameObject> T placePieceInternal(int player, int colum, int row, Class<T> type) {
        
        GameObject piece = null;
        
        if (type == Piece.class) {
            Piece newPiece = new Piece(player); 
            piece = SceneManager.I().current().add(newPiece); 
            pieces[colum][row] = newPiece; 
        } else if (type == TrapPiece.class) {
            TrapPiece newPiece = new TrapPiece(player); 
            piece = SceneManager.I().current().add(newPiece); 
            trapPieces[colum][row] = newPiece; // ★配列に格納
        } else {
            return null; 
        }
        
        if (piece == null) return null;

        // 座標を設定
        var x = this.transform().position.x + (colum - 1) * tileX;
        var y = this.transform().position.y + (row - 1)* tileY;
        piece.transform().position = new Position(x, y);
        // HACK:トラップのスプライトずれのための処理
        if(type == TrapPiece.class)piece.transform().position = new Position(x +25, y - 17);
        
        return type.cast(piece);
    }
    
    /**
     * トラップをピース配列からも削除（キャンセル用）
     */
    public boolean removeTrapPiece(int colum, int row) {
        if (colum >= 0 && colum < size && row >= 0 && row < size && trapPieces[colum][row] != null) {
            trapPieces[colum][row].active = false;
            trapPieces[colum][row] = null;
            return true;
        }
        return false;
    }


    // トラップのビジュアルの表示/非表示を切り替えるメソッド (今回は TrapFaseManager が直接制御)
    public void setTrapVisualActive(int colum, int row, boolean active) {
        // pieces配列をチェック（トラップ用配列を使用）
        if (trapPieces[colum][row] != null) {
             trapPieces[colum][row].active = active;
        }
    }


    /**
     * 盤面をリセットする
     */
    public void clearBoardVisual() {
        for(int w = 0; w < size; w++){
            for(int h = 0; h < size; h++){
                if (pieces[w][h] != null) {
                    pieces[w][h].active = false; 
                }
                pieces[w][h] = null; 
                
                // ★追加: トラップピースのリセット
                if (trapPieces[w][h] != null) {
                    trapPieces[w][h].active = false; 
                }
                trapPieces[w][h] = null; 
            }
        }
        // 旧トラップビジュアルの配列は無視
        System.out.println("Field: 盤面とトラップビジュアルをリセットしました");
    }

    public Piece getPiece(int col, int row) {
        if (col >= 0 && col < size && row >= 0 && row < size) {
            return pieces[col][row];
        }
        return null;
    }
    
    // ★追加: TrapPieceの Getter
    public TrapPiece getTrapPiece(int col, int row) {
        if (col >= 0 && col < size && row >= 0 && row < size) {
            return trapPieces[col][row];
        }
        return null;
    }

    public Piece[][] getPiecesArray() { return pieces; }
    public TrapPiece[][] getTrapPiecesArray() { return trapPieces; }


    public int winCheck(){
        int p = 1;
        for(int c = 0; c < 2; c++){
            p *= -1;
            for (int i = 0; i < size; i++) {
                if (safePlayerEqual(i, 0, p) && safePlayerEqual(i, 1, p) && safePlayerEqual(i, 2, p)) return p;
                if (safePlayerEqual(0, i, p) && safePlayerEqual(1, i, p) && safePlayerEqual(2, i, p)) return p;
            }
            if (safePlayerEqual(0, 2, p) && safePlayerEqual(1, 1, p) && safePlayerEqual(2, 0, p)) return p;
            if (safePlayerEqual(0, 0, p) && safePlayerEqual(1, 1, p) && safePlayerEqual(2, 2, p)) return p;
        }
        return 0; 
    }

    private boolean safePlayerEqual(int colum, int row, int player){
        if(pieces[colum][row] == null) return false;
        return pieces[colum][row].getPlayer() == player;
    }
    
    public int getSize() {
        return size;
    }
}