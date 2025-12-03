package org.example.engine.core.ui;

import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import org.example.engine.core.Component;
import org.example.engine.core.GameObject;
import org.example.engine.core.Renderer;
import org.example.engine.assets.AssetStore;

/**
 * フォントファイル（AssetStore 経由）で描画する中心ピボットのテキストボックス。
 * - 親の Transform(Position/Scale) の影響を受ける（回転は未対応）
 * - AssetStore にロード済みのフォントキーで描画
 * - 折り返し、水平/垂直アライメント、行間、デバッグ枠線
 *
 * 必要な事前準備：
 *   AssetStore.I().loadFontFromResource("noto", "/fonts/NotoSansJP-Regular.ttf");
 *   // 太字や斜体を別ファイルで入れる場合は別 key で load（推奨）
 */
public class UITextBoxFont extends Component {

    // ====== レイアウト（中心ピボット） ======
    private double localCX = 0.0;
    private double localCY = 0.0;
    private double width   = 300.0;
    private double height  = 120.0;

    public enum HAlign { LEFT, CENTER, RIGHT }
    public enum VAlign { TOP, MIDDLE, BOTTOM }

    private HAlign hAlign = HAlign.LEFT;
    private VAlign vAlign = VAlign.TOP;

    // ====== テキスト表示 ======
    private String text = "";
    private String fontKey = null;       // AssetStore上のフォントキー（必須）
    private double fontSize = 24.0;      // 論理サイズ（スケール前）
    // private FontWeight fontWeight = FontWeight.NORMAL;
    // private FontPosture fontPosture = FontPosture.REGULAR;
    private Color color = Color.WHITE;
    private double lineSpacing = 4.0;

    // キャッシュ
    private Font cachedFont;
    private double cachedActualSize = -1;
    private String cachedFontKey;

    // デバッグ枠線
    private boolean debugDraw = false;

    // ========= Fluent setters =========
    public UITextBoxFont setLocalCenter(double cx, double cy) { this.localCX = cx; this.localCY = cy; return this; }
    public UITextBoxFont setSize(double w, double h) { this.width = w; this.height = h; return this; }
    public UITextBoxFont setText(String t) { this.text = (t != null) ? t : ""; return this; }
    public UITextBoxFont setColor(Color c) { this.color = c; return this; }
    public UITextBoxFont setRGBA(double r, double g, double b, double a) {
        this.color = new Color(clamp01(r), clamp01(g), clamp01(b), clamp01(a)); return this;
    }
    /** AssetStore のフォントキーで指定 */
    public UITextBoxFont setFontByKey(String key, double size) {
        this.fontKey = key; this.fontSize = size; invalidateFont(); return this;
    }
    public UITextBoxFont setFontByKey(String key, double size, FontWeight weight, FontPosture posture) {
        this.fontKey = key; this.fontSize = size; // this.fontWeight = weight; this.fontPosture = posture;
        invalidateFont(); return this;
    }
    public UITextBoxFont setAlign(HAlign h, VAlign v) { this.hAlign = h; this.vAlign = v; return this; }
    public UITextBoxFont setLineSpacing(double px) { this.lineSpacing = px; return this; }
    public UITextBoxFont setDebugDraw(boolean v) { this.debugDraw = v; return this; }

    /** 左上原点指定→中心ピボットに変換 */
    public UITextBoxFont setByTopLeft(double left, double top, double w, double h) {
        this.width = w; this.height = h;
        this.localCX = left + w * 0.5;
        this.localCY = top  + h * 0.5;
        return this;
    }

    @Override
    public void onDraw(Renderer r) {
        if (fontKey == null) return;

        WorldRect wr = computeWorldRect(parent);

        // フォントサイズは Yスケールに追従（非等方の歪み回避）
        double actualFontSize = Math.max(1.0, fontSize * wr.sy);
        ensureFont(fontKey, actualFontSize);

        // 折り返し
        double usableWidth = Math.max(0.0, width * wr.sx);
        var lines = wrapText(text, cachedFont, usableWidth);

        // 行送りと総高さ
        double lineHeight = getLineHeight(cachedFont);
        double totalHeight = lines.isEmpty() ? 0.0
            : (lines.size() * lineHeight + (lines.size() - 1) * lineSpacing * wr.sy);

        // ボックス左上
        double boxLeft = wr.cx - (width * wr.sx) * 0.5;
        double boxTop  = wr.cy - (height * wr.sy) * 0.5;

        // 垂直位置
        double y;
        switch (vAlign) {
            case TOP:    y = boxTop + 0; break;
            case MIDDLE: y = boxTop + (height * wr.sy - totalHeight) * 0.5; break;
            case BOTTOM: y = boxTop + (height * wr.sy - totalHeight); break;
            default:     y = boxTop;
        }

        // 各行描画
        for (String line : lines) {
            double lineW = measureWidth(line, cachedFont);
            double x;
            switch (hAlign) {
                case LEFT:   x = boxLeft; break;
                case CENTER: x = boxLeft + (usableWidth - lineW) * 0.5; break;
                case RIGHT:  x = boxLeft + (usableWidth - lineW); break;
                default:     x = boxLeft;
            }
            r.fillText(line, x, y, color, cachedFont);
            y += lineHeight + lineSpacing * wr.sy;
        }

        if (debugDraw) {
            r.strokeRect(boxLeft, boxTop, width * wr.sx, height * wr.sy, Color.LIME, 1.0);
        }
    }

