package losthub.ui.comp;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

import losthub.core.Api;
import losthub.ui.Async;
import losthub.ui.Theme;

/**
 * 게시글 사진을 비동기로 불러와 보여 준다.
 *
 * <p>사진이 없거나 불러오지 못하면 기본 이미지를 쓴다(R-13, UC-03 A4).
 * 같은 주소는 한 번만 내려받고 메모리에 담아 둔다.
 */
public final class ImageLoader {

    private static final Map<String, BufferedImage> CACHE =
            Collections.synchronizedMap(new HashMap<>());

    private ImageLoader() {
    }

    /**
     * 주소의 사진을 {@code size} 크기로 잘라 전달한다. 실패하면 기본 이미지를 전달한다.
     *
     * @param url      사진 주소. null 이면 바로 기본 이미지
     * @param size     정사각형 한 변 길이
     * @param consumer EDT 에서 불린다
     */
    public static void load(String url, int size, Consumer<ImageIcon> consumer) {
        if (url == null || url.trim().isEmpty()) {
            consumer.accept(placeholder(size));
            return;
        }
        BufferedImage cached = CACHE.get(url);
        if (cached != null) {
            consumer.accept(new ImageIcon(fit(cached, size)));
            return;
        }
        Async.run(
                () -> {
                    byte[] bytes = Api.get().fetchImage(url);
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                    if (img == null) {
                        throw new losthub.core.ApiException("이미지 형식을 읽을 수 없습니다.");
                    }
                    CACHE.put(url, img);
                    return img;
                },
                img -> consumer.accept(new ImageIcon(fit(img, size))),
                error -> consumer.accept(placeholder(size)));
    }

    /**
     * 직사각형 영역에 꽉 차게 잘라 전달한다(카드의 가로 사진 영역용).
     * 실패하면 아무것도 전달하지 않으므로, 호출한 쪽에서 기본 그림을 그린다.
     */
    public static void loadCover(String url, int width, int height, Consumer<Image> consumer) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        BufferedImage cached = CACHE.get(url);
        if (cached != null) {
            consumer.accept(cover(cached, width, height));
            return;
        }
        Async.run(
                () -> {
                    byte[] bytes = Api.get().fetchImage(url);
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                    if (img == null) {
                        throw new losthub.core.ApiException("이미지 형식을 읽을 수 없습니다.");
                    }
                    CACHE.put(url, img);
                    return img;
                },
                img -> consumer.accept(cover(img, width, height)),
                error -> {
                    // 불러오지 못하면 기본 그림을 그대로 둔다(UC-03 A4).
                });
    }

    /** 비율을 지켜 영역을 덮도록 가운데를 잘라 낸다. */
    private static Image cover(BufferedImage src, int width, int height) {
        double scale = Math.max((double) width / src.getWidth(), (double) height / src.getHeight());
        int sw = (int) Math.round(width / scale);
        int sh = (int) Math.round(height / scale);
        int x = Math.max(0, (src.getWidth() - sw) / 2);
        int y = Math.max(0, (src.getHeight() - sh) / 2);
        BufferedImage piece = src.getSubimage(x, y,
                Math.min(sw, src.getWidth() - x), Math.min(sh, src.getHeight() - y));
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(piece, 0, 0, width, height, null);
        g.dispose();
        return out;
    }

    /** 사진이 없을 때 쓰는 기본 이미지. */
    public static ImageIcon placeholder(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xEEF1F4));
        g.fillRect(0, 0, size, size);
        g.setColor(new Color(0xC7CDD4));
        int pad = Math.max(8, size / 5);
        g.drawRoundRect(pad, pad, size - pad * 2, size - pad * 2, 8, 8);
        g.fillOval(pad + 6, pad + 6, Math.max(6, size / 8), Math.max(6, size / 8));
        g.setFont(new Font(Theme.SMALL.getFamily(), Font.PLAIN, Math.max(9, size / 8)));
        String text = "사진 없음";
        int tw = g.getFontMetrics().stringWidth(text);
        g.setColor(new Color(0x97A0A9));
        g.drawString(text, (size - tw) / 2, size - pad / 2);
        g.dispose();
        return new ImageIcon(img);
    }

    /** 가운데를 정사각형으로 잘라 크기를 맞춘다. */
    private static Image fit(BufferedImage src, int size) {
        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2;
        int y = (src.getHeight() - side) / 2;
        BufferedImage square = src.getSubimage(x, y, side, side);
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(square, 0, 0, size, size, null);
        g.dispose();
        return out;
    }
}
