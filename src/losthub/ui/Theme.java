package losthub.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;

/**
 * 공통 화면 틀의 색상·글꼴. 모든 화면은 여기 값만 쓴다.
 */
public final class Theme {

    // 색 — Figma 값. 팀원(강다언)의 fe2 `ui/common/Theme` 와 같은 값으로 맞춰 두었다.
    // 합칠 때 한쪽으로 통일하면 되고, 지금은 두 파트의 화면 색이 어긋나지 않게 여기서 따라간다.

    /** 상단바·강조·습득물 배지에 쓰는 기본 녹색(fe2 GREEN). */
    public static final Color PRIMARY = new Color(0x306D29);
    public static final Color PRIMARY_DARK = new Color(0x245420);
    /** 노란 버튼 위의 글자처럼 진한 녹색(fe2 DEEP). */
    public static final Color DEEP = new Color(0x0D530E);
    /** 주요 버튼의 노란색(fe2 YELLOW). */
    public static final Color YELLOW = new Color(0xFFD966);
    /** 테두리·칩·사진 자리에 쓰는 모래색(fe2 SAND). */
    public static final Color OLIVE = new Color(0xE7E1B1);
    /** 모래색 위에 올리는 글자색. fe2 는 '진행 중' 배지에 녹색 글자를 쓴다. */
    public static final Color OLIVE_TEXT = PRIMARY;
    /** 사진이 없을 때 자리글자 색. */
    public static final Color OLIVE_FAINT = new Color(0x9AA08C);
    /** 연한 강조 배경(선택된 항목 등). */
    public static final Color PRIMARY_SOFT = new Color(0xEDF0DC);

    /** 화면 배경 크림색(fe2 BG). */
    public static final Color BG = new Color(0xFBF5DD);
    public static final Color SURFACE = Color.WHITE;
    /** 테두리는 모래색을 쓴다(fe2 와 동일). */
    public static final Color BORDER = OLIVE;
    public static final Color TEXT = new Color(0x1F2A1B);
    public static final Color TEXT_SUB = new Color(0x66705A);
    public static final Color TEXT_FAINT = new Color(0x9AA08C);

    /** 습득물 배지 색. */
    public static final Color FOUND = PRIMARY;
    /** 분실물 배지 색(fe2 LOST). */
    public static final Color LOST = new Color(0xC97A12);
    /** 완료 배지 글자색. */
    public static final Color DONE = TEXT_SUB;
    public static final Color DANGER = new Color(0xB8402F);

    private static final String FAMILY = pickFamily();

    // 글꼴
    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 20);
    public static final Font H1 = new Font(FAMILY, Font.BOLD, 16);
    public static final Font H2 = new Font(FAMILY, Font.BOLD, 14);
    public static final Font BODY = new Font(FAMILY, Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font(FAMILY, Font.BOLD, 13);
    public static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    public static final Font TINY = new Font(FAMILY, Font.PLAIN, 11);

    private Theme() {
    }

    /** 한글이 깨지지 않는 글꼴을 고른다. */
    private static String pickFamily() {
        List<String> wanted = Arrays.asList("Pretendard", "Malgun Gothic", "맑은 고딕",
                "Apple SD Gothic Neo", "Noto Sans CJK KR", "NanumGothic", "나눔고딕");
        List<String> available = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String name : wanted) {
            if (available.contains(name)) {
                return name;
            }
        }
        return "SansSerif";
    }

    /** 프로그램 시작 시 한 번 부른다. 공통 글꼴과 배경을 Swing 기본값에 넣는다. */
    public static void install() {
        Font base = BODY;
        for (Object key : UIManager.getLookAndFeelDefaults().keySet()) {
            if (key instanceof String && ((String) key).endsWith(".font")) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY);
        UIManager.put("ToolTip.font", SMALL);

        // 기본 창의 버튼 문구를 한글로 (fe2 Theme.install 과 같게)
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        UIManager.put("OptionPane.okButtonText", "확인");
        UIManager.put("OptionPane.cancelButtonText", "취소");
        UIManager.put("OptionPane.yesButtonText", "예");
        UIManager.put("OptionPane.noButtonText", "아니오");
    }

    /** 임의 크기의 글꼴. fe2 Theme.font 와 같은 역할. */
    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    public static Font regular(int size) {
        return font(Font.PLAIN, size);
    }

    public static Font bold(int size) {
        return font(Font.BOLD, size);
    }

    // ------------------------------------------------------------------
    // 자주 쓰는 조각
    // ------------------------------------------------------------------

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) {
        return label(text, TITLE, TEXT);
    }

    public static JLabel heading(String text) {
        return label(text, H1, TEXT);
    }

    public static JLabel body(String text) {
        return label(text, BODY, TEXT);
    }

    public static JLabel sub(String text) {
        return label(text, SMALL, TEXT_SUB);
    }

    /** 카드 테두리 + 안쪽 여백. */
    public static Border cardBorder(int pad) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(pad, pad, pad, pad));
    }

    public static Border pad(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static Border pad(int all) {
        return BorderFactory.createEmptyBorder(all, all, all, all);
    }

    /** 흰 배경 + 카드 테두리를 입힌다. */
    public static <T extends JComponent> T asCard(T c, int pad) {
        c.setOpaque(true);
        c.setBackground(SURFACE);
        c.setBorder(cardBorder(pad));
        return c;
    }

    /** 가로 폭은 늘어나고 세로는 고정되게 만든다(목록 안의 카드용). */
    public static void fixHeight(JComponent c, int height) {
        c.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, height));
        c.setPreferredSize(new java.awt.Dimension(c.getPreferredSize().width, height));
    }

    public static void alignLeft(Component... components) {
        for (Component c : components) {
            if (c instanceof JComponent) {
                ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
    }
}
