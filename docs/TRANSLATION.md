# WorldViewer 번역 기능

현재 `0.1.41-dev` 코드 기준이다. 이 문서는 앱에서 번역을 요청하고 읽는 방법과 데이터가 이동하는 경로를 설명한다. 서비스의 가격·할당량·번역 품질은 여기서 보증하지 않는다.

## 두 가지 번역 흐름

| | 선택 구간의 뜻 | 현재 회차 AI 번역 |
| --- | --- | --- |
| 시작 | 독서 화면에서 원문 선택 → `뜻` → `Azure 번역` | 독서 화면 → `도구` → `현재 회차 AI 번역 (DeepSeek)` |
| 전송 범위 | 선택한 텍스트만 | 현재 EPUB 목차 장 또는 TXT 자동 목차 회차의 원문 |
| 제공처 | 사용자 Azure Translator 자격 증명. 설정 전에는 MyMemory 짧은 번역 선택 가능 | 사용자가 요청할 때 입력한 DeepSeek API 키 |
| 최대 입력 | Azure: Unicode 문자 50,000개. MyMemory: UTF-8 500바이트 | 회차 전체 15,000 UTF-16 단위. 초과 시 잘라 보내지 않고 거부 |
| 결과 저장 | 자동 저장하지 않음. 원문이 200 UTF-16 단위 이하일 때 `뜻 추가`를 누르면 사용자 뜻으로 저장 | 성공한 응답을 회차별 파일에 저장하고 본문에 바로 표시. 수동 백업 및 로그인 시 계정 동기화 대상 |
| 읽는 곳 | 요청 결과창, 사용자가 뜻으로 저장한 경우 해당 원문 | 중국어 문장 아래의 한국어, 독서 도구의 `저장한 회차 번역`, 책장의 `저장 번역 보기` |

선택·스크롤·책 열기만으로 번역 API를 호출하지 않는다. 기본 독서는 계정이나 네트워크 없이 작동한다. 병음은 번역 결과가 아니라 별도의 원문 발음 표시다.

## 선택 구간의 뜻

1. 중국어 원문을 선택하고 `뜻`을 누른다. 먼저 저장된 사용자 뜻을 보여 준다.
2. `Azure 번역`을 명시적으로 누르면, 자격 증명이 있을 때 선택문만 Azure 공용 번역 주소에 보낸다. 처음 사용하면 본인의 Key1과 지역을 입력한다. 이 값은 Android Keystore 키로 암호화해 앱에 보관하며 수동 백업과 계정 동기화에는 넣지 않는다.
3. Azure를 설정하지 않았고 선택문이 짧으면 `MyMemory 짧은 번역`을 고를 수 있다. 첫 전송 전에 안내를 보여 주며, 사용자가 계속할 때만 선택문을 보낸다. MyMemory에는 별도 API 키를 보관하지 않는다.
4. 결과창은 원문·한국어 결과·제공처를 구분해 보여 준다. 짧은 선택문에서 `뜻 추가`를 누르면 사용자 뜻으로 저장한다. 긴 선택문은 번역 결과만 볼 수 있다. 선택이 바뀌거나 요청을 취소하면 오래된 결과를 새 선택에 적용하지 않는다.

Azure 성공 요청의 계량 글자 수는 이 앱의 월별 참고 사용량으로 기록한다. 그 수치는 Azure 계정 전체의 실제 잔여 한도가 아니다. 실패한 네트워크 요청은 저장된 뜻과 오프라인 독서를 막지 않는다.

## 현재 회차 AI 번역

```mermaid
flowchart LR
  A[현재 읽는 위치] --> B[EPUB 목차 또는 TXT 자동 목차에서 회차 경계 찾기]
  B --> C[원문 범위와 길이 확인]
  C --> D[API 키 입력과 전송 확인]
  D --> E[DeepSeek에 문장 구간 묶음 요청]
  E --> F[응답 개수와 내용 검증]
  F --> G[기기 파일에 저장]
  G --> H[원문 아래 표시와 저장 번역 보기]
  G --> I[로그인 중이면 Supabase 업로드 시도]
```

1. 현재 위치가 속한 회차를 고른다. EPUB은 저장된 목차를 사용하고, TXT는 `제…장/회` 같은 자동 감지 제목을 사용한다. 목차가 없거나 현재 위치가 첫 회차 앞이거나 경계가 잘못되면 요청하지 않는다.
2. 회차 원문 전체를 읽어 길이를 확인한다. 15,000 UTF-16 단위를 넘는 회차는 일부만 임의로 보내지 않는다. 키 입력 뒤 전송 확인창에 회차 제목, 원문 길이, 시작·끝 일부를 보여 준다.
3. 원문을 문장 부호와 줄바꿈을 기준으로 최대 약 240 UTF-16 단위의 구간으로 나눈다. 최대 30구간씩 DeepSeek `deepseek-flash` 모델에 순서대로 요청한다. API 키는 이 요청에 사용하고 앱 파일·백업에는 저장하지 않는다.
4. 응답이 끝까지 생성됐고 각 묶음의 번역 개수가 원문 구간 개수와 같으며 빈 번역이 없는지 확인한다. 성공한 결과에는 각 원문 구간·한국어 번역, 책 식별자, 회차의 UTF-16 범위와 제목, 시각, 응답 토큰 수를 넣어 기기 전용 파일에 저장한다. 같은 회차의 새 성공 결과를 저장한 뒤 이전 결과 정리를 시도한다.
5. 저장에 성공하면 중국어 원문 아래에 대응 한국어를 보여 준다. 본문 원문 파일과 선택·검색용 UTF-16 위치는 바꾸지 않는다. 원문 끝의 빈 줄은 화면에서 한국어 뒤의 문단 간격으로 배치한다. 병음은 중국어 위에 둘 수 있다.

