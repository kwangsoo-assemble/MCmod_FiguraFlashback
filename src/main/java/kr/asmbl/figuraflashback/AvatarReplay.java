package kr.asmbl.figuraflashback;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import org.figuramc.figura.avatar.AvatarManager;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 재생 쪽 — 리플레이에 든 아바타를 꺼내 그 플레이어에게 입히고 데이터로 고정한다(설계 §3 ⑦).
 * 손으로 건 고정(남 세팅용 옷장 · nonhost_load)은 건드리지 않는다 · 같은 해시면 다시 로드하지 않는다(되감기 깜빡임).
 * 리플레이 동안은 늘 네트워크 잠금(O1 A — 메인 클라우드 옛 아바타가 끼어들 틈이 없다).
 */
public final class AvatarReplay {
    private static boolean active;
    // 리플레이가 정한 아바타(해시) · 지금 데이터로 걸어 둔 해시 · 못 찾은 해시(로그 한 번)
    private static final Map<UUID, String> ASSIGNED = new HashMap<>();
    private static final Map<UUID, String> APPLIED = new HashMap<>();
    private static final Set<String> MISSING = new HashSet<>();
    // FULL 조각 모으기 — 해시 → 조각들
    private static final Map<String, byte[][]> PARTS = new HashMap<>();

    private AvatarReplay() {}

    /** 페이로드 받음 — 클라 스레드 */
    public static void onPayload(AvatarPayload payload) {
        if (!FlashbackAccess.isInReplay())
            return; // 서버가 보낼 일은 없다 — 리플레이 밖이면 버린다
        enter();

        if (payload.full()) {
            byte[] bytes = collect(payload);
            if (bytes == null)
                return; // 조각을 더 기다린다
            try {
                if (!payload.hash().equals(AvatarData.hash(bytes))) {
                    FiguraFlashback.LOGGER.warn("아바타 조각이 맞지 않는다: {} ({})", payload.owner(), payload.hash());
                    return;
                }
                AvatarData.remember(payload.hash(), bytes);
                MISSING.remove(payload.hash());
            } catch (Throwable e) {
                FiguraFlashback.LOGGER.warn("리플레이 아바타를 못 풀었다: " + payload.owner(), e);
                return;
            }
        }

        ASSIGNED.put(payload.owner(), payload.hash());
        apply(payload.owner(), payload.hash());
    }

    /** 틱 — 리플레이에 들어오고 나가는 것 · 옷장에서 고정을 풀면 녹화 당시 아바타로 다시 */
    public static void tick(Minecraft client) {
        if (!FlashbackAccess.isInReplay() || client.level == null) {
            if (active)
                leave();
            return;
        }
        enter();

        for (Map.Entry<UUID, String> entry : ASSIGNED.entrySet()) {
            if (AvatarManager.getPinSource(entry.getKey()) == AvatarManager.PinSource.NONE) {
                APPLIED.remove(entry.getKey());
                apply(entry.getKey(), entry.getValue());
            }
        }
    }

    private static void apply(UUID owner, String hash) {
        AvatarManager.PinSource source = AvatarManager.getPinSource(owner);
        if (source == AvatarManager.PinSource.PATH)
            return; // 손으로 건 것이 이긴다
        if (source == AvatarManager.PinSource.DATA && hash.equals(APPLIED.get(owner)))
            return; // 같은 아바타 — 되감기마다 다시 로드하지 않는다

        CompoundTag nbt = AvatarData.lookup(hash);
        if (nbt == null) {
            if (MISSING.add(hash))
                FiguraFlashback.LOGGER.warn("리플레이에 아바타 데이터가 없다(해시만 있다) — 처음부터 재생하면 채워진다: {} ({})", owner, hash);
            return;
        }
        if (AvatarManager.pinAvatarData(owner, nbt))
            APPLIED.put(owner, hash);
    }

    private static byte[] collect(AvatarPayload payload) {
        if (payload.parts() <= 1)
            return payload.data();
        byte[][] parts = PARTS.computeIfAbsent(payload.hash(), h -> new byte[payload.parts()][]);
        if (parts.length != payload.parts() || payload.part() < 0 || payload.part() >= parts.length)
            return null;
        parts[payload.part()] = payload.data();
        for (byte[] part : parts)
            if (part == null)
                return null;
        PARTS.remove(payload.hash());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts)
            out.writeBytes(part);
        return out.toByteArray();
    }

    private static void enter() {
        if (!AvatarManager.isNetworkLocked())
            AvatarManager.setNetworkLocked(true);
        if (!active) {
            active = true;
            FiguraFlashback.LOGGER.info("리플레이 — 네트워크 잠금 · 녹화 당시 아바타를 쓴다");
        }
    }

    // 고정 · 잠금은 코어가 월드를 나갈 때 푼다(resetPinsAndLock) — 여기선 기억만 비운다
    private static void leave() {
        active = false;
        ASSIGNED.clear();
        APPLIED.clear();
        MISSING.clear();
        PARTS.clear();
        AvatarData.forgetDecoded();
    }
}
