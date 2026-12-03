package losthub.ui.comp;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JComponent;

import losthub.model.Post;
import losthub.model.PostStatus;
import losthub.model.PostType;
import losthub.ui.Theme;

/**
 * 게시글 목록의 카드 하나. Figma 시안의 세로형 카드를 그대로 그린다 —
 * 위쪽에 사진 영역, 아래 흰 본문에 배지·물품명·특징 요약·장소와 날짜(R-13).
 *
 * <p>사진이 없으면 올리브 바탕에 물품명 첫 글자를 크게 띄운다(시안과 동일).
 * 완료·삭제된 글은 흐리게 보여 준다(R-25).
 */
public final class PostCard extends JComponent {

    private static final long serialVersionUID = 1L;

    /** 카드 기본 크기. fe2 PostCard(285x294, 사진 150)와 같게 맞췄다. */
    public static final int WIDTH = 285;
    public static final int HEIGHT = 294;

    private static final int PHOTO_H = 150;
    /** 시안의 카드 날짜 표기(11/18). */
    private static final java.time.format.DateTimeFormatter CARD_DATE =
            java.time.format.DateTimeFormatter.ofPattern("M/d");
    private static final int PAD = 16;
    private static final int RADIUS = 16;
    /** 카드를 안쪽으로 들이고 그만큼 그림자를 그릴 자리로 쓴다. */
    private static final int SHADOW = 4;

    private final Post post;
    private final boolean dim;

    private Image photo;
    private boolean hover;

    public PostCard(Post post, Consumer<Post> onClick) {
        this.post = post;
        this.dim = post.status == PostStatus.COMPLETED || post.deleted;

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setMinimumSize(new Dimension(WIDTH, HEIGHT));
        setMaximumSize(new Dimension(WIDTH, HEIGHT));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(post.title);

        java.util.function.Consumer<java.awt.Image> show = image -> {
            this.photo = image;
            repaint();
        };
        if (post.thumbnailUrl() != null) {
            ImageLoader.loadCover(post.thumbnailUrl(), WIDTH, PHOTO_H, show);
        } else {
            // 목록 조회는 사진 주소를 비워 두므로 카드가 뜬 뒤 따로 받아 온다
            ImageLoader.loadCoverOfPost(post.id, WIDTH, PHOTO_H, show);
        }

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.accept(post);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public Post post() {
        return post;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth() - SHADOW * 2;
        int h = getHeight() - SHADOW * 2;

        // 카드 뒤 그림자 → 원점을 카드 왼쪽 위로 옮긴다
        ShadowBorder.paintShadow(g2, SHADOW, SHADOW + 1, w, h, RADIUS * 2, SHADOW);
        g2.translate(SHADOW, SHADOW);

        RoundRectangle2D card = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, RADIUS, RADIUS);

        // 카드 바탕
        g2.setColor(Theme.SURFACE);
        g2.fill(card);

        paintPhoto(g2, w);
        int y = PHOTO_H + PAD;
        y = paintBadges(g2, w, y);
        paintTexts(g2, w, y);

        // 테두리 (마우스를 올리면 녹색으로)
        g2.setColor(hover ? Theme.PRIMARY : Theme.BORDER);
        g2.draw(card);
        g2.dispose();
    }

    /** 위쪽 사진 영역. 윗 모서리만 둥글게 자른다. */
    private void paintPhoto(Graphics2D g2, int w) {
        Graphics2D area = (Graphics2D) g2.create();
        area.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        area.clip(new RoundRectangle2D.Float(0, 0, w - 1, PHOTO_H * 2f, RADIUS, RADIUS));
        area.clipRect(0, 0, w, PHOTO_H);

        if (photo != null) {
            area.drawImage(photo, 0, 0, w, PHOTO_H, null);
        } else {
            area.setColor(Theme.OLIVE);
            area.fillRect(0, 0, w, PHOTO_H);
            String initial = post.title.isEmpty() ? "?" : post.title.substring(0, 1);
            area.setColor(Theme.OLIVE_FAINT);
            area.setFont(new Font(Theme.H1.getFamily(), Font.BOLD, 46));
            FontMetrics fm = area.getFontMetrics();
            area.drawString(initial,
                    (w - fm.stringWidth(initial)) / 2,
                    PHOTO_H / 2 + fm.getAscent() / 2 - 6);
        }
        if (dim) {
            area.setColor(new Color(255, 255, 255, 130));
            area.fillRect(0, 0, w, PHOTO_H);
        }
        area.dispose();
    }

