package losthub.core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import losthub.model.Category;
import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.PlaceGroup;
import losthub.model.Post;
import losthub.model.PostSearchRequest;
import losthub.model.PostStatus;
import losthub.model.PostType;

/**
 * 서버 없이 화면을 확인하기 위한 목업 {@link ApiClient}. 데이터는 메모리에만 있고 프로그램을 닫으면 사라진다.
 *
 * <p>검색·정렬·읽기 전용 전환 같은 규칙은 서버와 같은 기준으로 맞춰 두었다.
 * 팀원 백엔드가 준비되면 {@code -Dlosthub.server=<주소>} 만 주면 실제 서버로 바뀐다.
 */
public final class MockApiClient implements ApiClient {

    /** 목업 로그인 계정 안내(로그인 화면에 보여 준다). */
    public static final String DEMO_HINT = "목업 모드: siheun / password1 로 로그인할 수 있습니다.";

    private static final long ME = 1L;
    private static final long DAO = 2L;
    private static final long JUNSEO = 3L;

    private final Map<String, String> passwords = new LinkedHashMap<>();
    private final Map<String, Long> userIds = new LinkedHashMap<>();
    private final List<Post> posts = new ArrayList<>();
    private final List<ChatRoomInfo> rooms = new ArrayList<>();
    private final Map<Long, List<Message>> messages = new LinkedHashMap<>();

    private final AtomicLong nextUserId = new AtomicLong(10);
    private final AtomicLong nextPostId = new AtomicLong(100);
    private final AtomicLong nextRoomId = new AtomicLong(200);
    private final AtomicLong nextMessageId = new AtomicLong(1000);

    private final List<MockChatSocket> sockets = new ArrayList<>();

    public MockApiClient() {
        seedUsers();
        seedPosts();
        seedChats();
    }

    @Override
    public String describeTarget() {
        return "목업 모드 (서버 없음)";
    }

    // ------------------------------------------------------------------
    // F-01 회원 인증
    // ------------------------------------------------------------------

    @Override
    public synchronized void signUp(String username, String password) throws ApiException {
        String id = AuthRules.normalize(username);
        String formatError = AuthRules.checkUsername(id);
        if (formatError == null) {
            formatError = AuthRules.checkPassword(password);
        }
        if (formatError != null) {
            throw new ApiException(400, "INVALID_INPUT", formatError, null);
        }
        if (passwords.containsKey(id)) {
            throw new ApiException(409, "DUPLICATE_USERNAME", "이미 사용 중인 아이디입니다.", null);
        }
        passwords.put(id, password);
        userIds.put(id, nextUserId.getAndIncrement());
        sleep(250);
    }

    @Override
    public synchronized Session login(String username, String password) throws ApiException {
        String id = AuthRules.normalize(username);
        sleep(250);
        String stored = passwords.get(id);
        if (stored == null || !stored.equals(password)) {
            throw new ApiException(401, "LOGIN_FAILED", "아이디 또는 비밀번호가 일치하지 않습니다.", null);
        }
        return new Session("mock-session-" + id, userIds.get(id), id);
    }

    @Override
    public void logout() {
        closeAllSockets();
    }

    // ------------------------------------------------------------------
    // F-02 게시글 조회
    // ------------------------------------------------------------------

    @Override
    public synchronized List<Post> searchPosts(PostSearchRequest request) throws ApiException {
        requireSession();
        sleep(200);
        return filterAndSort(request, posts);
    }

    @Override
    public synchronized Post getPost(long postId) throws ApiException {
        requireSession();
        for (Post p : posts) {
            if (p.id == postId) {
                if (p.deleted) {
                    throw new ApiException(404, "POST_DELETED", "삭제되었거나 존재하지 않는 게시글입니다.", null);
                }
                return p;
            }
        }
        throw new ApiException(404, "POST_NOT_FOUND", "삭제되었거나 존재하지 않는 게시글입니다.", null);
    }

    // ------------------------------------------------------------------
    // F-02 게시글 쓰기
    // ------------------------------------------------------------------

    @Override
    public synchronized Post createPost(Post draft, List<java.io.File> imageFiles)
            throws ApiException {
        requireSession();
        if (draft.title == null || draft.title.isBlank()) {
            throw new ApiException(400, "TITLE_REQUIRED", "물품명을 입력해 주세요.", null);
        }
        draft.id = nextPostId.getAndIncrement();
        draft.authorId = Session.currentUserId();
        draft.authorName = Session.currentUsername();
        draft.createdAt = LocalDateTime.now();
        draft.status = PostStatus.ACTIVE;
        draft.deleted = false;
        draft.imageUrls = mockUrls(draft.id, imageFiles == null ? 0 : imageFiles.size());
        posts.add(draft);
        sleep(200);
        return draft;
    }

