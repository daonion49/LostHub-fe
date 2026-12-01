package losthub.ui.post;

import losthub.api.Api;
import losthub.ui.common.Async;
import losthub.ui.common.ImageBox;
import losthub.ui.common.Popups;
import losthub.ui.common.RoundedButton;
import losthub.ui.common.RoundedPanel;
import losthub.ui.common.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 사진 올리기 칸 (점선 상자). 규칙: JPG·PNG, 최대 3장, 장당 5MB. 어기면 팝업 ⑤를 보여줌.
 * 수정 화면에서는 이미 올라가 있던 사진(주소)도 함께 보여주고 빼거나 유지할 수 있음.
 */
public class PhotoPicker extends RoundedPanel {

    public static final int MAX_COUNT = 3;
    public static final long MAX_BYTES = 5L * 1024 * 1024;

    /** 사진 한 장 (이미 올라간 주소 또는 새로 고른 파일). */
    private static final class Item {
        final String url;   // 이미 올라간 사진이면 값이 있음
        final File file;    // 새로 고른 사진이면 값이 있음
        BufferedImage image;

        Item(String url, File file) {
            this.url = url;
            this.file = file;
        }
    }

    private final List<Item> items = new ArrayList<>();
    private final JPanel thumbs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final String letter;

    public PhotoPicker(String hint, String letter) {
        super(new BorderLayout(), Theme.BG, Theme.HINT, 12);
        this.letter = letter;
        dashed(true);

        RoundedButton pick = new RoundedButton("사진 선택", RoundedButton.Style.OUTLINE, 14).radius(10).size(89, 41);
        pick.addActionListener(e -> choose());

        JLabel hintLabel = new JLabel("<html><body style='width:430px'>" + hint
                + "<br>※ 주민등록번호, 카드번호 등 개인정보는 가려서 올려 주세요.</body></html>");
        hintLabel.setFont(Theme.regular(13));
        hintLabel.setForeground(Theme.SUB);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
        top.setBorder(BorderFactory.createEmptyBorder(23, 21, 23, 21));
        pick.setAlignmentY(Component.CENTER_ALIGNMENT);
        hintLabel.setAlignmentY(Component.CENTER_ALIGNMENT);
        top.add(pick);
        top.add(Box.createHorizontalStrut(14));
        top.add(hintLabel);
        top.add(Box.createHorizontalGlue());
        add(top, BorderLayout.NORTH);

        thumbs.setOpaque(false);
        thumbs.setBorder(BorderFactory.createEmptyBorder(0, 21, 18, 21));
        thumbs.setVisible(false);
        add(thumbs, BorderLayout.CENTER);
    }

    /** 수정 화면: 이미 올라가 있던 사진을 채워 넣음. */
    public void setExisting(List<String> urls) {
        for (String u : urls) {
            Item it = new Item(u, null);
            items.add(it);
            Async.run(() -> Api.get().fetchImage(u), img -> {
                it.image = img;
                refresh();
            }, e -> { });
        }
        refresh();
    }

    public List<String> keptUrls() {
        List<String> l = new ArrayList<>();
        for (Item it : items) {
            if (it.url != null) {
                l.add(it.url);
            }
        }
        return l;
    }

    public List<File> newFiles() {
        List<File> l = new ArrayList<>();
        for (Item it : items) {
            if (it.file != null) {
                l.add(it.file);
            }
        }
        return l;
    }

    private void choose() {
        if (items.size() >= MAX_COUNT) {
            Popups.photoLimit(this);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("사진 선택");
        fc.setMultiSelectionEnabled(true);
        fc.setFileFilter(new FileNameExtensionFilter("사진 (JPG, PNG)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        addFiles(fc.getSelectedFiles());
    }

    /** 고른 파일들을 검사하고 추가. 하나라도 규칙에 어긋나면 아무것도 추가하지 않고 팝업 ⑤를 보여줌. */
    public boolean addFiles(File[] files) {
        if (items.size() + files.length > MAX_COUNT) {
            Popups.photoLimit(this);
            return false;
        }
        List<Item> ready = new ArrayList<>();
        for (File f : files) {
            String name = f.getName().toLowerCase(Locale.ROOT);
            boolean okExt = name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png");
            if (!okExt || !f.isFile() || f.length() > MAX_BYTES) {
                Popups.photoLimit(this);
                return false;
            }
            BufferedImage img;
            try {
                img = ImageIO.read(f);
            } catch (IOException e) {
                img = null;
            }
            if (img == null) { // 이름만 jpg이고 실제로는 사진이 아닌 파일
                Popups.photoLimit(this);
                return false;
            }
            Item it = new Item(null, f);
            it.image = img;
            ready.add(it);
        }
        items.addAll(ready);
        refresh();
        return true;
    }

    private void removeItem(Item it) {
        items.remove(it);
        refresh();
    }

    private void refresh() {
        thumbs.removeAll();
        for (Item it : items) {
            thumbs.add(new Thumb(it));
        }
        thumbs.setVisible(!items.isEmpty());
        revalidate();
        repaint();
    }

    /** 작은 사진 + 오른쪽 위 ×(빼기) 버튼. */
    private final class Thumb extends JPanel {
        Thumb(Item it) {
            setLayout(null);
            setOpaque(false);
            setPreferredSize(new Dimension(72, 72));
            ImageBox box = new ImageBox(10, false, 24);
            box.setLetter(letter);
            box.setImage(it.image);
            box.setBounds(0, 0, 72, 72);
            add(box);
            JButton x = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(31, 42, 27, 200));
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new java.awt.BasicStroke(1.6f));
                    int m = 6;
                    g2.drawLine(m, m, getWidth() - m - 1, getHeight() - m - 1);
                    g2.drawLine(getWidth() - m - 1, m, m, getHeight() - m - 1);
                    g2.dispose();
                }
            };
            x.setContentAreaFilled(false);
            x.setBorderPainted(false);
            x.setFocusPainted(false);
            x.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            x.setToolTipText("사진 빼기");
            x.setBounds(72 - 22, 4, 18, 18);
            x.addActionListener(e -> removeItem(it));
            add(x, 0);
        }
    }
}