    /** 배지 줄. 다음 줄이 시작될 y 를 돌려준다. */
    private int paintBadges(Graphics2D g2, int w, int top) {
        List<Pill> pills = new ArrayList<>();
        PostType type = post.type;
        pills.add(new Pill(type.label,
                type == PostType.FOUND ? Theme.FOUND : Theme.LOST, Color.WHITE));
        if (post.deleted) {
            pills.add(new Pill("삭제됨", Theme.OLIVE, Theme.DANGER));
        } else if (post.status == PostStatus.ACTIVE) {
            pills.add(new Pill("진행 중", Theme.OLIVE, Theme.PRIMARY));
        } else {
            pills.add(new Pill("완료", Theme.OLIVE, Theme.TEXT_SUB));
        }
        // fe2 카드는 유형·상태 배지 두 개만 둔다. 카테고리는 본문 줄에서 보여 준다.

        // fe2 Badge 와 같은 치수: 12pt 굵게, 좌우 여백 10, 높이 24
        g2.setFont(Theme.bold(12));
        FontMetrics fm = g2.getFontMetrics();
        int height = 24;
        int x = PAD;
        for (Pill pill : pills) {
            int width = fm.stringWidth(pill.text) + 20;
            if (x + width > w - PAD) {
                break;      // 칸을 넘으면 그리지 않는다
            }
            g2.setColor(dim ? fade(pill.fill) : pill.fill);
            g2.fillRoundRect(x, top, width, height, height, height);
            g2.setColor(dim ? Theme.TEXT_FAINT : pill.text_color);
            g2.drawString(pill.text, x + 10, top + height / 2 + fm.getAscent() / 2 - 2);
            x += width + 6;
        }
        return top + height + 12;
    }

    private void paintTexts(Graphics2D g2, int w, int top) {
        int maxWidth = w - PAD * 2;
        int y = top;

        g2.setColor(dim ? Theme.TEXT_FAINT : Theme.TEXT);
        g2.setFont(Theme.H1);
        FontMetrics fm = g2.getFontMetrics();
        y += fm.getAscent();
        g2.drawString(clip(fm, post.title, maxWidth), PAD, y);

        g2.setColor(dim ? Theme.TEXT_FAINT : Theme.TEXT_SUB);
        g2.setFont(Theme.BODY);
        fm = g2.getFontMetrics();
        y += fm.getHeight() + 6;
        g2.drawString(clip(fm, featureSummary(post), maxWidth), PAD, y);

        g2.setFont(Theme.SMALL);
        fm = g2.getFontMetrics();
        y += fm.getHeight() + 4;
        g2.drawString(clip(fm, placeAndDate(post), maxWidth), PAD, y);
    }

    /** '장소 · 날짜' 한 줄. 선택 입력이 비면 '미지정/미입력'으로 보여 준다. */
    private static String placeAndDate(Post post) {
        StringBuilder sb = new StringBuilder();
        sb.append(post.place == null || post.place.isBlank() ? "미지정" : post.place);
        if (post.placeDetail != null && !post.placeDetail.isBlank()) {
            sb.append(' ').append(post.placeDetail);
        }
        sb.append("  ·  ");
        sb.append(post.eventDate == null ? "날짜 미입력" : post.eventDate.format(CARD_DATE));
        return sb.toString();
    }

    /** 특징 요약(R-13). 특징이 비면 상세 설명을 대신 쓴다. */
    private static String featureSummary(Post post) {
        String base = post.features != null && !post.features.isBlank()
                ? post.features : post.description;
        if (base == null || base.isBlank()) {
            return "특징 미입력";
        }
        return base.replaceAll("\s+", " ").trim();
    }

    /** 폭을 넘으면 말줄임표를 붙인다. */
    private static String clip(FontMetrics fm, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int limit = maxWidth - fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (fm.stringWidth(sb.toString() + text.charAt(i)) > limit) {
                break;
            }
            sb.append(text.charAt(i));
        }
        return sb + ellipsis;
    }

    private static Color fade(Color c) {
        return new Color(
                Math.round(c.getRed() * 0.35f + 255 * 0.65f),
                Math.round(c.getGreen() * 0.35f + 255 * 0.65f),
                Math.round(c.getBlue() * 0.35f + 255 * 0.65f));
    }

    /** 배지 하나의 그릴 정보. */
    private static final class Pill {
        private final String text;
        private final Color fill;
        private final Color text_color;

        Pill(String text, Color fill, Color textColor) {
            this.text = text;
            this.fill = fill;
            this.text_color = textColor;
        }
    }
}
