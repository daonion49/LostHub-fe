package losthub.dev;

/*
 * 팀원(강다언)의 fe2 점검 도구. 합치면서 이름만 바꿨다
 * (fe1 에도 같은 이름의 SelfTest 가 있어서).
 */

import losthub.api.Api;
import losthub.api.ApiException;
import losthub.api.FakeApiClient;
import losthub.model.Category;
import losthub.model.Post;
import losthub.model.PostForm;
import losthub.model.PostStatus;
import losthub.model.PostType;
import losthub.ui.common.Async;
import losthub.ui.common.Theme;
import losthub.ui.post.PhotoPicker;

import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

/** 화면 없이 규칙(사진 검사, 완료/삭제 흐름)이 맞게 동작하는지 확인하는 간단한 자체 점검. */
public class PostSelfTest {

    static int fail = 0;
    static final AtomicInteger popups = new AtomicInteger();

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            fail++;
        }
    }

    public static void main(String[] args) throws Exception {
        Theme.install();
        Async.synchronous = true;
        File tmp = Files.createTempDirectory("losthub").toFile();

        // 열리는 팝업(모달 창)을 자동으로 닫으면서 개수를 센다
        Timer closer = new Timer(100, e -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isVisible()) {
                    popups.incrementAndGet();
                    w.dispose();
                }
            }
        });
        closer.start();

        File ok1 = png(tmp, "a.png", 50);
        File ok2 = png(tmp, "b.PNG", 50);
        File ok3 = png(tmp, "c.jpg", 50);
        File ok4 = png(tmp, "d.png", 50);
        File big = new File(tmp, "big.png");
        try (FileOutputStream o = new FileOutputStream(big)) {
            o.write(new byte[6 * 1024 * 1024]);
        }
        File fakeJpg = new File(tmp, "fake.jpg");
        Files.writeString(fakeJpg.toPath(), "이건 사진이 아니에요");
        File gif = new File(tmp, "x.gif");
        Files.write(gif.toPath(), new byte[]{1, 2, 3});

        final boolean[] res = new boolean[8];
        SwingUtilities.invokeAndWait(() -> {
            PhotoPicker pp = new PhotoPicker("힌트", "사");
            res[0] = pp.addFiles(new File[]{ok1});                 // 정상 1장
            res[1] = !pp.addFiles(new File[]{big});                // 5MB 초과 → 거부
            res[2] = !pp.addFiles(new File[]{fakeJpg});            // 사진이 아님 → 거부
            res[3] = !pp.addFiles(new File[]{gif});                // 확장자 → 거부
            res[4] = pp.addFiles(new File[]{ok2, ok3});            // 합계 3장 → 허용
            res[5] = !pp.addFiles(new File[]{ok4});                // 4장째 → 거부
            res[6] = pp.newFiles().size() == 3;
        });
        Thread.sleep(1500);
        check("사진: 정상 파일 추가", res[0]);
        check("사진: 5MB 초과 거부", res[1]);
        check("사진: 가짜 jpg(사진 아님) 거부", res[2]);
        check("사진: gif 확장자 거부", res[3]);
        check("사진: 합계 3장까지 허용(대소문자 확장자 PNG 포함)", res[4]);
        check("사진: 4장째 거부", res[5]);
        check("사진: 거부된 파일은 목록에 남지 않음 (3장)", res[6]);
        check("사진: 거부할 때마다 팝업 ⑤가 열림 (4회)", popups.get() == 4);
        closer.stop();

        // ---- API 흐름 ----
        FakeApiClient api = new FakeApiClient();
        Api.use(api);
        PostForm f = new PostForm();
        f.type = PostType.LOST;
        f.title = "테스트 지갑";
        f.category = Category.WALLET_BAG;
        f.eventDate = LocalDate.now();
        Post created = api.createPost(f);
        check("등록: 새 글은 진행 중", created.status == PostStatus.ACTIVE && created.authorId == losthub.api.Session.userId());

        f.title = "테스트 지갑 (수정)";
        f.type = PostType.FOUND; // 유형을 바꾸려 해도
        Post edited = api.updatePost(created.id, f);
        check("수정: 제목은 바뀜", edited.title.equals("테스트 지갑 (수정)"));
        check("수정: 습득/분실 구분은 그대로", edited.type == PostType.LOST);

        api.completePost(created.id);
        check("완료: 상태가 COMPLETED", api.getPost(created.id).isCompleted());
        boolean blocked = false;
        try {
            api.updatePost(created.id, f);
        } catch (ApiException e) {
            blocked = e.kind == ApiException.Kind.INVALID;
        }
        check("완료된 글은 수정 불가", blocked);

        api.deletePost(created.id);
        boolean notFound = false;
        try {
            api.getPost(created.id);
        } catch (ApiException e) {
            notFound = e.kind == ApiException.Kind.NOT_FOUND;
        }
        check("삭제 후 조회하면 NOT_FOUND", notFound);
        check("내 글 목록: 5개 → 삭제한 글 제외 (4개)", api.getMyPosts().size() == 4);
        check("연락한 글 목록: 3개", api.getContactedPosts().size() == 3);

        api.failNext(ApiException.Kind.NETWORK);
        boolean netFail = false;
        try {
            api.getPost(1);
        } catch (ApiException e) {
            netFail = e.kind == ApiException.Kind.NETWORK;
        }
        check("실패 흉내: 한 번만 실패", netFail && api.getPost(1) != null);

        System.out.println(fail == 0 ? "\n모두 통과" : "\n실패 " + fail + "건");
        System.exit(fail == 0 ? 0 : 1);
    }

    static File png(File dir, String name, int size) throws Exception {
        File f = new File(dir, name);
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(img, "png", f); // 확장자와 상관없이 png 내용
        return f;
    }
}
