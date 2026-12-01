package losthub.ui.common;

import losthub.model.Post;

import javax.swing.JComponent;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * 게시글 카드 (MY 페이지 등). Figma 285x294 카드 모양임. 완료된 글은 흐리게 보여줌.
 * TODO(담당 1과 합치기): 메인·검색 결과도 같은 카드를 쓰니, 담당 1이 만든 PostCard와 하나로 통일할 것.
 */
public class PostCard extends JComponent {

    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("M/d");

    private final Post post;
    private final ImageBox photo = new ImageBox(16, true, 44);
    private final Badge typeBadge;
    private final Badge statusBadge;

    public PostCard(Post post, Consumer<Post> onClick) {
        this.post = post;
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(285, 294));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        photo.setLetter(post.initial());
        add(photo);
        typeBadge = Badge.forType(post);
        statusBadge = Badge.forStatus(post);
        add(typeBadge);
        add(statusBadge);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.accept(post);
            }
        });
    }

    public void setPhoto(BufferedImage img) {
        photo.setImage(img);
    }

    public Post post() {
        return post;
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        photo.setBounds(1, 1, w - 2, 150);
        Dimension t = typeBadge.getPreferredSize();
        typeBadge.setBounds(16, 151 + 14, t.width, 24);
        Dimension s = statusBadge.getPreferredSize();
        statusBadge.setBounds(16 + t.width + 6, 151 + 14, s.width, 24);
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        if (post.isCompleted()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f)); // 완료 글은 흐리게
        }
        super.paint(g2);
        g2.dispose();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(Theme.WHITE);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 32, 32));
        // 글자 (사진·배지는 자식 컴포넌트가 그림)
        int x = 17;
        g2.setFont(Theme.bold(17));
        g2.setColor(Theme.INK);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(ellipsize(post.title, fm, w - 34), x, 151 + 46 + fm.getAscent() + (26 - fm.getHeight()) / 2);
        g2.setFont(Theme.regular(13));
        g2.setColor(Theme.SUB);
        fm = g2.getFontMetrics();
        String features = post.features == null ? "" : post.features;
        g2.drawString(ellipsize(features, fm, w - 34), x, 151 + 80 + fm.getAscent() + (20 - fm.getHeight()) / 2);
        String meta = (post.place == null ? "장소 미지정" : post.place)
                + (post.eventDate == null ? "" : " · " + MD.format(post.eventDate));
        g2.drawString(ellipsize(meta, fm, w - 34), x, 151 + 108 + fm.getAscent() + (20 - fm.getHeight()) / 2);
        g2.dispose();
    }

    @Override
    protected void paintBorder(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.SAND);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 32, 32));
        g2.dispose();
    }

    private static String ellipsize(String s, FontMetrics fm, int maxWidth) {
        if (s == null) {
            return "";
        }
        if (fm.stringWidth(s) <= maxWidth) {
            return s;
        }
        String dots = "…";
        int end = s.length();
        while (end > 0 && fm.stringWidth(s.substring(0, end) + dots) > maxWidth) {
            end--;
        }
        return s.substring(0, end) + dots;
    }
}
