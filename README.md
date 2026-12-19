# MCmod_FiguraFlashback

> An add-on that connects [Flashback](https://modrinth.com/mod/flashback) replays with a **custom Figura fork** ([MCmod_Figura_quadaFork](https://github.com/kwangsoo-assemble/MCmod_Figura_quadaFork)) — Minecraft **1.21.8**, Fabric, client only.
> Made with AI tools.

> **Builds** — `main` is the Minecraft 26.4.1 build (see "26.4.1 build (main)" below) · the 1.21.8 build is on the [`1.21.8`](https://github.com/kwangsoo-assemble/MCmod_FiguraFlashback/tree/1.21.8) branch.

## At a glance

| Item | Value |
|---|---|
| Version | `0.1.0` |
| Requires | Fabric API · MCmod_Figura_quadaFork `0.1.6.5` or later · Flashback `0.39.10` or later |
| Install on | both the PC that records and the PC that opens the replay |

## What it does

### 1. Replays keep the avatars worn while recording

When you open a replay recorded on an FSB server, every player wears **the avatar they had while recording** — no more `/figura netlock` and `/figura nonhost_load` by hand.

- While recording, the avatars of the loaded players go into the snapshot Flashback writes every 5 minutes. Each avatar is written in full once, then only by hash.
- If someone re-uploads during the recording, the new avatar is inserted at that moment — the replay switches at the same point.
- Opening a replay locks network avatars right away, so old Main Cloud avatars never slip in.
- Seeking does not reload an avatar that is already on.
- Recorded avatars are also kept in `figura/cache/flashback/<hash>.nbt`, so on the same PC seeking anywhere finds them.
  On another PC, play the replay from the start once to fill them in.
- An avatar put on by hand (the core's wardrobe for other players, `nonhost_load`) always wins. "Unselect" in that wardrobe brings back the recorded avatar.
- Replays recorded before this add-on have no data — only the lock applies, so use the wardrobe or `nonhost_load`.

Code: `AvatarRecording.java` · `AvatarReplay.java` · `AvatarData.java` · `AvatarPayload.java` · `mixin/FlashbackRecorderMixin.java`

### 2. Hidden players are not drawn at all

Flashback makes players hidden with "Hide During Export" invisible and skips their rendering only while exporting.
So in the editor they show as translucent ghosts (when the recording player was a spectator or on the same team), and Figura world parts can even stay in exported videos.
This add-on cuts the render of hidden entities at the very start in replays — body, Figura parts (world parts included), name tag, shadow and held items all go at once.

Code: `mixin/LevelRendererMixin.java`

## Putting avatars on other players

That is a feature of the **core fork**, not this add-on — right-click a player with a debug stick to open a wardrobe for them (works outside replays too).
See [MCmod_Figura_quadaFork](https://github.com/kwangsoo-assemble/MCmod_Figura_quadaFork) README §17.

## 26.4.1 build (main)

Since 2026-12-18, `main` is the Minecraft **26.4.1** build. The 1.21.8 build moved to the [`1.21.8`](https://github.com/kwangsoo-assemble/MCmod_FiguraFlashback/tree/1.21.8) branch.
This README is kept identical on both branches (`main` and `1.21.8`). Outside this section it describes the 1.21.8 build; this section lists what differs on 26.4.1.

| Item | Value |
|---|---|
| Minecraft | 26.4.1 (Fabric) |
| Java | 25 |
| Mod version | `0.1.0+26.4.1` |
| Requires | Fabric API `0.169.5+26.4.1` · `main` of MCmod_Figura_quadaFork (26.4.1 · built against the `0.1.6.25+26.4` jar) · Flashback `0.50.0` or later |
| Release | `v0.1.0+26.4.1` (2026-12-20) — "Latest" on `main` · 1.21.8 releases use tags without a suffix |

- **Differences from the 1.21.8 build** — 26.4.1 has no `LevelRenderer.renderEntity`, so hidden players are cut where 26.4.1 picks the entities to draw (`EntityRenderDispatcher.shouldRender`).
  The result is the same: no render state is made for them, so the body, Figura parts (world parts too), name tag, shadow and held items all disappear together.
  Two renamed APIs: `ResourceLocation` → `Identifier` · `PayloadTypeRegistry.playS2C()` → `clientboundPlay()`.
- Build: JDK 25 · Loom 1.19.7 without mappings (26.x is not obfuscated) · Gradle 9.8 · put `figura-0.1.6.25+26.4-fabric-mc.jar` in `.libs/` → `build/libs/figura_flashback-0.1.0+26.4.1.jar`

## Building

JDK 21.

```bash
# 1) Build MCmod_Figura_quadaFork and put its jar in .libs/
#    .libs/figura-0.1.6.5+1.21.8-fabric-mc.jar
# 2) Build
./gradlew build
# → build/libs/figura_flashback-0.1.0+1.21.8.jar
```

Flashback is only reached through reflection and `@Pseudo` mixins — no Flashback jar is needed to compile (Flashback must not be redistributed, so it is not in this repository).

## License

MIT (`LICENSE`).

---

# 한국어

> [Flashback](https://modrinth.com/mod/flashback) 리플레이와 **커스텀 포크 Figura**([MCmod_Figura_quadaFork](https://github.com/kwangsoo-assemble/MCmod_Figura_quadaFork))를 잇는 애드온이다 — Minecraft **1.21.8** · Fabric · 클라이언트 전용.
> AI 도구로 만들었다.

> **판** — `main` 은 Minecraft 26.4.1 판이다(아래 «26.4.1 판 (main)») · 1.21.8 판은 가지 [`1.21.8`](https://github.com/kwangsoo-assemble/MCmod_FiguraFlashback/tree/1.21.8).

## 한눈에

| 항목 | 값 |
|---|---|
| 버전 | `0.1.0` |
| 필요한 것 | Fabric API · MCmod_Figura_quadaFork `0.1.6.5` 이상 · Flashback `0.39.10` 이상 |
| 어디에 | 녹화하는 PC · 리플레이를 여는 PC 둘 다 |

## 하는 일

### 1. 리플레이에 녹화 당시 아바타를 넣는다

FSB 서버에서 녹화한 리플레이를 열면, 손으로 `/figura netlock` · `/figura nonhost_load` 를 하지 않아도 **녹화할 때 각 플레이어가 입고 있던 아바타**가 입혀진다.

- 녹화할 때 Flashback 이 5분마다 쓰는 스냅샷에, 그 순간 로드된 플레이어 아바타를 넣는다. 아바타마다 처음 한 번만 전체를 넣고, 그 뒤로는 해시만 넣는다.
- 녹화 도중 누가 아바타를 다시 올리면, 그 순간 새 아바타를 끼워 넣는다 — 리플레이에서도 그 시점에 바뀐다.
- 리플레이를 열면 곧바로 네트워크 아바타를 잠근다 — 메인 클라우드의 옛 아바타가 끼어들지 않는다.
- 되감기 · 넘기기 때 같은 아바타는 다시 불러오지 않는다.
- 녹화한 아바타는 `figura/cache/flashback/<해시>.nbt` 에도 남는다 — 같은 PC 에서 열면 어디로 넘겨도 찾는다.
  다른 PC 에서 처음 열 때는 처음부터 한 번 재생하면 채워진다.
- 손으로 입힌 아바타(코어의 남 세팅용 옷장 · `nonhost_load`)가 늘 이긴다. 옷장에서 «선택 해제» 하면 녹화 당시 아바타로 돌아간다.
- 이 애드온 전에 찍은 리플레이는 데이터가 없다 — 잠금만 걸리니 옷장이나 `nonhost_load` 로 입힌다.

코드: `AvatarRecording.java` · `AvatarReplay.java` · `AvatarData.java` · `AvatarPayload.java` · `mixin/FlashbackRecorderMixin.java`

### 2. 숨긴 플레이어를 아예 안 그린다

Flashback 은 «내보낼 때 숨김» 을 켠 플레이어를 투명화 상태로 만들고, 내보낼 때만 렌더를 건너뛴다.
그래서 편집 화면에서는 반투명으로 보이고(녹화한 사람이 관전자였거나 같은 팀일 때), Figura 의 월드 파츠는 내보낸 영상에도 남을 수 있다.
이 애드온은 리플레이에서 숨긴 엔티티의 렌더를 맨 앞에서 끊는다 — 몸 · Figura 파츠(월드 파츠 포함) · 이름표 · 그림자 · 든 아이템이 한 번에 빠진다.

코드: `mixin/LevelRendererMixin.java`

## 다른 플레이어에게 아바타 입히기

이 애드온이 아니라 **코어 포크**의 기능이다 — 디버그 막대기로 플레이어를 우클릭하면 «남 세팅용 옷장» 이 열린다(리플레이 밖에서도 된다).
[MCmod_Figura_quadaFork](https://github.com/kwangsoo-assemble/MCmod_Figura_quadaFork) README §17.

## 26.4.1 판 (main)

2026-12-18 부터 `main` 이 Minecraft **26.4.1** 판이다. 1.21.8 판은 가지 [`1.21.8`](https://github.com/kwangsoo-assemble/MCmod_FiguraFlashback/tree/1.21.8) 로 옮겼다.
이 README 는 두 가지(`main` · `1.21.8`)에 같은 글로 둔다. 이 절 밖의 설명은 1.21.8 판 기준이고, 여기에는 26.4.1 판에서 다른 것을 적는다.

| 항목 | 값 |
|---|---|
| 게임 버전 | Minecraft 26.4.1 (Fabric) |
| Java | 25 |
| 모드 버전 | `0.1.0+26.4.1` |
| 필요한 것 | Fabric API `0.169.5+26.4.1` · MCmod_Figura_quadaFork 의 `main` (26.4.1 · `0.1.6.25+26.4` jar 로 빌드) · Flashback `0.50.0` 이상 |
| 릴리스 | `v0.1.0+26.4.1`(2026-12-20) — `main` 의 «Latest» · 1.21.8 판 릴리스는 꼬리 없는 태그다 |

- **1.21.8 판과 다른 것** — 26.4.1 에는 `LevelRenderer.renderEntity` 가 없어서, 숨긴 플레이어는 26.4.1 이 그릴 엔티티를 고르는 자리(`EntityRenderDispatcher.shouldRender`)에서 뺀다.
  결과는 같다 — 렌더 상태가 안 생겨 몸 · Figura 파츠(월드 파츠 포함) · 이름표 · 그림자 · 든 아이템이 한 번에 빠진다.
  이름이 바뀐 API 둘: `ResourceLocation` → `Identifier` · `PayloadTypeRegistry.playS2C()` → `clientboundPlay()`.
- 빌드: JDK 25 · 매핑 없는 Loom 1.19.7(26.x 는 난독화가 없다) · Gradle 9.8 · `.libs/` 에 `figura-0.1.6.25+26.4-fabric-mc.jar` → `build/libs/figura_flashback-0.1.0+26.4.1.jar`

## 빌드

JDK 21.

```bash
# 1) MCmod_Figura_quadaFork 를 빌드해 그 jar 를 .libs/ 에 둔다
#    .libs/figura-0.1.6.5+1.21.8-fabric-mc.jar
# 2) 빌드
./gradlew build
# → build/libs/figura_flashback-0.1.0+1.21.8.jar
```

Flashback 은 리플렉션과 `@Pseudo` 믹스인으로만 부른다 — 컴파일에 Flashback jar 가 필요 없다(Flashback 은 재배포 금지라 저장소에 두지 않는다).

## 라이선스

MIT (`LICENSE`).
