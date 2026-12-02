package losthub.core;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.Post;
import losthub.model.PostSearchRequest;

/**
 * 실제 서버와 HTTPS 로 통신하는 {@link ApiClient}. JDK 내장 {@code java.net.http} 만 쓴다.
 *
 * <p>로그인 뒤의 모든 요청에는 세션 ID 를 헤더로 실어 보낸다(보고서 7쪽 인증 공통 규칙).
 */
public final class HttpApiClient implements ApiClient {

    /** -Dlosthub.debug=true 로 켜면 서버가 준 원문을 콘솔에 찍는다. 문제를 볼 때만 쓴다. */
    private static final boolean DEBUG = "true".equalsIgnoreCase(System.getProperty("losthub.debug"));

    private static final String JSON_TYPE = "application/json; charset=utf-8";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final String baseUrl;
    private final HttpClient http;

    public HttpApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String baseUrl() {
        return baseUrl;
    }

    @Override
    public String describeTarget() {
        return baseUrl;
    }

    // ------------------------------------------------------------------
    // F-01 회원 인증
    // ------------------------------------------------------------------

    @Override
    public void signUp(String username, String password) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", AuthRules.normalize(username));
        body.put("password", password);
        send(request(Endpoints.SIGN_UP).header("Content-Type", JSON_TYPE).POST(json(body)).build());
    }

    @Override
    public Session login(String username, String password) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", AuthRules.normalize(username));
        body.put("password", password);
        String raw = send(request(Endpoints.LOGIN).header("Content-Type", JSON_TYPE).POST(json(body)).build());
        Session session = Session.fromJson(Json.asObject(Json.parse(raw)));
        if (session.sessionId() == null) {
            throw new ApiException("서버가 세션 정보를 주지 않았습니다.");
        }
        return session;
    }

    @Override
    public void logout() {
        try {
            send(request(Endpoints.LOGOUT).POST(HttpRequest.BodyPublishers.noBody()).build());
        } catch (ApiException ignored) {
            // 서버 세션 무효화에 실패해도 클라이언트 세션은 지운다(UC-01 S2).
        }
    }

    // ------------------------------------------------------------------
    // F-02 게시글 조회
    // ------------------------------------------------------------------

    @Override
    public List<Post> searchPosts(PostSearchRequest req) throws ApiException {
        StringBuilder q = new StringBuilder(Endpoints.POSTS);
        q.append('?');
        appendParam(q, "keyword", req.keyword());
        appendParam(q, "type", req.type() == null ? null : req.type().name());
        appendParam(q, "category", req.category().code());
        appendParam(q, "location", req.location().value());
        LocalDate from = req.startDate();
        LocalDate to = req.endDate();
        appendParam(q, "startDate", from == null ? null : from.toString());
        appendParam(q, "endDate", to == null ? null : to.toString());

        String raw = send(request(q.toString()).GET().build());
        List<Post> posts = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            posts.add(Post.fromJson(Json.asObject(o)));
        }
        // 사진은 글마다 요청이 한 번씩 더 드니 여기서 받지 않는다.
        // 카드가 화면에 걸린 뒤 imageUrls(id) 로 따로 채운다 — 목록이 바로 뜬다.
        return posts;
    }

    @Override
    public Post getPost(long postId) throws ApiException {
        String raw = send(request(Endpoints.post(postId)).GET().build());
        Post post = Post.fromJson(Json.asObject(Json.parse(raw)));
        fillImages(post);
        return post;
    }

    /**
     * 서버는 글 응답의 imageUrls 를 항상 빈 목록으로 준다.
     * 그래서 사진 목록 API(GET /posts/{id}/images)를 따로 불러 채운다. 실패하면 사진 없음으로 둔다.
     */
    @Override
    public List<String> imageUrls(long postId) throws ApiException {
        String raw = send(request(Endpoints.images(postId)).GET().build());
        List<String> urls = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            String url = Json.str(Json.asObject(o), "url");
            if (url != null) {
                urls.add(url);
            }
        }
        return urls;
    }

    private void fillImages(Post post) {
        try {
            post.imageUrls = imageUrls(post.id);
        } catch (ApiException | RuntimeException e) {
            // 사진을 못 가져와도 글은 보여 준다(기본 이미지 사용).
        }
    }

    private void fillImages(List<Post> posts) {
        posts.parallelStream().forEach(this::fillImages);
    }

    // ------------------------------------------------------------------
    // 게시글 등록·수정·완료·삭제, MY 페이지
    // ------------------------------------------------------------------

    @Override
    public Post createPost(Post draft, List<File> imageFiles) throws ApiException {
        String raw = send(request(Endpoints.POSTS).header("Content-Type", JSON_TYPE).POST(json(postBody(draft))).build());
        Post created = Post.fromJson(Json.asObject(Json.parse(raw)));
        uploadImages(created.id, imageFiles);
        return imageFiles == null || imageFiles.isEmpty() ? created : getPost(created.id);
    }

    @Override
    public Post updatePost(long postId, Post draft, List<String> keptImageUrls, List<File> newImages)
            throws ApiException {
        send(request(Endpoints.post(postId)).header("Content-Type", JSON_TYPE)
                .PUT(json(postBody(draft))).build());
        // 서버에 있는 사진 중 화면에서 남기지 않은 것만 삭제한다(저장 확정 때만 호출).
        Post current = getPost(postId);
        for (String url : current.imageUrls) {
            if (keptImageUrls == null || !keptImageUrls.contains(url)) {
                deleteImage(postId, url);
            }
        }
        uploadImages(postId, newImages);   // 삭제를 먼저 해야 사진 3장 제한에 걸리지 않는다
        return getPost(postId);
    }

    /** 사진 주소(/posts/1/images/7)의 끝 번호가 imageId 이다. */
    private void deleteImage(long postId, String url) throws ApiException {
        String imageId = url.substring(url.lastIndexOf('/') + 1);
        send(request(Endpoints.images(postId) + "/" + imageId).DELETE().build());
    }

    @Override
    public void completePost(long postId) throws ApiException {
        send(request(Endpoints.complete(postId)).POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    @Override
    public void deletePost(long postId) throws ApiException {
        send(request(Endpoints.post(postId)).DELETE().build());
    }

    @Override
    public List<Post> getMyPosts() throws ApiException {
        String raw = send(request(Endpoints.MY_POSTS).GET().build());
        List<Post> posts = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            posts.add(Post.fromJson(Json.asObject(o)));
        }
        fillImages(posts);
        return posts;
    }

    @Override
    public List<Post> getContactedPosts() throws ApiException {
        List<Post> posts = new ArrayList<>();
        for (ChatRoomInfo room : getChatRooms()) {
            boolean noMessage = room.lastMessage == null || room.lastMessage.isEmpty();
            if (!room.iAmInquirer || room.postDeleted || noMessage) {
                continue;
            }
            try {
                posts.add(getPost(room.postId));
            } catch (ApiException e) {
                if (e.statusCode() != 404) {
                    throw e;
                }
            }
        }
        return posts;
    }

    /** 글 입력값을 서버 JSON 이름(itemName, location …)으로 바꾼다. 비어 있는 선택 입력은 보내지 않는다. */
    private static Map<String, Object> postBody(Post p) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (p.type != null) {
            body.put("type", p.type.name());
        }
        body.put("itemName", p.title);
        if (p.category != null) {
            body.put("category", p.category.name());
        }
        if (p.place != null && !p.place.isEmpty()) {
            body.put("location", p.place);
        }
        if (p.eventDate != null) {
            body.put("eventDate", p.eventDate.toString());
        }
        body.put("features", p.features == null ? "" : p.features);
        body.put("description", p.description == null ? "" : p.description);
        return body;
    }

    /** 사진은 한 장씩 원본 그대로 올린다(서버는 multipart 를 받지 않는다). */
    private void uploadImages(long postId, List<File> files) throws ApiException {
        if (files == null) {
            return;
        }
        for (File file : files) {
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(file.toPath());
            } catch (IOException e) {
                throw new ApiException("사진 파일을 읽지 못했습니다: " + file.getName(), e);
            }
            String lower = file.getName().toLowerCase();
            String type = lower.endsWith(".png") ? "image/png" : "image/jpeg";
            HttpRequest req = request(Endpoints.images(postId))
                    .header("Content-Type", type)
                    .header("X-File-Name", asciiName(file.getName()))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    .build();
            send(req);
        }
    }

    /** 헤더에는 영문·숫자만 안전하다. 한글 파일명은 밑줄로 바꾼다. */
    private static String asciiName(String name) {
        StringBuilder sb = new StringBuilder();
        for (char c : name.toCharArray()) {
            sb.append(c >= 0x20 && c < 0x7f ? c : '_');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // F-04 채팅
    // ------------------------------------------------------------------

    @Override
    public ChatRoomInfo openChat(long postId) throws ApiException {
        String raw = send(request(Endpoints.openChatRoom(postId)).POST(HttpRequest.BodyPublishers.noBody()).build());
        return toRoomInfo(Json.asObject(Json.parse(raw)), null, new HashMap<>());
    }

    @Override
    public List<ChatRoomInfo> getChatRooms() throws ApiException {
        String raw = send(request(Endpoints.CHAT_ROOMS + "?limit=100").GET().build());
        Map<Long, Post> postCache = new HashMap<>();
        List<ChatRoomInfo> rooms = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            Map<String, Object> item = Json.asObject(o);
            Map<String, Object> room = item.get("room") instanceof Map ? Json.asObject(item.get("room")) : item;
            Map<String, Object> last = item.get("lastMessage") instanceof Map ? Json.asObject(item.get("lastMessage")) : null;
            rooms.add(toRoomInfo(room, last, postCache));
        }
        return rooms;
    }

    /** 서버의 방 정보(roomId, authorId, inquirerId …)에 글 제목·상대 정보를 채워 화면용으로 만든다. */
    private ChatRoomInfo toRoomInfo(Map<String, Object> room, Map<String, Object> last,
                                    Map<Long, Post> postCache) throws ApiException {
        ChatRoomInfo r = new ChatRoomInfo();
        r.chatRoomId = Json.num(room, "roomId", Json.num(room, "chatRoomId", 0));
        r.postId = Json.num(room, "postId", 0);
        long authorId = Json.num(room, "authorId", 0);
        long inquirerId = Json.num(room, "inquirerId", 0);
        long me = Session.currentUserId();
        r.iAmInquirer = inquirerId == me;
        r.otherUserId = r.iAmInquirer ? authorId : inquirerId;
        // 내가 문의자이면 상대는 글쓴이, 아니면 문의자. 이름이 없는 과거 회원만 대체 문구를 쓴다.
        String otherName = r.iAmInquirer
                ? Json.str(room, "authorUsername")
                : Json.str(room, "inquirerUsername");
        r.otherUsername = otherName != null ? otherName : "알 수 없는 사용자";
        r.createdAt = Json.dateTime(room, "createdAt");
        r.serverReadOnly = Json.bool(room, "readOnly", false);
        try {
            Post post = postCache.get(r.postId);
            if (post == null) {
                post = getPost(r.postId);
                postCache.put(r.postId, post);
            }
            if (post.title != null) {
                r.postTitle = post.title;
            }
            r.postStatus = post.status;
        } catch (ApiException e) {
            if (e.statusCode() != 404) {
                throw e;
            }
            r.postDeleted = true;   // 삭제된 글은 상세 조회가 거부된다.
        }
        if (last != null) {
            r.lastMessage = Json.str(last, "content");
            r.lastMessageAt = Json.dateTime(last, "createdAt");
            r.lastSenderId = Json.num(last, "senderId", 0); 
        }
        return r;
    }

    @Override
    public List<Message> getMessages(long chatRoomId) throws ApiException {
        String raw = send(request(Endpoints.messages(chatRoomId) + "?limit=100").GET().build());
        List<Message> messages = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            messages.add(Message.fromJson(Json.asObject(o)));
        }
        Collections.reverse(messages);   // 서버는 최신순으로 주므로 오래된 것부터 보이게 뒤집는다.
        return messages;
    }

    @Override
    public Message sendMessage(long chatRoomId, String content) throws ApiException {
        // 서버는 메시지 전송을 WebSocket 으로만 받는다.
        throw new ApiException(501, "WEBSOCKET_ONLY", "메시지는 실시간 연결로만 보낼 수 있습니다. 연결을 확인해 주세요.", null);
    }

    // ------------------------------------------------------------------
    // F-03 사진
    // ------------------------------------------------------------------

    @Override
    public byte[] fetchImage(String url) throws ApiException {
        if (url == null || url.trim().isEmpty()) {
            throw new ApiException("이미지 주소가 없습니다.");
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(absolute(url)))
                    .timeout(TIMEOUT)
                    .header(Endpoints.AUTH_HEADER, "Bearer " + Session.currentId())
                    .GET()
                    .build();
            HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() / 100 != 2) {
                throw new ApiException(res.statusCode(), null, "이미지를 불러오지 못했습니다.", null);
            }
            return res.body();
        } catch (IOException e) {
            throw new ApiException("이미지를 불러오지 못했습니다.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("이미지 불러오기가 중단되었습니다.", e);
        }
    }

    // ------------------------------------------------------------------
    // F-05 실시간 연결
    // ------------------------------------------------------------------

    @Override
    public ChatSocket openSocket(ChatSocket.Listener listener) {
        return new WebSocketChatSocket(http, socketBase(), listener);
    }

    /** https://서버 → wss://서버 (경로는 방마다 붙인다). */
    private String socketBase() {
        if (baseUrl.startsWith("https://")) {
            return "wss://" + baseUrl.substring("https://".length());
        }
        if (baseUrl.startsWith("http://")) {
            return "ws://" + baseUrl.substring("http://".length());
        }
        return baseUrl;
    }

    // ------------------------------------------------------------------
    // 공통
    // ------------------------------------------------------------------

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Accept", "application/json");
        String sessionId = Session.currentId();
        if (sessionId != null) {
            b.header(Endpoints.AUTH_HEADER, "Bearer " + sessionId);
        }
        return b;
    }

    private static HttpRequest.BodyPublisher json(Map<String, Object> body) {
        return HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8);
    }

    /** 요청을 보내고 본문을 돌려준다. 2xx 가 아니면 {@link ApiException}. */
    private String send(HttpRequest request) throws ApiException {
        HttpRequest withType = request;
        try {
            HttpResponse<String> res = http.send(withType, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (DEBUG) {
                String body = res.body() == null ? "" : res.body();
                System.out.println("[LostHub] " + request.method() + " " + request.uri()
                        + " → " + res.statusCode() + " "
                        + (body.length() > 1200 ? body.substring(0, 1200) + "…(생략)" : body));
            }
            if (res.statusCode() / 100 == 2) {
                return res.body();
            }
            throw toException(res.statusCode(), res.body());
        } catch (IOException e) {
            throw new ApiException("서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("요청이 중단되었습니다.", e);
        }
    }

    private static ApiException toException(int status, String body) {
        String message = null;
        String code = null;
        if (body != null && !body.trim().isEmpty()) {
            try {
                Map<String, Object> m = Json.asObject(Json.parse(body));
                message = Json.str(m, "message");
                code = Json.str(m, "code");
                if (message == null) {
                    message = Json.str(m, "error");
                }
            } catch (RuntimeException ignored) {
                message = body.length() > 200 ? body.substring(0, 200) : body;
            }
        }
        if (message == null) {
            message = defaultMessage(status);
        }
        return new ApiException(status, code, message, null);
    }

    private static String defaultMessage(int status) {
        switch (status) {
            case 400:
                return "입력한 내용을 다시 확인해 주세요.";
            case 401:
                return "세션이 만료되었습니다. 다시 로그인해 주세요.";
            case 403:
                return "이 작업을 할 권한이 없습니다.";
            case 404:
                return "요청한 내용을 찾을 수 없습니다.";
            case 409:
                return "이미 사용 중인 값입니다.";
            default:
                return "요청을 처리하지 못했습니다. (오류 " + status + ")";
        }
    }

    /** 응답이 배열이면 그대로, {"items":[...]} 또는 {"data":[...]} 꼴이면 그 안을 쓴다. */
    private static List<Object> itemsOf(Object parsed) {
        if (parsed instanceof List) {
            return Json.asArray(parsed);
        }
        Map<String, Object> m = Json.asObject(parsed);
        for (String key : new String[] {"items", "data", "content", "posts", "rooms", "messages", "images"}) {
            if (m.get(key) instanceof List) {
                return Json.asArray(m.get(key));
            }
        }
        return new ArrayList<>();
    }

    private void appendParam(StringBuilder sb, String name, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        if (sb.charAt(sb.length() - 1) != '?') {
            sb.append('&');
        }
        sb.append(name).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    /** 상대 경로로 온 이미지 주소를 서버 주소 기준으로 바꾼다. */
    private String absolute(String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return baseUrl + (url.startsWith("/") ? url : "/" + url);
    }
}
