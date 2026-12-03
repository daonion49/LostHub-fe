package losthub.ui.comp;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

import losthub.core.Api;
import losthub.core.ApiException;
import losthub.ui.Async;
import losthub.ui.Theme;

/**
 * 게시글 사진을 비동기로 불러와 보여 준다.
 *
 * <p>사진이 없거나 불러오지 못하면 기본 이미지를 쓴다(R-13, UC-03 A4).
 * 한 번 받은 사진은 메모리에 담아 두고, 같은 주소를 동시에 여러 번 요청하면
 * 한 번만 내려받아 기다리던 쪽에 함께 전달한다.
 */
public final class ImageLoader {

    /** 이미 받아 둔 사진. */
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    /** 지금 내려받는 중인 주소와, 끝나면 받아 갈 사람들. */
    private static final Map<String, List<Consumer<BufferedImage>>> WAITING = new HashMap<>();
    /** 글마다 받아 둔 사진 주소 목록. 같은 글을 다시 그릴 때 또 묻지 않는다. */
    private static final Map<Long, List<String>> URLS = new HashMap<>();

    private ImageLoader() {
    }

    /**
     * 주소의 사진을 {@code size} 크기 정사각형으로 잘라 전달한다.
     * 실패하면 기본 이미지를 전달한다.
     *
     * @param consumer EDT 에서 불린다
     */
    public static void load(String url, int size, Consumer<ImageIcon> consumer) {
        if (url == null || url.isBlank()) {
            consumer.accept(placeholder(size));
            return;
        }
        fetch(url,
                img -> consumer.accept(new ImageIcon(scale(img, size, size, true))),
                () -> consumer.accept(placeholder(size)));
    }

    /**
     * 직사각형 영역에 꽉 차게 잘라 전달한다(카드의 가로 사진 영역용).
     * 실패하면 아무것도 전달하지 않으므로, 호출한 쪽에서 기본 그림을 그린다.
     */
    public static void loadCover(String url, int width, int height, Consumer<Image> consumer) {
        if (url == null || url.isBlank()) {
            return;
        }
        fetch(url,
                img -> consumer.accept(scale(img, width, height, false)),
                () -> {
                    // 불러오지 못하면 호출한 쪽의 기본 그림을 그대로 둔다(UC-03 A4).
                });
    }

    /**
     * 글의 사진 주소를 먼저 받아 온 뒤 첫 장을 전달한다.
     *
     * <p>목록 조회는 글만 받아 바로 화면에 거는 대신 사진 주소를 비워 둔다.
     * 카드는 뜬 다음 이 메서드로 제 사진을 채운다 — 사진을 기다리느라 목록이 늦게 뜨지 않는다.
     * 사진이 없거나 실패하면 아무것도 전달하지 않고, 카드가 기본 그림을 그대로 둔다.
     */
    public static void loadCoverOfPost(long postId, int width, int height, Consumer<Image> consumer) {
        List<String> known;
        synchronized (URLS) {
            known = URLS.get(postId);
        }
        if (known != null) {
            if (!known.isEmpty()) {
                loadCover(known.get(0), width, height, consumer);
            }
            return;
        }
        Async.run(
                () -> Api.get().imageUrls(postId),
                urls -> {
                    synchronized (URLS) {
                        URLS.put(postId, urls);
                    }
                    if (!urls.isEmpty()) {
                        loadCover(urls.get(0), width, height, consumer);
                    }
                },
                error -> {
                    synchronized (URLS) {
                        URLS.put(postId, new ArrayList<>());
                    }
                });
    }

    /**
     * 사진 한 장을 받아 온다. 캐시에 있으면 바로, 받는 중이면 끝날 때 함께 전달한다.
     *
     * @param onReady 성공했을 때 (EDT)
     * @param onFail  실패했을 때 (EDT)
     */
    private static void fetch(String url, Consumer<BufferedImage> onReady, Runnable onFail) {
        BufferedImage cached;
        synchronized (CACHE) {
            cached = CACHE.get(url);
            if (cached == null) {
                List<Consumer<BufferedImage>> waiting = WAITING.get(url);
                if (waiting != null) {
                    waiting.add(onReady);       // 이미 누가 받고 있다 — 같이 기다린다
                    return;
                }
                WAITING.put(url, new ArrayList<>(List.of(onReady)));
            }
        }
        if (cached != null) {
            onReady.accept(cached);
            return;
        }

        Async.run(
                () -> {
                    byte[] bytes = Api.get().fetchImage(url);
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                    if (img == null) {
                        throw new ApiException("이미지 형식을 읽을 수 없습니다.");
                    }
                    return img;
                },
                img -> {
                    List<Consumer<BufferedImage>> waiting;
                    synchronized (CACHE) {
                        CACHE.put(url, img);
                        waiting = WAITING.remove(url);
                    }
                    if (waiting != null) {
                        for (Consumer<BufferedImage> c : waiting) {
                            c.accept(img);
                        }
                    }
                },
                error -> {
                    synchronized (CACHE) {
                        WAITING.remove(url);
                    }
                    onFail.run();
                });
    }

    /** 사진이 없을 때 쓰는 기본 이미지. */
    public static ImageIcon placeholder(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.OLIVE);
        g.fillRect(0, 0, size, size);
        g.setColor(Theme.OLIVE_FAINT);
        int pad = Math.max(8, size / 5);
        g.drawRoundRect(pad, pad, size - pad * 2, size - pad * 2, 8, 8);
        g.setFont(new Font(Theme.SMALL.getFamily(), Font.PLAIN, Math.max(9, size / 8)));
        String text = "사진 없음";
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (size - tw) / 2, size - pad / 2);
        g.dispose();
        return new ImageIcon(img);
    }

    /**
     * 비율을 지켜 영역을 덮도록 가운데를 잘라 낸 뒤 크기를 맞춘다.
     *
     * @param square true 면 먼저 정사각형으로 자른다
     */
    private static BufferedImage scale(BufferedImage src, int width, int height, boolean square) {
        BufferedImage piece = square ? centerSquare(src) : centerCrop(src, width, height);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(piece, 0, 0, width, height, null);
        g.dispose();
        return out;
    }

    private static BufferedImage centerSquare(BufferedImage src) {
        int side = Math.min(src.getWidth(), src.getHeight());
        return src.getSubimage((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);
    }

    private static BufferedImage centerCrop(BufferedImage src, int width, int height) {
        double scale = Math.max((double) width / src.getWidth(), (double) height / src.getHeight());
        int w = Math.min(src.getWidth(), (int) Math.round(width / scale));
        int h = Math.min(src.getHeight(), (int) Math.round(height / scale));
        return src.getSubimage((src.getWidth() - w) / 2, (src.getHeight() - h) / 2, w, h);
    }
}
