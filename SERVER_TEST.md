# 서버 연결 시험 버전 (test only)

시은 님의 fe1 파일(core/, model/, ui/screen/ChatScreen)을 서버 규칙에 맞게 고친 **시험용**입니다.
main 에 바로 합치지 말고, 실행해 보고 팀과 상의한 뒤 반영하세요.

## 실행
- 목업(서버 없이): `run.bat`
- 실제 서버: `run-server.bat`  (서버 주소가 안에 들어 있음)
- 서버 없이 프로토콜만 점검: `python3 tools/fake_server.py 8099` 후
  `java -cp out losthub.dev.ServerLinkCheck http://127.0.0.1:8099` (15개 항목 모두 통과 확인함)

## 바뀐 점
- core/Endpoints: 서버 경로로 교체 (/auth/signup, /posts, /posts/mine, /chat-rooms, /ws/chat-rooms/{방번호})
- core/HttpApiClient: 로그인 키를 `Authorization: Bearer ...` 로 전송, 글 등록/수정/완료/삭제/내 글/연락한 글 연결,
  사진은 글 등록 뒤 한 장씩 원본으로 업로드, 채팅방은 서버 응답(roomId, authorId, inquirerId)을 화면용으로 조립
- core/WebSocketChatSocket: 방마다 연결, 헤더 인증, SEND_MESSAGE / MESSAGE_CREATED / ERROR
- ApiException: 401 만 세션 만료로 처리 (403 은 "권한 없음")
- Json.dateTime: 서버의 UTC 시각(Z)을 내 컴퓨터 시간으로 변환
- Message / ChatRoomInfo / ChatSocket / ChatScreen: 서버 필드 이름과 방 입장(joinRoom) 대응

## 서버 쪽 한계 (백엔드에 물어볼 것)
1. 사진 삭제 API 없음 → 수정 화면에서 기존 사진을 빼도 서버에는 남음
2. 글 응답에 작성자 이름 없음 (authorId 만) → 작성자 이름 표시 불가
3. 채팅방에 상대 아이디 없음 → 상대 이름은 "상대"로 표시
4. 메시지 전송은 WebSocket 만 가능 (연결이 끊기면 전송 불가)
5. category 값 형식(ELECTRONICS 등)이 서버에서 검증되는지 확인 필요
6. 장소 목록(11개 vs 15개)은 서버가 검증하지 않는 문자열로 보임 — 팀에서 통일 필요

주의: 로그인 키(sessionId)는 비밀번호와 같으니 화면 캡처/채팅에 올리지 마세요.