`번역 끄기/켜기`는 현재 위치에 저장된 회차 결과의 본문 표시를 전환한다. 다른 회차에 저장한 번역이 있어도 현재 위치의 회차 결과가 없으면 없다는 안내가 나온다. 독서 도구의 `저장한 회차 번역` 또는 책장의 `저장 번역 보기`에서는 **한국어만** 읽거나 **원문과 대조**할 수 있고, 열린 결과창에서 글자를 검색하고 다음 일치 항목으로 이동할 수 있다.

요청을 취소하면 연결을 끊고 늦게 도착한 결과를 무시한다. 다만 이미 전송된 API 요청은 취소 시점에 따라 과금될 수 있다. 번역은 도착했지만 기기 파일 저장에 실패하면 결과창에서 이를 알리며, 창을 닫은 뒤에는 그 결과를 다시 불러올 수 없다. 중간 묶음·응답 형식·네트워크가 실패하면 완성된 회차로 저장하지 않는다.

## 보존·백업·계정 동기화

- 저장된 DeepSeek 회차 번역은 앱 전용 `chapter-translations` 파일이며 원문 책의 SHA-256과 회차 UTF-16 범위에 연결된다. 앱의 `.wvb` 수동 백업에 포함된다. 원본 TXT·EPUB 파일은 백업 시 `원문 포함`을 선택해야 함께 들어간다.
- 사용자가 Supabase 계정에 로그인하면 저장된 회차의 제목·원문 구간·한국어·토큰 수·생성 시각을 같은 원문 SHA-256의 다른 기기와 동기화하려고 시도한다. 책 원본 파일 전체나 API 키는 전송하지 않는다. 각 기기에는 같은 원본을 따로 가져와야 한다.
- 동기화 실패에도 기기 파일은 남는다. 동일 회차에 서로 다른 결과가 있으면 생성 시각을 비교해 새 결과를 선택하는 정책을 쓴다. 두 기기의 저장 번역 왕복과 다른 계정 접근 차단은 아직 실사용 검증 대기다. 현재 확인 상태는 [STATUS.md](STATUS.md)를 따른다.
- 이전 시험판에서 결과를 저장하지 않고 닫았다면 현재 버전에서 복구할 파일이 없다. 앱 제거·데이터 삭제 전에 수동 백업을 만든다.

## 구현 위치

| 역할 | 코드 |
| --- | --- |
| 요청 화면, 결과 보기, 본문 표시 전환 | [`MainActivity.kt`](../app/src/main/java/dev/worldviewer/MainActivity.kt) |
| 회차 범위 선택 | [`ChapterTranslationRange.kt`](../app/src/main/java/dev/worldviewer/reader/ChapterTranslationRange.kt) |
| DeepSeek 요청과 문장 구간 검증 | [`DeepSeekChapterTranslator.kt`](../app/src/main/java/dev/worldviewer/lookup/DeepSeekChapterTranslator.kt) |
| 저장 파일과 무결성 확인 | [`SavedChapterTranslationStore.kt`](../app/src/main/java/dev/worldviewer/reader/SavedChapterTranslationStore.kt) |
| 원문 아래 번역 배치 | [`ChapterTranslationPlacement.kt`](../app/src/main/java/dev/worldviewer/reader/ChapterTranslationPlacement.kt), [`ChapterTranslationDecoration.kt`](../app/src/main/java/dev/worldviewer/reader/ChapterTranslationDecoration.kt) |
| 선택 번역 | [`AzureTranslationProvider.kt`](../app/src/main/java/dev/worldviewer/lookup/AzureTranslationProvider.kt), [`MyMemoryTranslationProvider.kt`](../app/src/main/java/dev/worldviewer/lookup/MyMemoryTranslationProvider.kt) |
| 계정 동기화 | [`SupabaseBookSync.kt`](../app/src/main/java/dev/worldviewer/sync/SupabaseBookSync.kt) |

외부 전송과 개인정보 항목은 [개인정보처리방침 초안](PRIVACY.md), 제품 범위와 남은 검증은 [계획](PLAN.md) 및 [현재 상태](STATUS.md)에 기록한다.
