package org.example.engine.assets;

import javafx.scene.image.Image;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;

import java.net.URL;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * AssetStore（統合版）
 * - Images: フライウェイト + 参照カウント + シーン寿命（GLOBAL / SCENE）
 * - SE    : AudioClip
 * - BGM   : Media
 *
 * 依存:
 *  - 画像: javafx-graphics
 *  - 音声: javafx-media
 *
 * 備考:
 *  - 画像キーは基本「ファイル名」を想定（/textures/ を自動付与）
 *    → 既にスラッシュ始まりのリソースパスならそのまま使います（後方互換）
 */
public final class AssetStore {
    private static AssetStore instance;
    public static AssetStore I() {
        return instance == null ? (instance = new AssetStore()) : instance;
    }

    private AssetStore() {}

    // ============================================================
    // 画像（フライウェイト + 参照カウント + シーン寿命）
    // ============================================================

    private static final class ImageRef {
        Image image;
        int globalRef;                                // GLOBAL の参照数
        final Map<String, Integer> sceneRefs = new HashMap<>(); // sceneId -> ref
    }

    private final Map<String, ImageRef> images = new HashMap<>();

    /** （後方互換）key はファイル名想定。/textures/ を自動付与。既に / から始まる場合はそのまま。 */
    public Image loadImage(String key, Lifetime lifetime, String sceneId) {
        if (key == null) throw new IllegalArgumentException("key is null");
        String normKey = normalizeTextureKey(key);

        ImageRef ref = images.computeIfAbsent(normKey, k -> {
            URL url = AssetStore.class.getResource(k);
            if (url == null) throw new IllegalArgumentException("Image resource not found: " + k);
            ImageRef r = new ImageRef();
            r.image = new Image(url.toExternalForm(), true); // async load
            return r;
        });

        if (lifetime == Lifetime.GLOBAL) {
            ref.globalRef++;
        } else {
            if (sceneId == null || sceneId.isEmpty()) {
                throw new IllegalArgumentException("sceneId is required for Lifetime.SCENE");
            }
            ref.sceneRefs.merge(sceneId, 1, Integer::sum);
        }
        return ref.image;
    }

    /** 画像の参照解放（key は loadImage と同様にファイル名でOK。内部で正規化） */
    public void releaseImage(String key, Lifetime lifetime, String sceneId) {
        if (key == null) return;
        String normKey = normalizeTextureKey(key);

        ImageRef ref = images.get(normKey);
        if (ref == null) return;

        if (lifetime == Lifetime.GLOBAL) {
            ref.globalRef = Math.max(0, ref.globalRef - 1);
        } else {
            if (sceneId == null || sceneId.isEmpty()) return;
            ref.sceneRefs.computeIfPresent(sceneId, (_, cnt) -> (cnt <= 1) ? null : (cnt - 1));
        }
        tryDisposeIfUnused(normKey, ref);
    }

    /** シーン終了時：そのシーンが掴んでいた SCENE 寿命の参照を全解放 */
    public void releaseScene(String sceneId) {
        if (sceneId == null) return;
        Set<String> toRemove = new HashSet<>();
        for (var e : images.entrySet()) {
            ImageRef ref = e.getValue();
            if (ref.sceneRefs.remove(sceneId) != null) {
                if (isUnused(ref)) toRemove.add(e.getKey());
            }
        }
        for (String k : toRemove) images.remove(k);
    }

    /** 必要なら直接取り出し（読み取り専用用途） */
    public Image getImage(String key) {
        String normKey = normalizeTextureKey(key);
        ImageRef ref = images.get(normKey);
        return (ref != null) ? ref.image : null;
    }

    /** 画像を全クリア（参照カウントに関係なく即時破棄） */
    public void clearImages() { images.clear(); }

    // 正規化: "/textures/xxx.png" 形式に揃える（既に "/" 始まりならそのまま）
    private static String normalizeTextureKey(String key) {
        if (key.startsWith("/")) return key;
        return "/textures/" + key;
    }

    private void tryDisposeIfUnused(String normKey, ImageRef ref) {
        if (isUnused(ref)) images.remove(normKey);
    }
    private boolean isUnused(ImageRef ref) {
        return ref.globalRef <= 0 && ref.sceneRefs.isEmpty();
    }

    // ============================================================
    // 効果音（AudioClip）
    // ============================================================
    private final Map<String, AudioClip> audioClips = new HashMap<>();

    /** クラスパス（resources）から SE をロード。例: "/sfx/ui_click.wav" */
    public AssetStore loadAudioClipFromResource(String key, String resourcePath) {
        if (key == null || resourcePath == null) throw new IllegalArgumentException("key/resourcePath is null");
        audioClips.computeIfAbsent(key, _ -> {
            URL url = AssetStore.class.getResource(resourcePath);
            if (url == null) throw new IllegalArgumentException("Audio resource not found: " + resourcePath);
            return new AudioClip(url.toExternalForm());
        });
        return this;
    }

