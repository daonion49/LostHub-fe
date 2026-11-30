# fe1 + fe2 합쳐서 돌려 본 결과 (시험용)

fe1(`LostHub-fe-fe1.zip`) 위에 fe2 코드를 얹고, 둘을 이어 붙여서 목업 모드로 실행·점검한 버전.
**fe1과 fe2의 원래 화면 코드는 거의 그대로**이고, 이어 붙이는 부분만 새로 만들거나 고쳤음.

## 실행
- Windows: `run.bat`  /  Mac·Linux: `./run.sh`  (JDK 17 이상)
- 서버 없이 목업으로 켜짐. 로그인: `siheun` / `password1`
- 점검: `java -cp out losthub.dev.SelfTest` (fe1 33항목), `java -cp out losthub.dev.Fe2SelfTest` (fe2 17항목)
- 화면 캡처: `java -cp out losthub.dev.MergeCheck shots`

## 확인한 것
- 전체 컴파일 통과 (JDK 17, 외부 라이브러리 없음)
- fe1 SelfTest, fe2 SelfTest 모두 통과
- 목업 모드로 메인 → 상세 → MY → 등록(습득/분실) → 수정 화면 이동, 화면 정상 표시
- 등록 → 메인 목록에 보임 → 수정(사진 빼기, 종류 유지) → 완료(메인에서 빠짐, 수정 거부) → 삭제(404) 동작
- 남의 글 완료 처리 거부, 채팅방 열기, 서버 오류 → fe2 팝업 종류 변환(404→⑪, 세션 없음→⑩)

## 아직 안 된 것 (실제 서버 연동)
`HttpApiClient` 의 등록·수정·완료·삭제·내가 등록한 글·내가 연락한 글은 **서버 명세가 와야** 채울 수 있음.
지금은 호출하면 "아직 서버 명세와 연결하지 않았습니다"(501) 로 응답함. 명세가 오면 이 6개 메서드만 채우면 됨.

## 합치면서 바꾼 것

### 새로 만든 파일
| 파일 | 역할 |
|---|---|
| `api/CoreBridgeApiClient.java` | fe2 화면이 부르는 `api.ApiClient` 를 fe1 의 `core.Api` 로 이어 주는 다리. 예외 종류도 변환 |
| `ui/PanelScreen.java` | fe2 의 JPanel 화면을 fe1 의 `Screen` 틀에 끼우는 얇은 포장 |
| `dev/MergeCheck.java` | 합친 앱을 띄워 화면 이동을 확인하고 PNG로 저장하는 도구 |
| `dev/Fe2SelfTest.java` | fe2 의 `SelfTest` 를 이름만 바꿔 둠 (fe1 에도 `dev/SelfTest` 가 있어서 겹쳤음) |

### 고친 파일
| 파일 | 바꾼 내용 |
|---|---|
| `core/ApiClient.java` | fe2 가 쓰는 6개 메서드 추가 (`createPost`, `updatePost`, `completePost`, `deletePost`, `getMyPosts`, `getContactedPosts`) |
| `core/MockApiClient.java` | 위 6개를 메모리로 구현 (등록·수정·완료·삭제·MY 목록, 완료되면 채팅방도 읽기 전용) |
| `core/HttpApiClient.java` | 위 6개를 아직 연결 안 됨(501)으로 비워 둠 |
| `ui/AppFrame.java` | `Navigator` 도 함께 구현. 자리표시 화면을 fe2 화면(상세·등록·수정·MY)으로 교체. 등록·수정 화면은 뒤로 가기 기록에 안 남김 |
| `App.java` | 시작할 때 `Api.use(new CoreBridgeApiClient())` 한 줄 추가 |
| `model/Places.java` | 장소 목록을 검색 필터(`PlaceGroup`)와 같은 11종으로 통일 (아래 참고) |
| `ui/my/MyPagePanel.java`, `ui/post/PostDetailPanel.java` | 로그인한 사람을 `api.Session` 대신 `core.Session` 에서 읽도록 한 줄씩 변경 |

### 충돌 처리
- `model/Post`, `PostType`, `PostStatus`, `Category`, `.gitignore` : fe1 것 사용 (fe1 메모 `MERGE_NOTES.md` 대로)
- `dev/SelfTest`, `dev/ShotTool` : **fe1 것 사용** — 메모에 없었지만 fe1·fe2 양쪽에 같은 경로로 있어서 git 에서도 충돌함 (fe2 SelfTest 는 `Fe2SelfTest` 로 이름 변경)

## 정해야 할 것
1. **장소 목록 (11종 vs 15종)** — 시은 님 의견은 보고서 11쪽의 11종. 이 시험 버전은 11종으로 맞춰 둠.
   fe2 의 `Places.java` 만 바꾸면 되고, 15종으로 가려면 이 파일 변경을 되돌리고 fe1 `PlaceGroup` 을 고치면 됨.
2. **백엔드에 요청**: 게시글 응답에 `createdAt`, `deleted`(또는 `deletedAt`) 포함, 장소 전달 형식(문자열/코드)
3. **서버 명세 오면**: 위 6개 API 의 경로·사진 업로드 방식을 `HttpApiClient` / `Endpoints` 에 반영

## 나중에 정리할 것 (지금은 둘 다 있어도 동작에는 문제 없음)
- 겹치는 이름: `ui/Theme` ↔ `ui/common/Theme`, `ui/comp/Badge` ↔ `ui/common/Badge`, `ui/Dialogs` ↔ `ui/common/Popups`, `ui/Async` ↔ `ui/common/Async`, `ui/comp/PostCard` ↔ `ui/common/PostCard`
- `api/Api`, `api/Session`, `api/FakeApiClient` 는 `dev/DevMain`(fe2 단독 확인용)만 쓰게 됨. 실제 앱 흐름은 `core/*` 를 씀.
