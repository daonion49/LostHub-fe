# LostHub 프론트 — 담당 2 화면

## 실행
- Mac/Linux: `./run.sh`  /  Windows: `run.bat`
- 열리는 창은 개발용 임시 틀(`dev/DevMain`). 홈 화면의 버튼으로 각 화면과 팝업을 열어 볼 수 있음.
- 현재는 가짜 서버로 동작하는 화면 확인용이며, 실제 서버 연결은 아직 없음. 등록·수정·완료·삭제는 프로그램을 켜 둔 동안만 유지
- 자체 점검: `java -cp out losthub.dev.SelfTest` (사진 검사·완료/삭제 규칙 17항목)

## 폴더
```
src/losthub/
  model/    Post, PostForm, PostType, PostStatus, Category, Places      (데이터 상자)
  api/      ApiClient(서버 창구), FakeApiClient(가짜), Api, Session, ApiException
  ui/
    Navigator.java        화면 이동 약속 (담당 1이 실제 구현)
    common/               Theme, 버튼·배지·카드·입력칸, Popup/Popups(팝업 11종), Async
    post/                 PostDetailPanel(4·9·11), PostFormPanel(5·6·수정), PhotoPicker
    my/                   MyPagePanel(8)
  dev/      DevMain(임시 틀), ShotTool(캡처), SelfTest(점검)
```

## 파트 합칠 때 (겹치는 부분)
| 항목 | 지금 | 합칠 때 |
|---|---|---|
| `Navigator` | 인터페이스만 있음 | 담당 1의 화면 전환 장치가 구현. |
| `Theme` | `ui/common/Theme` | 한쪽으로 통일 (색상값은 Figma와 동일) |
| `PostCard` | `ui/common/PostCard` | 메인·검색 결과 카드와 하나로 통일 |
| `Session` | `api/Session` | 담당 1의 로그인 세션 보관과 통합 |
| `ApiClient` | 인터페이스 + Fake | 서버 통신 모듈이 이 인터페이스를 구현하고 `Api.use(...)`로 교체 |
| 팝업 | `Popups` 11종 전부 | ①②③⑧은 담당 1 화면에서 `Popups.loginFailed(this)` 식으로 호출 |

## 화면에서 서버 호출하는 방법
```java
Async.run(() -> Api.get().getPost(id),      // 서버에 부탁 (화면이 멈추지 않게 뒤에서 실행)
          post -> 화면에 그리기,             // 성공 (화면 담당 스레드에서 실행)
          e -> Popups.handle(this, e, 다시시도, nav));   // 실패: 종류에 맞는 팝업 ⑨⑩⑪
```

## 서버에게 필요한 API — 담당 2 화면 기준
- 게시글 상세 조회 (없거나 삭제됐으면 NOT_FOUND)
- 게시글 등록 / 수정 (사진 포함: 유지할 기존 사진 주소 + 새 사진 파일)
- 완료 처리, 소프트 삭제
- **내가 등록한 글 목록** (MY 탭 1) 
- **내가 연락한 글 목록** (MY 탭 2, 채팅방이 있는 글) 
- 사진 조회 (주소로 이미지 받기)
- 사진 규칙은 서버 검증과 반드시 같게: JPG·JPEG·PNG, 최대 3장, 장당 5MB

## 임의로 정한 부분 (확인 필요)
1. **수정 화면**: 등록 화면 재사용. 제목 "주운 물건 수정"/"잃어버린 물건 수정", 버튼 "수정하기". 습득/분실 구분은 바꿀 수 없음.
2. **장소 목록** (`model/Places`): 단과대 단위 15개
3. **날짜 드롭다운**: 오늘부터 60일 전까지(미래 날짜 선택 불가)
4. **사진 미리보기**: 선택한 사진 썸네일 + ×(빼기) 버튼을 점선 상자 안에 추가
5. 삭제 후 이동: `nav.goBack()`. 완료 처리 후에는 같은 화면에서 완료 상태로 다시 그림.
