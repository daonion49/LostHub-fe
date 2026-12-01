package losthub.ui.common;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 색·글꼴 모음. 값은 Figma "찾아드림 화면" 파일에서 그대로 가져왔음.
 * TODO(담당 1과 합치기): 담당 1도 같은 Theme을 만들 테니, 합칠 때 한쪽으로 통일할 것.
 */
public final class Theme {

    private Theme() { }

    public static final String APP_NAME = "LostHub";

    public static final Color BG = new Color(0xFBF5DD);       // 화면 배경
    public static final Color GREEN = new Color(0x306D29);    // 상단 바, 주요 강조
    public static final Color DEEP = new Color(0x0D530E);     // 노란 버튼 글자 등 진한 초록
    public static final Color SAND = new Color(0xE7E1B1);     // 테두리, 칩, 설명 상자
    public static final Color INK = new Color(0x1F2A1B);      // 본문 글자
    public static final Color SUB = new Color(0x66705A);      // 보조 글자
    public static final Color HINT = new Color(0x9AA08C);     // 입력 안내 글자
    public static final Color YELLOW = new Color(0xFFD966);   // 주요 버튼
    public static final Color LOST = new Color(0xC97A12);     // 분실물 배지
    public static final Color DANGER = new Color(0xB8402F);   // 삭제
    public static final Color WHITE = Color.WHITE;

    private static String family;

    /** 설치된 글꼴 중 한글이 예쁜 것을 하나 고름. (교수님 PC가 Windows면 맑은 고딕) */
    private static synchronized String family() {
        if (family == null) {
            Set<String> have = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            String[] wish = {"Pretendard", "Malgun Gothic", "맑은 고딕", "Apple SD Gothic Neo",
                    "Noto Sans CJK KR", "NanumGothic", "나눔고딕"};
            family = "Dialog";
            for (String w : wish) {
                if (have.contains(w)) {
                    family = w;
                    break;
                }
            }
        }
        return family;
    }

    public static Font font(int style, int size) {
        return new Font(family(), style, size);
    }

    public static Font regular(int size) { return font(Font.PLAIN, size); }

    public static Font bold(int size) { return font(Font.BOLD, size); }

    /** 프로그램 시작할 때 한 번 호출: 글자 부드럽게, 파일 선택창 등 기본 문구를 한글로. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        UIManager.put("OptionPane.okButtonText", "확인");
        UIManager.put("OptionPane.cancelButtonText", "취소");
        UIManager.put("OptionPane.yesButtonText", "예");
        UIManager.put("OptionPane.noButtonText", "아니오");
        UIManager.put("FileChooser.openButtonText", "열기");
        UIManager.put("FileChooser.cancelButtonText", "취소");
        UIManager.put("FileChooser.lookInLabelText", "찾는 위치:");
        UIManager.put("FileChooser.fileNameLabelText", "파일 이름:");
        UIManager.put("FileChooser.filesOfTypeLabelText", "파일 형식:");
        UIManager.put("FileChooser.openDialogTitleText", "사진 선택");
    }
}
