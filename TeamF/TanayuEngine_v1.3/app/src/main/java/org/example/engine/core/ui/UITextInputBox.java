package org.example.engine.core.ui;

import javafx.scene.paint.Color;
import org.example.engine.core.Component;
import org.example.engine.input.Input;

/**
 * キーボード文字入力を受け、最大10文字のバッファに保持して表示するコンポーネント。
 * - IME確定済みの文字（漢字/かな/カナ/英字）を取り込み
 * - Backspace対応（KEY_TYPEDでは "\b" が届く）
 * - 10文字制限（Unicodeコードポイント数でカウント）
 * - 表示は同じGameObject上の UITextBoxFont を自動検出（無ければ自動追加）
 */
public class UITextInputBox extends Component {

    private int maxChars = 10;
    private final StringBuilder buffer = new StringBuilder();

    private UITextBoxFont display; // 既存があればそれを使う。無ければ自動追加。

    // オプション表示設定（自動追加する場合に使う）
    private String fontKey = null;    // AssetStoreのフォントキー（例 "noto_regular"）
    private double fontSize = 24;
    private Color  color = Color.WHITE;
    private double width = 360, height = 48; // ボックスサイズ（折返し不要なら高さは小さめ）

    public UITextInputBox setMaxChars(int n) { this.maxChars = Math.max(1, n); trimToLimit(); return this; }
    public UITextInputBox setFontKey(String key, double size) { this.fontKey = key; this.fontSize = size; return this; }
    public UITextInputBox setColor(Color c) { this.color = c; return this; }
    public UITextInputBox setBoxSize(double w, double h) { this.width = w; this.height = h; return this; }

    public String getText() { return buffer.toString(); }
    public void setText(String s) { buffer.setLength(0); if (s != null) appendFiltered(s); updateDisplay(); }
    public void clear() { buffer.setLength(0); updateDisplay(); }

    @Override
    public void onStart() {
        // 同居の UITextBoxFont を探す。無ければ作る。
        display = parent.getComponent(UITextBoxFont.class);
        if (display == null) {
            display = new UITextBoxFont()
                    .setLocalCenter(0, 0)
                    .setSize(width, height)
                    .setAlign(UITextBoxFont.HAlign.LEFT, UITextBoxFont.VAlign.MIDDLE)
                    .setColor(color);
            if (fontKey != null) display.setFontByKey(fontKey, fontSize);
            parent.addComponent(display);
        }
        updateDisplay();
    }

    @Override
    public void onUpdate(double dt) {
        String typed = Input.drainTypedText();
        if (typed == null || typed.isEmpty()) return;

        // KEY_TYPEDでBackspaceは "\b" になる。複数文字（ペースト等）もあり得る。
        for (int i = 0; i < typed.length();) {
            int cp = typed.codePointAt(i);
            if (cp == '\b') { // Backspace
                deleteLastCodePoint();
            } else if (isAllowed(cp)) {
                if (codePointCount(buffer) < maxChars) {
                    buffer.appendCodePoint(cp);
                }
            } // Enter/Tab等はinstall側で弾いている
            i += Character.charCount(cp);
        }

        updateDisplay();
    }

    // ---- 表示更新 ----
    private void updateDisplay() {
        if (display != null) display.setText(buffer.toString());
    }

    // ---- 制限/フィルタ ----
    private void appendFiltered(String s) {
        for (int i = 0; i < s.length();) {
            int cp = s.codePointAt(i);
            if (isAllowed(cp)) {
                if (codePointCount(buffer) < maxChars) buffer.appendCodePoint(cp);
                else break;
            }
            i += Character.charCount(cp);
        }
    }

    private boolean isAllowed(int cp) {
        // 漢字（Han）・ひらがな・カタカナ・アルファベットのみ許可
        Character.UnicodeScript script = Character.UnicodeScript.of(cp);
        if (script == Character.UnicodeScript.HAN) return true;
        if (script == Character.UnicodeScript.HIRAGANA) return true;
        if (script == Character.UnicodeScript.KATAKANA) return true;

        // アルファベット（Unicode的にAlphabetic特性）
        if (Character.isAlphabetic(cp)) return true;

        // 全角長音記号・中黒など、よく使う記号を少し許可（必要なら拡張）
        switch (cp) {
            case 0x30FC: // ー（長音）
            case 0x30FB: // ・
            case 0x0020: // space
                return true;
        }
        return false;
    }

    private void deleteLastCodePoint() {
        if (buffer.length() == 0) return;
        int lastIndex = buffer.offsetByCodePoints(buffer.length(), -1);
        buffer.delete(lastIndex, buffer.length());
    }

    private static int codePointCount(CharSequence cs) {
        return Character.codePointCount(cs, 0, cs.length());
    }

    private void trimToLimit() {
        while (codePointCount(buffer) > maxChars) deleteLastCodePoint();
    }
}
