# new 브랜치 — fe1 + fe2 합친 결과

`fe1`(황시은: 기반·탐색·채팅)과 `fe2`(강다언: 상세·등록·수정·MY·팝업)를 합친 브랜치입니다.
한 창에서 두 파트가 **같은 데이터**를 보고 돌아갑니다.

## 실행

```powershell
.\build.ps1 -Run
```

목업 모드로 뜹니다. `siheun / password1` 로 로그인하면 메인 → 상세 → 채팅 → MY 페이지 →
글 등록까지 이어집니다.

점검 도구는 두 벌 다 남겨 두었습니다.

```powershell
java -cp out losthub.dev.SelfTest
```

```powershell
java -cp out losthub.dev.PostSelfTest
```

## 어떻게 이었나

| 이은 곳 | 방법 |
|---|---|
| 화면 이동 | `AppFrame` 이 `Nav`(fe1)와 `Navigator`(fe2)를 **둘 다 구현**합니다. 팀원 패널은 생성자에 `this` 를 그대로 받습니다 |
| 팀원 패널 끼우기 | `ui/screen/PanelScreen` 이 `JPanel` 을 `Screen` 으로 감쌉니다. 패널 코드는 고치지 않았습니다 |
| 서버 모듈 | `api/ApiBridge` 가 `losthub.api.ApiClient` 요청을 `losthub.core.Api` 로 넘깁니다. `App` 이 시작할 때 `Api.use(new ApiBridge())` 로 끼웁니다 |
| 세션 | 로그인·로그아웃 때 `core.Session` 과 `api.Session` 을 함께 맞춥니다 |

덕분에 **가짜 서버가 하나**가 되었습니다. 메인에서 본 글이 MY 페이지·상세에서도 같은 글입니다.

## 합치면서 고친 것

- **장소 목록을 보고서 11종으로 통일**했습니다. 등록 화면이 쓰던 15종 목록을 없애고
  검색 필터와 같은 목록을 쓰게 했습니다

- `core/ApiClient` 에 팀원 화면이 쓰는 작업 6개를 추가하고 목업·HTTP 양쪽에 구현했습니다
  (`createPost`, `updatePost`, `completePost`, `deletePost`, `getMyPosts`, `getContactedPosts`)
- MY 페이지는 **로그인한 뒤에** 만들도록 바꿨습니다. 전에는 시작하자마자 만들어져 조회가 거부됐습니다
- 등록 화면 카테고리 목록에서 검색 전용 `Category.ALL`(전체)을 뺐습니다
- 이름이 겹친 점검 도구는 팀원 것을 `PostSelfTest` · `PostShotTool` 로 바꿔 둘 다 남겼습니다

## 충돌 처리

`git merge` 충돌 7건은 모두 아래와 같이 정리했습니다.

| 파일 | 처리 |
|---|---|
| `model/Post.java` | fe1 것 (fe2 필드 + `createdAt`·`deleted`·`placeDetail`) |
| `model/PostType.java` · `PostStatus.java` | fe1 것 (내용 동일, `from()` 만 더 있음) |
| `model/Category.java` | fe1 것 (fe2 6종 + 검색 전용 `ALL`) |
| `.gitignore` | fe1 것 (fe2 내용 포함) |
| `dev/SelfTest.java` · `dev/ShotTool.java` | fe1 것을 두고, fe2 것은 이름을 바꿔 함께 보존 |

## 아직 남은 일

1. ~~장소 목록이 두 벌~~ → **정했습니다(2026-12-01, 보고서 11쪽의 11종).**
   `Places.ALL` 이 `PlaceGroup` 의 라벨을 그대로 가져가도록 바꿔서, 이제 목록은
   `model/PlaceGroup` **한 곳에서만** 관리합니다. 등록 화면 드롭다운과 검색 필터가 같은 값을 씁니다.
   목록을 바꾸려면 `PlaceGroup` 만 고치면 됩니다.
2. **사진 업로드**는 실제 서버 연결이 비어 있습니다. `HttpApiClient.uploadImages()` 에 자리만 있고,
   방식(multipart 등)을 백엔드와 정해야 합니다. 목업에서는 가짜 주소를 만들어 둡니다.
3. **백엔드에 요청할 것** — 게시글 응답에 `createdAt` 과 `deleted`(또는 `deletedAt`),
   그리고 `GET /api/posts/mine`, `GET /api/posts/contacted`, `POST /api/posts/{id}/complete`.
4. **남은 중복** — 지금은 급하지 않습니다.
   | 역할 | fe1 | fe2 | 상태 |
   |---|---|---|---|
   | 색 | `ui/Theme` | `ui/common/Theme` | **정리됨** — `ui/Theme` 이 `common/Theme` 값을 가져다 씀 |
   | 세션 | `core/Session` | `api/Session` | **정리됨** — `api/Session` 이 `core/Session` 을 읽음 |
   | 게시글 상세 | (삭제) | `ui/post/PostDetailPanel` | **정리됨** — fe2 것만 씀 |
   | 팝업 | `ui/Dialogs` | `ui/common/Popups` | **정리됨** — 화면은 모두 `Popups` 사용 (`Dialogs` 는 남아 있으나 미사용) |
   | 배지·카드·비동기 | `ui/comp/*` | `ui/common/*` | 그대로 — 각자 쓰는 화면이 달라 문제없음 |

## 확인한 것

- 83개 파일 전체 컴파일, 경고 없음(Swing serial 제외)
- `SelfTest` 32항목 통과, `PostSelfTest` 17항목 통과
- 한 창에서 로그인 → 메인 → 검색 → 상세 → 채팅 → MY 페이지 → 글 등록까지 열리는 것을 캡처로 확인