    // ========= 内部：ワールド座標系 =========
    private static final class WorldRect {
        final double cx, cy, sx, sy;
        WorldRect(double cx, double cy, double sx, double sy) { this.cx = cx; this.cy = cy; this.sx = sx; this.sy = sy; }
    }
    private WorldRect computeWorldRect(GameObject go) {
        double wx = 0.0, wy = 0.0, sx = 1.0, sy = 1.0;
        GameObject cur = go;

        var t = cur.transform();
        wx += t.position.x;
        wy += t.position.y;
        sx *= t.scale.x;
        sy *= t.scale.y;

        double cx = wx + localCX * sx;
        double cy = wy + localCY * sy;
        return new WorldRect(cx, cy, sx, sy);
    }

    // ========= テキスト計測/折り返し =========
    private void ensureFont(String key, double actualSize) {
    if (cachedFont == null || Math.abs(actualSize - cachedActualSize) > 0.25
        || cachedFontKey == null || !cachedFontKey.equals(key)) {
        cachedFont = AssetStore.I().getFontExact(key, actualSize);
        cachedActualSize = actualSize;
        cachedFontKey = key;
    }
}
    private void invalidateFont() { cachedFont = null; cachedActualSize = -1; cachedFontKey = null; }

    private static double getLineHeight(Font f) {
        Text t = new Text("Ay");
        t.setFont(f);
        return t.getLayoutBounds().getHeight();
    }
    private static double measureWidth(String s, Font f) {
        if (s == null || s.isEmpty()) return 0.0;
        Text t = new Text(s);
        t.setFont(f);
        return t.getLayoutBounds().getWidth();
    }
    private static java.util.List<String> wrapText(String src, Font font, double maxWidth) {
        var lines = new java.util.ArrayList<String>();
        if (src == null || src.isEmpty() || maxWidth <= 0) {
            if (src != null && !src.isEmpty()) lines.add(src);
            return lines;
        }
        String[] paras = src.split("\\R", -1);
        for (String para : paras) wrapParagraph(para, font, maxWidth, lines);
        return lines;
    }
    private static void wrapParagraph(String para, Font font, double maxWidth, java.util.List<String> out) {
        if (para.isEmpty()) { out.add(""); return; }
        boolean hasSpace = para.indexOf(' ') >= 0;
        if (hasSpace) {
            String[] tokens = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String tok : tokens) {
                String candidate = (line.length() == 0) ? tok : line + " " + tok;
                if (measureWidth(candidate, font) <= maxWidth) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                    if (measureWidth(tok, font) <= maxWidth) {
                        line.append(tok);
                    } else {
                        // 長い単語は文字単位で折る
                        for (int i = 0; i < tok.length();) {
                            int cp = tok.codePointAt(i);
                            String next = (line.length() == 0) ? new String(Character.toChars(cp))
                                                               : line + new String(Character.toChars(cp));
                            if (measureWidth(next, font) <= maxWidth) {
                                line.setLength(0);
                                line.append(next);
                            } else {
                                if (line.length() > 0) out.add(line.toString());
                                line.setLength(0);
                                line.appendCodePoint(cp);
                            }
                            i += Character.charCount(cp);
                        }
                    }
                }
            }
            out.add(line.toString());
        } else {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < para.length();) {
                int cp = para.codePointAt(i);
                String next = (line.length() == 0) ? new String(Character.toChars(cp))
                                                   : line + new String(Character.toChars(cp));
                if (measureWidth(next, font) <= maxWidth) {
                    line.setLength(0);
                    line.append(next);
                } else {
                    out.add(line.toString());
                    line.setLength(0);
                    line.appendCodePoint(cp);
                }
                i += Character.charCount(cp);
            }
            out.add(line.toString());
        }
    }

    private static double clamp01(double v) { return Math.max(0.0, Math.min(1.0, v)); }
}
