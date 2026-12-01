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

    // 색은 {@link losthub.ui.common.Theme} 한 곳에서만 정한다. 여기서는 그 값을 가져다
    // 이름만 이 패키지 식으로 붙여 쓴다 — 색을 바꾸려면 common/Theme 만 고치면 된다.

    /** 상단바·강조·습득물 배지에 쓰는 기본 녹색. */
    public static final Color PRIMARY = losthub.ui.common.Theme.GREEN;
    public static final Color PRIMARY_DARK = PRIMARY.darker();
    /** 노란 버튼 위의 글자처럼 진한 녹색. */
    public static final Color DEEP = losthub.ui.common.Theme.DEEP;
    /** 주요 버튼의 노란색. */
    public static final Color YELLOW = losthub.ui.common.Theme.YELLOW;
    /** 테두리·칩·사진 자리에 쓰는 모래색. */
    public static final Color OLIVE = losthub.ui.common.Theme.SAND;
    /** 사진이 없을 때 자리글자 색. */
    public static final Color OLIVE_FAINT = losthub.ui.common.Theme.HINT;
    /** 연한 강조 배경(선택된 항목 등). */
    public static final Color PRIMARY_SOFT = new Color(0xEDF0DC);

    /** 화면 배경 크림색. */
    public static final Color BG = losthub.ui.common.Theme.BG;
    public static final Color SURFACE = losthub.ui.common.Theme.WHITE;
    /** 테두리는 모래색을 쓴다. */
    public static final Color BORDER = OLIVE;
    public static final Color TEXT = losthub.ui.common.Theme.INK;
    public static final Color TEXT_SUB = losthub.ui.common.Theme.SUB;
    public static final Color TEXT_FAINT = losthub.ui.common.Theme.HINT;

    /** 습득물 배지 색. */
    public static final Color FOUND = PRIMARY;
    /** 분실물 배지 색. */
    public static final Color LOST = losthub.ui.common.Theme.LOST;
    public static final Color DANGER = losthub.ui.common.Theme.DANGER;

    private static final String FAMILY = pickFamily();

    // 글꼴
    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 20);
    public static final Font H1 = new Font(FAMILY, Font.BOLD, 16);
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
        // 드롭다운을 '가벼운 팝업'으로 띄우면 스크롤 칸 안에 갇혀 잘리거나
        // 빈 칸처럼 보일 수 있다. 진짜 창으로 띄워 그런 일이 없게 한다.
        javax.swing.JPopupMenu.setDefaultLightWeightPopupEnabled(false);
        javax.swing.ToolTipManager.sharedInstance().setLightWeightPopupEnabled(false);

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

    /** 흰 바탕 + 부드러운 그림자를 입힌다(시안의 카드). */
    public static <T extends JComponent> T asCard(T c, int pad) {
        return asCard(c, pad, 16);
    }

    /** 모서리 반지름까지 정하는 카드. */
    public static <T extends JComponent> T asCard(T c, int pad, int radius) {
        c.setOpaque(false);        // 그림자 자리에 부모 배경이 비쳐야 한다
        c.setBackground(SURFACE);
        c.setBorder(new losthub.ui.comp.ShadowBorder(pad, radius, SURFACE));
        return c;
    }

    public static void alignLeft(Component... components) {
        for (Component c : components) {
            if (c instanceof JComponent) {
                ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
    }
}