    @Override
    public synchronized Post updatePost(long postId, Post draft, List<String> keptImageUrls,
                                        List<java.io.File> newImages) throws ApiException {
        requireSession();
        Post saved = requireMine(postId);
        if (saved.status == PostStatus.COMPLETED) {
            throw new ApiException(400, "POST_COMPLETED", "완료된 게시글은 수정할 수 없습니다.", null);
        }
        saved.title = draft.title;
        saved.category = draft.category;
        saved.place = draft.place;
        saved.eventDate = draft.eventDate;
        saved.features = draft.features;
        saved.description = draft.description;

        List<String> images = new ArrayList<>(keptImageUrls == null ? List.of() : keptImageUrls);
        images.addAll(mockUrls(postId, newImages == null ? 0 : newImages.size()));
        saved.imageUrls = images;
        sleep(200);
        return saved;
    }

    @Override
    public synchronized void completePost(long postId) throws ApiException {
        requireSession();
        Post post = requireMine(postId);
        if (post.status == PostStatus.COMPLETED) {
            throw new ApiException(400, "ALREADY_COMPLETED", "이미 완료된 게시글입니다.", null);
        }
        post.status = PostStatus.COMPLETED;
        markRooms(postId);
        sleep(150);
    }

    @Override
    public synchronized void deletePost(long postId) throws ApiException {
        requireSession();
        Post post = requireMine(postId);
        post.deleted = true;        // 소프트 삭제 — 채팅은 읽기 전용으로 남는다
        markRooms(postId);
        sleep(150);
    }

    @Override
    public synchronized List<Post> getMyPosts() throws ApiException {
        requireSession();
        long me = Session.currentUserId();
        List<Post> mine = new ArrayList<>();
        for (Post p : posts) {
            if (p.authorId == me && !p.deleted) {
                mine.add(p);
            }
        }
        mine.sort(Comparator.comparing(
                (Post p) -> p.createdAt == null ? LocalDateTime.MIN : p.createdAt).reversed());
        sleep(150);
        return mine;
    }

    @Override
    public synchronized List<Post> getContactedPosts() throws ApiException {
        requireSession();
        List<Post> out = new ArrayList<>();
        for (ChatRoomInfo room : rooms) {
            Post p = findPost(room.postId);
            if (p != null && !out.contains(p)) {
                out.add(p);
            }
        }
        sleep(150);
        return out;
    }

    /** 작성자 본인의 글인지 확인한다(UC-02 E2). */
    private Post requireMine(long postId) throws ApiException {
        Post post = findPost(postId);
        if (post == null || post.deleted) {
            throw new ApiException(404, "POST_NOT_FOUND", "삭제되었거나 존재하지 않는 게시글입니다.", null);
        }
        if (post.authorId != Session.currentUserId()) {
            throw new ApiException(403, "NOT_AUTHOR", "작성자만 할 수 있습니다.", null);
        }
        return post;
    }

    /** 완료·삭제된 글에 걸린 채팅방을 읽기 전용으로 바꾼다(R-20). */
    private void markRooms(long postId) {
        Post post = findPost(postId);
        for (ChatRoomInfo room : rooms) {
            if (room.postId == postId && post != null) {
                room.postStatus = post.status;
                room.postDeleted = post.deleted;
            }
        }
    }

    /** 올린 사진 수만큼 가짜 주소를 만든다. */
    private static List<String> mockUrls(long postId, int count) {
        List<String> urls = new ArrayList<>();
        for (int i = 0; i < Math.min(3, count); i++) {
            urls.add("mock://image/post" + postId + "-" + i);
        }
        return urls;
    }

    // ------------------------------------------------------------------
    // F-04 채팅
    // ------------------------------------------------------------------

