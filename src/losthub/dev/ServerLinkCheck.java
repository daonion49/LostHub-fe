package losthub.dev;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CopyOnWriteArrayList;

import losthub.core.ApiClient;
import losthub.core.ChatSocket;
import losthub.core.HttpApiClient;
import losthub.core.Session;
import losthub.model.Category;
import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.Post;
import losthub.model.PostSearchRequest;
import losthub.model.PostType;

/**
 * 서버(또는 tools/fake_server.py)에 화면 없이 붙어 보는 점검 도구.
 * 사용: java -cp out losthub.dev.ServerLinkCheck http://localhost:8099
 */
public final class ServerLinkCheck {

    private static int failures;

    public static void main(String[] args) throws Exception {
        ApiClient a = new HttpApiClient(args[0]);
        String u1 = "tester_a", u2 = "tester_b";
        try { a.signUp(u1, "password1"); a.signUp(u2, "password1"); } catch (Exception ignored) { }

        Session.set(a.login(u1, "password1"));
        long me1 = Session.currentUserId();
        File img = File.createTempFile("한글사진", ".png");
        Files.write(img.toPath(), new byte[] {1, 2, 3, 4});
        Post f = new Post();
        f.type = PostType.FOUND; f.title = "검정 지갑"; f.category = Category.WALLET_BAG; f.place = "중앙도서관";
        f.eventDate = java.time.LocalDate.of(2026, 11, 17); f.features = "가죽";
        Post p = a.createPost(f, new java.util.ArrayList<>(java.util.List.of(img)));
        check("글 등록 + 사진 목록 채우기", p.id > 0 && p.imageUrls.size() == 1 && "검정 지갑".equals(p.title));
        check("사진 내려받기(Bearer)", a.fetchImage(p.imageUrls.get(0)).length == 4);
        check("내 글 + 사진", a.getMyPosts().size() == 1 && a.getMyPosts().get(0).imageUrls.size() == 1);
        check("검색 + 사진", a.searchPosts(PostSearchRequest.empty()).get(0).imageUrls.size() == 1);
        f.title = "검정 지갑(수정)";
        f.title = "검정 지갑(수정)";
        File img2 = File.createTempFile("second", ".png");
        Files.write(img2.toPath(), new byte[] {9, 9});
        Post upd = a.updatePost(p.id, f, new java.util.ArrayList<>(), new java.util.ArrayList<>(java.util.List.of(img2)));
        check("수정 + 기존 사진 삭제 + 새 사진", "검정 지갑(수정)".equals(upd.title) && upd.imageUrls.size() == 1 && !upd.imageUrls.equals(p.imageUrls));

        Session.set(a.login(u2, "password1"));
        ChatRoomInfo room = a.openChat(p.id);
        check("채팅방 열기 + 상대 이름", room.chatRoomId > 0 && room.postId == p.id && room.iAmInquirer && room.otherUserId == me1 && "tester_a".equals(room.otherUsername));
        check("채팅방 목록", a.getChatRooms().size() == 1 && "검정 지갑(수정)".equals(a.getChatRooms().get(0).postTitle));
        check("내가 연락한 글", a.getContactedPosts().size() == 1);

        CountDownLatch got = new CountDownLatch(1);
        List<Message> recv = new CopyOnWriteArrayList<>();
        ChatSocket s = a.openSocket(new ChatSocket.Listener() {
            public void onMessage(Message m) { recv.add(m); got.countDown(); }
            public void onStateChanged(boolean open, String notice) { }
        });
        s.connect();
        s.joinRoom(room.chatRoomId);
        Thread.sleep(800);
        check("실시간 전송", s.send(room.chatRoomId, "안녕하세요"));
        check("실시간 수신", got.await(3, TimeUnit.SECONDS) && "안녕하세요".equals(recv.get(0).content));
        List<Message> hist = a.getMessages(room.chatRoomId);
        check("대화 내역", hist.size() == 1 && hist.get(0).chatRoomId == room.chatRoomId);
        s.close();

        Session.set(a.login(u1, "password1"));
        a.completePost(p.id);
        check("완료 처리", a.getChatRooms().get(0).isReadOnly());
        a.deletePost(p.id);
        check("삭제", a.getMyPosts().isEmpty());
        try { a.getPost(p.id); check("삭제 글 거부", false); } catch (losthub.core.ApiException e) { check("삭제 글 거부", e.statusCode() == 404); }
        Session.clear();
        try { a.getMyPosts(); check("세션 없음 401", false); } catch (losthub.core.ApiException e) { check("세션 없음 401", e.isUnauthorized()); }
        System.out.println(failures == 0 ? "ALL OK" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "  ok  " : "FAIL  ") + name);
        if (!ok) failures++;
    }
}