    /** URL から SE をロード */
    public AssetStore loadAudioClipFromUrl(String key, URL url) {
        if (key == null || url == null) throw new IllegalArgumentException("key/url is null");
        audioClips.computeIfAbsent(key, _ -> new AudioClip(url.toExternalForm()));
        return this;
    }

    /** 既存 AudioClip を登録（テスト等） */
    public AssetStore putAudioClip(String key, AudioClip clip) {
        if (key == null || clip == null) throw new IllegalArgumentException("key/clip is null");
        audioClips.put(key, clip);
        return this;
    }

    public AudioClip getAudioClip(String key) { return audioClips.get(key); }
    public boolean hasAudioClip(String key) { return audioClips.containsKey(key); }
    public void unloadAudioClip(String key) { audioClips.remove(key); }
    public void clearAudio() { audioClips.clear(); }

    // ============================================================
    // BGM（Media）
    // ============================================================
    private final Map<String, Media> medias = new HashMap<>();

    /** クラスパス（resources）から BGM をロード。例: "/bgm/main_theme.mp3" */
    public AssetStore loadMediaFromResource(String key, String resourcePath) {
        if (key == null || resourcePath == null) throw new IllegalArgumentException("key/resourcePath is null");
        medias.computeIfAbsent(key, _ -> {
            URL url = AssetStore.class.getResource(resourcePath);
            if (url == null) throw new IllegalArgumentException("Media resource not found: " + resourcePath);
            return new Media(url.toExternalForm());
        });
        return this;
    }

    /** URL から BGM(Media) をロード */
    public AssetStore loadMediaFromUrl(String key, URL url) {
        if (key == null || url == null) throw new IllegalArgumentException("key/url is null");
        medias.computeIfAbsent(key, _ -> new Media(url.toExternalForm()));
        return this;
    }

    /** 既存 Media を登録（テスト等） */
    public AssetStore putMedia(String key, Media media) {
        if (key == null || media == null) throw new IllegalArgumentException("key/media is null");
        medias.put(key, media);
        return this;
    }

    public Media getMedia(String key) { return medias.get(key); }
    public boolean hasMedia(String key) { return medias.containsKey(key); }
    public void unloadMedia(String key) { medias.remove(key); }
    public void clearMedia() { medias.clear(); }


    // ============================================================
    // Font
    // ============================================================
    private static final class FontEntry {
        String url;        // リソースURL（toExternalForm）
        String family;     // 例: "Noto Sans CJK JP"
        //String faceName;   // 例: "Noto Sans CJK JP Regular"
    }

    private final Map<String, FontEntry> fonts = new HashMap<>();

    // フォント読み込み（resources から）
    public AssetStore loadFontFromResource(String key, String resourcePath) {
        if (key == null || resourcePath == null) throw new IllegalArgumentException("key/resourcePath is null");
        if (fonts.containsKey(key)) return this;
        var url = AssetStore.class.getResource(resourcePath);
        if (url == null) throw new IllegalArgumentException("Font resource not found: " + resourcePath);

        // 一度ロードして family / face 名を取得
        Font f = Font.loadFont(url.toExternalForm(), 12);
        if (f == null) throw new IllegalStateException("Font.loadFont failed: " + resourcePath);

        FontEntry fe = new FontEntry();
        fe.url = url.toExternalForm();
        fe.family = f.getFamily();
        //fe.faceName = f.getName();
        fonts.put(key, fe);
        return this;
    }

    /** 厳密：同一フェイスを指定サイズで取得（フォールバックしにくい） */
    public Font getFontExact(String key, double size) {
        FontEntry fe = fonts.get(key);
        if (fe == null) throw new IllegalStateException("Font not loaded for key: " + key);
        Font f = Font.loadFont(fe.url, Math.max(1.0, size));
        if (f == null) throw new IllegalStateException("Font.reload failed for key: " + key);
        return f;
    }

    /** 従来互換：family + weight/posture から作る（太字・斜体の合成や別フォントへの置換が起き得る） */
    public Font getFont(String key, double size, FontWeight weight, FontPosture posture) {
        FontEntry fe = fonts.get(key);
        if (fe == null) throw new IllegalStateException("Font not loaded for key: " + key);
        return Font.font(fe.family, weight, posture, Math.max(1.0, size));
    }

    public String getFontFamily(String key) {
        FontEntry fe = fonts.get(key);
        return (fe != null) ? fe.family : null;
    }

    public void unloadFont(String key) { fonts.remove(key); }
    public void clearFonts() { fonts.clear(); }

    // ============================================================
    // 全クリア
    // ============================================================
    public void clearAll() {
        images.clear();
        audioClips.clear();
        medias.clear();
        fonts.clear();;
    }
}
