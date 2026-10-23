package kr.asmbl.figuraflashback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.figuramc.figura.avatar.Avatar;
import org.figuramc.figura.avatar.AvatarManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 녹화 쪽 — 리플레이에 아바타를 넣는다(설계 §3 ⑥).
 * 스냅샷(덩어리마다 · 5분)에는 로드된 플레이어 아바타 전부 — 이번 녹화의 스냅샷에 아직 안 쓴 해시면 FULL, 쓴 것이면 REF.
 * 녹화 도중 아바타가 새로 로드되면 그 하나를 FULL 로 끼운다(되감기 · 넘기기는 다음 스냅샷부터 맞는다).
 */
public final class AvatarRecording {
    private static Object currentRecorder;
    // 이번 녹화에서 스냅샷으로 FULL 을 쓴 해시 — 녹화 도중 끼운 FULL 은 세지 않는다(넘기기로 건너뛸 수 있다)
    private static final Set<String> SNAPSHOT_FULL = new HashSet<>();

    private AvatarRecording() {}

    /** Recorder.writeCustomSnapshot 믹스인이 부른다 — Render thread */
    public static void writeSnapshot(Object recorder, Consumer<Packet<?>> consumer) {
        if (recorder != currentRecorder) {
            currentRecorder = recorder;
            SNAPSHOT_FULL.clear();
        }

        int full = 0, ref = 0;
        for (Avatar avatar : AvatarManager.getLoadedAvatars()) {
            CompoundTag nbt = avatar.nbt;
            if (nbt == null || avatar.owner == null)
                continue;
            try {
                AvatarData.Encoded encoded = AvatarData.encode(nbt);
                if (SNAPSHOT_FULL.add(encoded.hash())) {
                    AvatarData.writeDisk(encoded.hash(), encoded.bytes());
                    for (AvatarPayload payload : fullPayloads(avatar.owner, encoded))
                        consumer.accept(new ClientboundCustomPayloadPacket(payload));
                    full++;
                } else {
                    consumer.accept(new ClientboundCustomPayloadPacket(AvatarPayload.ref(avatar.owner, encoded.hash())));
                    ref++;
                }
            } catch (Throwable e) {
                FiguraFlashback.LOGGER.warn("스냅샷에 아바타를 못 넣었다: " + avatar.owner, e);
            }
        }
        FiguraFlashback.LOGGER.info("스냅샷에 아바타 {} 개(전체 {} · 해시만 {})", full + ref, full, ref);
    }

    /** 코어의 아바타 로드 알림 — 클라 스레드 틱 */
    public static void onAvatarLoaded(UUID owner, CompoundTag nbt) {
        Object recorder = FlashbackAccess.recorder();
        if (recorder == null || FlashbackAccess.isInReplay())
            return;
        try {
            AvatarData.Encoded encoded = AvatarData.encode(nbt);
            AvatarData.writeDisk(encoded.hash(), encoded.bytes());
            for (AvatarPayload payload : fullPayloads(owner, encoded))
                FlashbackAccess.writePacket(recorder, new ClientboundCustomPayloadPacket(payload));
            FiguraFlashback.LOGGER.info("녹화 중 아바타 바뀜 — 끼움: {} ({})", owner, encoded.hash());
        } catch (Throwable e) {
            FiguraFlashback.LOGGER.warn("녹화 중 아바타를 못 끼웠다: " + owner, e);
        }
    }

    static List<AvatarPayload> fullPayloads(UUID owner, AvatarData.Encoded encoded) {
        List<byte[]> parts = AvatarData.split(encoded.bytes(), AvatarPayload.MAX_PART);
        java.util.ArrayList<AvatarPayload> list = new java.util.ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++)
            list.add(new AvatarPayload(owner, encoded.hash(), true, i, parts.size(), parts.get(i)));
        return list;
    }
}
