package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.model.Post;
import losthub.model.PostStatus;
import losthub.ui.Theme;

/**
 * 게시글 목록의 카드 하나. 보고서 R-13 에 맞춰 대표 사진(없으면 기본 이미지), 유형,
 * 진행 상태, 물품명, 특징 요약, 장소·날짜를 보여 준다.
 *
 * <p>완료된 글은 흐리게 보여 준다(R-25).
 */
public final class PostCard extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int THUMB = 92;
    private static final int HEIGHT = 124;

    private final Post post;

    public PostCard(Post post, Consumer<Post> onClick) {
        super(new BorderLayout(14, 0));
        this.post = post;
        boolean dim = post.status() == PostStatus.COMPLETED || post.isDeleted();

        setOpaque(true);
        setBackground(Theme.SURFACE);
        setBorder(Theme.cardBorder(12));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));
        setPreferredSize(new Dimension(640, HEIGHT));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(LEFT_ALIGNMENT);

        add(thumbnail(), BorderLayout.WEST);
        add(info(dim), BorderLayout.CENTER);

        MouseListener click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.accept(post);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                setBackground(new Color(0xFAFBFC));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setBackground(Theme.SURFACE);
            }
        };
        addMouseTo(this, click);
    }

    public Post post() {
        return post;
    }

    private JLabel thumbnail() {
        JLabel label = new JLabel();
        label.setPreferredSize(new Dimension(THUMB, THUMB));
        label.setIcon(ImageLoader.placeholder(THUMB));
        ImageLoader.load(post.thumbnailUrl(), THUMB, label::setIcon);
        return label;
    }

    private JPanel info(boolean dim) {
        Color strong = dim ? Theme.TEXT_FAINT : Theme.TEXT;
        Color weak = dim ? Theme.TEXT_FAINT : Theme.TEXT_SUB;

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.add(Badge.ofType(post.type()));
        badges.add(Badge.ofPostState(post));
        if (post.category() != losthub.model.Category.UNSPECIFIED) {
            badges.add(new Badge(post.category().label(), Theme.TEXT_SUB));
        }
        badges.setAlignmentX(LEFT_ALIGNMENT);
        badges.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JLabel name = Theme.label(post.itemName(), Theme.H1, strong);
        JLabel summary = Theme.label(post.featureSummary(42), Theme.BODY, weak);
        JLabel place = Theme.label(post.placeAndDateLine(), Theme.SMALL, weak);
        // 가로로 늘어나게 둬야 마지막 글자가 잘리지 않는다.
        for (JLabel l : new JLabel[] {name, summary, place}) {
            l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
        }

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.alignLeft(name, summary, place);
        box.add(badges);
        box.add(Box.createVerticalStrut(6));
        box.add(name);
        box.add(Box.createVerticalStrut(4));
        box.add(summary);
        box.add(Box.createVerticalStrut(4));
        box.add(place);
        box.add(Box.createVerticalGlue());
        return box;
    }

    /** 자식 요소에 가려 클릭이 묻히지 않게 전부에 같은 리스너를 붙인다. */
    private static void addMouseTo(Component c, MouseListener listener) {
        c.addMouseListener(listener);
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                addMouseTo(child, listener);
            }
        }
    }
}
