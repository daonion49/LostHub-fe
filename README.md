# LostHub-fe

소프트웨어시스템 설계 팀 프로젝트 프론트 저장소입니다. (Java Swing 클라이언트)

## 실행 방법

JDK 17 이상이 필요합니다. 외부 라이브러리는 쓰지 않습니다 — HTTP·WebSocket 은 JDK 내장
`java.net.http`, JSON 은 직접 만든 `losthub.core.Json` 을 씁니다.

```powershell
.\build.ps1 -Run
```

서버 없이 **목업 모드**로 뜹니다. 예시 계정은 `siheun / password1` 입니다.

백엔드가 준비되면 주소만 넘기면 실제 서버에 붙습니다.

```powershell
.\build.ps1 -Run -Server https://서버주소
```

| 설정 | 설명 |
| --- | --- |
| `-Dlosthub.server=<주소>` | 서버 주소. 주면 실제 서버에 접속한다 |
| `-Dlosthub.mock=true` | 주소를 줘도 목업 모드로 강제한다 |

## 자체 점검

화면을 띄우지 않고 규칙을 확인합니다(검색·필터·정렬, 채팅 생성과 읽기 전용, 회원 입력 규칙 32항목).

```powershell
java -cp out losthub.dev.SelfTest
```

화면을 차례로 띄우며 PNG 로 저장합니다(보고서 캡처용).

```powershell
java -cp out losthub.dev.ShotTool shots
```

## 폴더 구조

```
src/losthub/
  App.java              프로그램 시작점
  core/                 서버 통신과 세션
    Api                 쓰고 있는 ApiClient 하나를 보관 (설정에 따라 실제/목업 선택)
    ApiClient           통신 인터페이스 (F-01·F-02·F-04·F-05 의 클라이언트 쪽)
    HttpApiClient       실제 서버 (HTTPS)
    MockApiClient       서버 없이 쓰는 메모리 구현 + 예시 데이터
    ChatSocket          실시간 채팅 연결 인터페이스
    WebSocketChatSocket java.net.http.WebSocket 구현 (끊기면 3회 재연결)
    Endpoints           서버 경로 모음 — 백엔드와 경로가 다르면 이 파일만 고친다
    Session             세션 ID 보관 (메모리에만, 파일 저장 안 함)
    AuthRules           아이디·비밀번호 입력 규칙 (R-01)
    Json                최소 JSON 파서/작성기
  model/                Post, Message, ChatRoomInfo, 검색 조건, 열거형
  dev/                  SelfTest(규칙 점검), ShotTool(화면 캡처)
  ui/                   공통 화면 틀
    AppFrame            상단 바 + 화면 전환(CardLayout), 세션 만료 처리
    TopBar, Theme, Nav, Screen, Async, Dialogs
    comp/               카드·칩·배지·버튼·입력칸·말풍선 등 공통 조각
    screen/             각 화면
```

## 담당 범위 (황시은)

| 항목 | 위치 | 관련 요구사항 |
| --- | --- | --- |
| 공통 화면 틀 (색상·글꼴, 상단 바, 화면 전환) | `ui/Theme`, `ui/TopBar`, `ui/AppFrame` | — |
| ApiClient, 로그인 세션 보관 | `core/*` | R-03, 인증 공통 규칙 |
| 로그인·회원가입 화면 | `ui/screen/LoginScreen`, `SignUpScreen` | R-01, R-02 |
| 게시글 카드 목록과 이미지 표시 | `ui/comp/PostCard`, `PostCardList`, `ImageLoader` | R-13 |
| 메인 화면 (카테고리 칩) | `ui/screen/MainScreen` | R-08, R-15 |
| 검색 결과 화면 (두 구역, 탭) | `ui/screen/SearchScreen`, `ui/comp/PostSectionList` | R-09, R-11, R-12 |
| 검색 필터 선택·초기화 | `ui/comp/SearchFilterPanel` | R-10 |
| 채팅 목록과 채팅방 화면 | `ui/screen/ChatScreen`, `ui/comp/ChatRoomRow`, `ChatBubble` | R-16, R-18, R-19 |
| WebSocket 연결, 실시간 송수신, 빈 메시지 차단 | `core/WebSocketChatSocket`, `ChatScreen` | R-17 |
| 완료·삭제된 글의 읽기 전용 채팅 | `model/ChatRoomInfo`, `ChatScreen` | R-20 |

### 팀원(강다언) 담당 화면 자리

`ui/screen/PlaceholderScreen` 이 자리만 잡아 두었습니다. 아래 화면을 만들어
`AppFrame` 에 등록하면 교체됩니다.

- 게시글 등록·수정 (UC-02, R-04~R-07) — `Nav.showPostForm(PostType)` 으로 들어옵니다
- MY 페이지 (UC-06, R-25~R-27) — `Nav.showMyPage()` 로 들어옵니다
- 게시글 상세의 작성자 관리 버튼(수정·완료·삭제) — `ui/screen/PostDetailScreen` 에 추가하면 됩니다
  (현재는 조회와 '채팅으로 문의하기'까지만 있습니다)

## 백엔드와 맞춰야 할 것

`core/Endpoints` 에 가정해 둔 경로와 `core/*` 에서 읽는 필드 이름입니다. 실제 서버와 다르면
그 파일만 고치면 화면은 건드릴 필요가 없습니다.

| 기능 | 경로 |
| --- | --- |
| 회원가입 | `POST /api/auth/signup` `{username, password}` |
| 로그인 | `POST /api/auth/login` → `{sessionId, userId, username}` |
| 로그아웃 | `POST /api/auth/logout` |
| 게시글 검색 | `GET /api/posts?keyword=&type=&category=&location=&startDate=&endDate=` |
| 게시글 상세 | `GET /api/posts/{postId}` |
| 채팅방 열기 | `POST /api/chats` `{postId}` |
| 대화 목록 | `GET /api/chats` |
| 과거 메시지 | `GET /api/chats/{chatRoomId}/messages` |
| 메시지 전송(대체 경로) | `POST /api/chats/{chatRoomId}/messages` `{chatRoomId, content}` |
| 실시간 채팅 | `WS /ws/chat?sessionId=...` |

- 세션은 `X-Session-Id` 헤더로 보냅니다.
- 오류 응답은 `{"message": "...", "code": "..."}` 를 읽습니다. 401/403 이면 재로그인을 요구합니다.
- WebSocket 수신은 `MessageResponse` 그대로이거나 `{"data": {...}}` 형태 둘 다 처리합니다.
