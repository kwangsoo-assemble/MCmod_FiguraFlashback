# figura_flashback — Flashback 리플레이 ↔ Figura 포크 애드온 (MC 1.21.8 · Fabric · 클라 전용)

설계 정본: 하네스 `projects/mc_repositories/design/플래시백_애드온/plan.md` (M42) · 위키 원본(README 는 영어 겉장): 하네스 `projects/mc_repositories/wiki/MCmod_FiguraFlashback/`

## 빌드

- JDK 21: `JAVA_HOME="C:\Program Files\Java\jdk-21" ./gradlew build` → `build/libs/figura_flashback-<버전>+1.21.8.jar`
- 코어 포크 jar 를 `.libs/` 에 복사해 둔다(컴파일 전용 · git 제외) — `../../group_figura/figura_core_internal/fabric/build/libs/figura-0.1.6.5+1.21.8-fabric-mc.jar`
- ⚠ **Flashback jar 는 저장소에 넣지 않는다** — 라이선스 «Do not redistribute · All rights reserved». Flashback 은 `FlashbackAccess`(리플렉션) · `@Pseudo` 믹스인(문자열 대상)으로만 부른다
- Minecraft 대상 믹스인(`LevelRendererMixin`)은 refmap 없이 리맵된다(Loom 이 jar 의 주석 이름을 직접 바꾼다 — `renderEntity` → `method_22977` 확인)

## GitHub · 버전

- `kwangsoo-assemble/MCmod_FiguraFlashback` · 작업본을 그대로 올린다 · 매듭마다 로컬 커밋 → 하네스 `repos.py publish figura_flashback`
- 자체 모드라 버전은 `0.MINOR.PATCH`(`gradle.properties` `mod_version`) · jar 코드가 바뀌면 올리고 이 PC 시험이 통과하면 그 턴에 `repos.py release figura_flashback`
- 코어 API(`pinAvatarData` · `getPinSource` · `addAvatarLoadListener`)에 기댄다 — 코어 `0.1.6.5` 이상(`fabric.mod.json` `figura >=`)

## 구조

| 파일 | 무엇 |
|---|---|
| `FiguraFlashback` | 진입점 — 페이로드 등록 · 받기 · 코어 로드 알림 · 틱 |
| `AvatarPayload` | `figura_flashback:avatar` — UUID · 해시 · FULL/REF · 조각(한 개 ≤ 900,000 B) |
| `AvatarData` | 압축 · 해시(SHA-256 앞 16바이트 16진) · 디스크 캐시 `figura/cache/flashback/<해시>.nbt` |
| `AvatarRecording` | 스냅샷(이번 녹화에서 스냅샷으로 처음이면 FULL · 아니면 REF) · 녹화 도중 끼우기 |
| `AvatarReplay` | 받아서 데이터 고정 · 경로 고정(손)은 건너뜀 · 같은 해시면 다시 안 함 · 리플레이 동안 늘 네트워크 잠금 |
| `FlashbackAccess` | Flashback 리플렉션(`isInReplay` · `RECORDER` · `writePacketAsync` · `EditorStateManager.getCurrent().isEntityHidden`) |
| `mixin/FlashbackRecorderMixin` | `Recorder.writeCustomSnapshot` HEAD |
| `mixin/LevelRendererMixin` | `LevelRenderer.renderEntity` HEAD · 우선순위 100 — 리플레이에서 숨긴 엔티티 렌더 취소(Figura 월드 파츠보다 먼저) |

## 이력

1. **0.1.0** (2026-10-23, 하네스 M42 · ✅ 인게임 확인) — 처음 만듦
   - 🎬: 녹화 → 리플레이에서 녹화 당시 아바타 · 되감기 깜빡임 없음 · 녹화 도중 다시 올리기 · 숨김 완전히 안 보임 · 옛 리플레이
   - ⚠ 처음 열 때 아바타가 멈추던 것은 이 애드온이 아니라 코어 쪽이었다 — 엔티티보다 아바타를 먼저 입히면 server_data 이벤트가 ENTITY_INIT 전에 돌았다(코어 `ServerDataStore.flushEvents` 에서 고침 · 코어 이력 21)