    @Override
    public synchronized ChatRoomInfo openChat(long postId) throws ApiException {
        requireSession();
        long me = Session.currentUserId();
        Post post = findPost(postId);
        if (post == null || post.deleted) {
            throw new ApiException(404, "POST_DELETED", "삭제되었거나 존재하지 않는 게시글입니다.", null);
        }
        if (post.authorId == me) {
            throw new ApiException(400, "OWN_POST", "자신의 게시글에는 채팅을 시작할 수 없습니다.", null);
        }
        if (post.status == PostStatus.COMPLETED) {
            throw new ApiException(400, "POST_COMPLETED", "완료된 게시글에는 새 채팅을 시작할 수 없습니다.", null);
        }
        // 게시글 + 문의자 조합당 방은 하나다(R-16).
        for (ChatRoomInfo r : rooms) {
            if (r.postId == postId) {
                return r;
            }
        }
        ChatRoomInfo room = room(nextRoomId.getAndIncrement(), postId, post.title,
                post.authorId, LocalDateTime.now());
        room.otherUsername = nameOf(post.authorId);
        room.postStatus = post.status;
        rooms.add(room);
        messages.put(room.chatRoomId, new ArrayList<>());
        return room;
    }

    @Override
    public synchronized List<ChatRoomInfo> getChatRooms() throws ApiException {
        requireSession();
        sleep(150);
        List<ChatRoomInfo> copy = new ArrayList<>(rooms);
        copy.sort(Comparator.comparing(ChatRoomInfo::lastActivityAt,
                Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder())).reversed());
        return copy;
    }

    @Override
    public synchronized List<Message> getMessages(long chatRoomId) throws ApiException {
        requireSession();
        sleep(150);
        List<Message> list = messages.get(chatRoomId);
        if (list == null) {
            throw new ApiException(404, "ROOM_NOT_FOUND", "채팅방을 찾을 수 없습니다.", null);
        }
        return new ArrayList<>(list);
    }

    @Override
    public synchronized Message sendMessage(long chatRoomId, String content) throws ApiException {
        requireSession();
        if (Message.isBlank(content)) {
            throw new ApiException(400, "BLANK_MESSAGE", "빈 메시지는 보낼 수 없습니다.", null);
        }
        ChatRoomInfo room = findRoom(chatRoomId);
        if (room == null) {
            throw new ApiException(404, "ROOM_NOT_FOUND", "채팅방을 찾을 수 없습니다.", null);
        }
        if (room.isReadOnly()) {
            throw new ApiException(400, "READ_ONLY", "완료 또는 삭제된 게시글의 대화에는 새 메시지를 보낼 수 없습니다.", null);
        }
        Message saved = new Message(nextMessageId.getAndIncrement(), chatRoomId,
                Session.currentUserId(), Session.currentUsername(), content.trim(), LocalDateTime.now());
        messages.get(chatRoomId).add(saved);
        replaceRoom(room, saved);
        return saved;
    }

    // ------------------------------------------------------------------
    // F-03 사진 — 목업에서는 간단한 그림을 그려 준다.
    // ------------------------------------------------------------------

    @Override
    public synchronized java.util.List<String> imageUrls(long postId) throws ApiException {
        for (Post p : posts) {
            if (p.id == postId && p.imageUrls != null) {
                return new ArrayList<>(p.imageUrls);
            }
        }
        return new ArrayList<>();
    }

    @Override
    public byte[] fetchImage(String url) throws ApiException {
        sleep(120);
        int seed = Math.abs(url == null ? 0 : url.hashCode());
        BufferedImage img = new BufferedImage(480, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 시안의 올리브·녹색 범위 안에서만 색을 고른다.
        float hue = 0.12f + (seed % 40) / 400f;
        Color a = Color.getHSBColor(hue, 0.22f, 0.94f);
        Color b = Color.getHSBColor(hue + 0.03f, 0.38f, 0.74f);
        g.setPaint(new GradientPaint(0, 0, a, 480, 360, b));
        g.fillRect(0, 0, 480, 360);
        g.setColor(new Color(255, 255, 255, 110));
        g.fillOval(300, 60, 120, 120);
        g.fillRoundRect(60, 200, 240, 110, 24, 24);
        g.dispose();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new ApiException("이미지를 만들지 못했습니다.", e);
        }
    }

    // ------------------------------------------------------------------
    // F-05 실시간 연결 — 저장된 메시지를 그대로 되돌려 준다.
    // ------------------------------------------------------------------

    @Override
    public ChatSocket openSocket(ChatSocket.Listener listener) {
        MockChatSocket socket = new MockChatSocket(listener);
        synchronized (sockets) {
            sockets.add(socket);
        }
        return socket;
    }

    private void closeAllSockets() {
        synchronized (sockets) {
            for (MockChatSocket s : new ArrayList<>(sockets)) {
                s.close();
            }
            sockets.clear();
        }
    }

    /** 목업 소켓. 보낸 메시지를 서버처럼 저장한 뒤 되돌려 준다. */
    private final class MockChatSocket implements ChatSocket {

        private final ChatSocket.Listener listener;
        private volatile boolean open;

        MockChatSocket(ChatSocket.Listener listener) {
            this.listener = listener;
        }

        @Override
        public void connect() {
            open = true;
            SwingUtilities.invokeLater(() -> listener.onStateChanged(true, null));
        }

        @Override
        public boolean send(long chatRoomId, String content) {
            if (!open || Message.isBlank(content)) {
                return false;
            }
            try {
                Message saved = sendMessage(chatRoomId, content);
                SwingUtilities.invokeLater(() -> listener.onMessage(saved));
                return true;
            } catch (ApiException e) {
                SwingUtilities.invokeLater(() -> listener.onStateChanged(open, e.getMessage()));
                return false;
            }
        }

        @Override
        public void close() {
            open = false;
            synchronized (sockets) {
                sockets.remove(this);
            }
        }

        @Override
        public boolean isOpen() {
            return open;
        }
    }

    // ------------------------------------------------------------------
    // 내부 도우미
    // ------------------------------------------------------------------

    private void requireSession() throws ApiException {
        if (!Session.isLoggedIn()) {
            throw new ApiException(401, "UNAUTHORIZED", "세션이 만료되었습니다. 다시 로그인해 주세요.", null);
        }
    }

    private Post findPost(long postId) {
        for (Post p : posts) {
            if (p.id == postId) {
                return p;
            }
        }
        return null;
    }

    private ChatRoomInfo findRoom(long roomId) {
        for (ChatRoomInfo r : rooms) {
            if (r.chatRoomId == roomId) {
                return r;
            }
        }
        return null;
    }

    /** 마지막 메시지 미리보기를 갱신한다. */
    private void replaceRoom(ChatRoomInfo room, Message last) {
        int idx = rooms.indexOf(room);
        if (idx < 0) {
            return;
        }
        room.lastMessage = last.content;
        room.lastMessageAt = last.sentAt;
        rooms.set(idx, room);
    }

    /** 예시 채팅방의 뼈대. 나머지 값은 부른 쪽에서 채운다. */
    private static ChatRoomInfo room(long chatRoomId, long postId, String postTitle,
                                     long otherUserId, LocalDateTime createdAt) {
        ChatRoomInfo r = new ChatRoomInfo();
        r.chatRoomId = chatRoomId;
        r.postId = postId;
        r.postTitle = postTitle;
        r.otherUserId = otherUserId;
        r.otherUsername = otherUserId == DAO ? "dao" : "junseo";
        r.createdAt = createdAt;
        return r;
    }

    private String nameOf(long userId) {
        if (userId == ME) {
            return "siheun";
        }
        if (userId == DAO) {
            return "dao";
        }
        if (userId == JUNSEO) {
            return "junseo";
        }
        return "user" + userId;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------
    // 예시 데이터
    // ------------------------------------------------------------------

    private void seedUsers() {
        passwords.put("siheun", "password1");
        userIds.put("siheun", ME);
        passwords.put("dao", "password1");
        userIds.put("dao", DAO);
        passwords.put("junseo", "password1");
        userIds.put("junseo", JUNSEO);
    }

    private void seedPosts() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        long id = 1;

        Post airpods = post(id++, DAO, PostType.FOUND, "에어팟 프로 2", now.minusHours(1));
        airpods.category = Category.ELECTRONICS;
        airpods.place = PlaceGroup.LIBRARY.label;
        airpods.eventDate = today;
        airpods.features = "흰색 케이스, 오른쪽에 스티커";
        airpods.description = "도서관 3층 열람실 창가 자리에서 주웠습니다. 사무실에 맡겨 두었습니다.";
        airpods.imageUrls = new ArrayList<>(List.of("mock://image/airpods"));
        posts.add(airpods);

        Post wallet = post(id++, JUNSEO, PostType.LOST, "검정 반지갑", now.minusHours(3));
        wallet.category = Category.WALLET_BAG;
        wallet.place = PlaceGroup.STUDENT_HALL.label;
        wallet.eventDate = today.minusDays(1);
        wallet.features = "안에 학생증과 체크카드";
        wallet.description = "점심시간에 식당에서 잃어버렸습니다. 연락 주시면 사례하겠습니다.";
        posts.add(wallet);

        Post idCard = post(id++, DAO, PostType.FOUND, "학생증", now.minusHours(8));
        idCard.category = Category.CARD_ID;
        idCard.place = PlaceGroup.ENGINEERING_AI.label;
        idCard.eventDate = today.minusDays(2);
        idCard.features = "사진은 가렸습니다";
        idCard.description = "개인정보가 있어 사진은 가렸습니다. 이름 확인 후 돌려드리겠습니다.";
        idCard.imageUrls = new ArrayList<>(List.of("mock://image/idcard"));
        posts.add(idCard);

        Post umbrella = post(id++, ME, PostType.LOST, "파란 우산", now.minusDays(1));
        umbrella.category = Category.ETC;
        umbrella.place = PlaceGroup.HUMANITIES.label;
        umbrella.eventDate = today.minusDays(3);
        umbrella.features = "손잡이에 이름 적어둠";
        umbrella.description = "인문대 2층 강의실에 두고 나왔습니다.";
        posts.add(umbrella);

        // 날짜 미입력 — 기간을 지정한 검색에서는 제외된다(UC-03 A3).
        Post charger = post(id++, JUNSEO, PostType.FOUND, "노트북 충전기", now.minusDays(2));
        charger.category = Category.ELECTRONICS;
        charger.place = PlaceGroup.NATURAL_LIFE.label;
        charger.features = "65W USB-C, 흰색";
        charger.description = "자연과학대 3층 복도 콘센트에 꽂혀 있었습니다.";
        charger.imageUrls = new ArrayList<>(List.of("mock://image/charger"));
        posts.add(charger);

        Post book = post(id++, DAO, PostType.LOST, "전공 교재 (운영체제)", now.minusDays(4));
        book.category = Category.BOOK_STATIONERY;
        book.place = PlaceGroup.LIBRARY.label;
        book.eventDate = today.minusDays(10);
        book.features = "표지에 메모 많음";
        book.description = "도서관 반납대 근처에서 사라졌습니다.";
        posts.add(book);

        // 완료된 글 — 메인·검색에서 제외되지만 기존 채팅은 읽기 전용으로 남는다(R-15, R-20).
        Post mouse = post(id++, ME, PostType.FOUND, "무선 마우스", now.minusDays(6));
        mouse.category = Category.ELECTRONICS;
        mouse.place = PlaceGroup.ENGINEERING_AI.label;
        mouse.eventDate = today.minusDays(6);
        mouse.features = "로지텍, 회색";
        mouse.description = "주인을 찾아 돌려드렸습니다.";
        mouse.status = PostStatus.COMPLETED;
        posts.add(mouse);

        // 삭제된 글 — 목록·검색·상세에서 제외된다(R-24).
        Post tumbler = post(id++, JUNSEO, PostType.LOST, "텀블러", now.minusDays(8));
        tumbler.category = Category.ETC;
        tumbler.place = PlaceGroup.DORMITORY.label;
        tumbler.eventDate = today.minusDays(8);
        tumbler.features = "초록색";
        tumbler.description = "삭제된 게시글 예시입니다.";
        tumbler.deleted = true;
        posts.add(tumbler);
    }

    /** 예시 게시글의 뼈대. 나머지 값은 부른 쪽에서 채운다. */
    private Post post(long id, long authorId, PostType type, String title, LocalDateTime createdAt) {
        Post p = new Post();
        p.id = id;
        p.authorId = authorId;
        p.authorName = nameOf(authorId);
        p.type = type;
        p.title = title;
        p.createdAt = createdAt;
        return p;
    }

    /**
     * 조건에 맞는 글만 남기고 등록 시각 최신순으로 정렬한다.
     * 실제 서버가 하는 일을 목업에서 같은 기준으로 흉내 낸다.
     *
     * <p>완료·삭제 글은 제외하고(R-15), 기간을 지정하면 날짜가 없는 글도 제외한다(UC-03 A3).
     */
    private static List<Post> filterAndSort(PostSearchRequest req, List<Post> source) {
        String keyword = req.keyword() == null ? null : req.keyword().toLowerCase();
        LocalDate from = req.startDate();
        LocalDate to = req.endDate();

        List<Post> out = new ArrayList<>();
        for (Post p : source) {
            if (p.deleted || p.status != PostStatus.ACTIVE) {
                continue;
            }
            if (req.type() != null && p.type != req.type()) {
                continue;
            }
            if (!req.category().isAll() && p.category != req.category()) {
                continue;
            }
            if (!req.location().isAll() && !req.location().matches(p.place)) {
                continue;
            }
            if (from != null
                    && (p.eventDate == null || p.eventDate.isBefore(from) || p.eventDate.isAfter(to))) {
                continue;
            }
            if (keyword != null && !matchesKeyword(p, keyword)) {
                continue;
            }
            out.add(p);
        }
        out.sort(Comparator.comparing(
                (Post p) -> p.createdAt == null ? LocalDateTime.MIN : p.createdAt).reversed());
        return out;
    }

    /** 물품명·특징·상세 설명을 대소문자 구분 없이 부분 일치로 본다(R-09). */
    private static boolean matchesKeyword(Post p, String lowerKeyword) {
        return contains(p.title, lowerKeyword)
                || contains(p.features, lowerKeyword)
                || contains(p.description, lowerKeyword);
    }

    private static boolean contains(String field, String lowerKeyword) {
        return field != null && field.toLowerCase().contains(lowerKeyword);
    }

    /** 예시 대화를 넣고, 목록에 보일 마지막 메시지 미리보기까지 맞춘다. */
    private void seedMessages(ChatRoomInfo room, List<Message> list) {
        messages.put(room.chatRoomId, list);
        if (!list.isEmpty()) {
            Message last = list.get(list.size() - 1);
            room.lastMessage = last.content;
            room.lastMessageAt = last.sentAt;
        }
    }

    private void seedChats() {
        LocalDateTime now = LocalDateTime.now();

        // 진행 중인 글의 채팅 — 메시지를 주고받을 수 있다.
        ChatRoomInfo active = room(nextRoomId.getAndIncrement(), 1, "에어팟 프로 2",
                DAO, now.minusHours(1));
        rooms.add(active);
        List<Message> activeMessages = new ArrayList<>();
        activeMessages.add(new Message(nextMessageId.getAndIncrement(), active.chatRoomId, ME,
                "siheun", "안녕하세요, 혹시 오른쪽에 파란 스티커 붙어 있나요?", now.minusMinutes(40)));
        activeMessages.add(new Message(nextMessageId.getAndIncrement(), active.chatRoomId, DAO,
                "dao", "네 맞습니다. 케이스 뒷면에도 작은 흠집이 있어요.", now.minusMinutes(31)));
        activeMessages.add(new Message(nextMessageId.getAndIncrement(), active.chatRoomId, ME,
                "siheun", "제 것 같습니다. 언제 뵐 수 있을까요?", now.minusMinutes(20)));
        activeMessages.add(new Message(nextMessageId.getAndIncrement(), active.chatRoomId, DAO,
                "dao", "네, 오늘 오후 4시에 중앙도서관 1층에서 뵐까요?", now.minusMinutes(12)));
        seedMessages(active, activeMessages);

        // 완료된 글의 채팅 — 읽기 전용(R-20).
        ChatRoomInfo completed = room(nextRoomId.getAndIncrement(), 7, "무선 마우스",
                JUNSEO, now.minusDays(6));
        completed.postStatus = PostStatus.COMPLETED;
        rooms.add(completed);
        List<Message> completedMessages = new ArrayList<>();
        completedMessages.add(new Message(nextMessageId.getAndIncrement(), completed.chatRoomId,
                JUNSEO, "junseo", "마우스 혹시 밑면에 이니셜 있나요?", now.minusDays(6)));
        completedMessages.add(new Message(nextMessageId.getAndIncrement(), completed.chatRoomId,
                ME, "siheun", "네, J.S 라고 적혀 있습니다.", now.minusDays(6).plusMinutes(5)));
        completedMessages.add(new Message(nextMessageId.getAndIncrement(), completed.chatRoomId,
                JUNSEO, "junseo", "잘 받았습니다. 감사합니다!", now.minusDays(5)));
        seedMessages(completed, completedMessages);

        // 삭제된 글의 채팅 — 읽기 전용으로 보존(R-24).
        ChatRoomInfo deleted = room(nextRoomId.getAndIncrement(), 8, "텀블러",
                JUNSEO, now.minusDays(8));
        deleted.postDeleted = true;
        rooms.add(deleted);
        List<Message> deletedMessages = new ArrayList<>();
        deletedMessages.add(new Message(nextMessageId.getAndIncrement(), deleted.chatRoomId,
                ME, "siheun", "초록색 텀블러 혹시 뚜껑도 같이 있었나요?", now.minusDays(8)));
        deletedMessages.add(new Message(nextMessageId.getAndIncrement(), deleted.chatRoomId,
                JUNSEO, "junseo", "확인해 보겠습니다.", now.minusDays(7)));
        seedMessages(deleted, deletedMessages);
    }
}
