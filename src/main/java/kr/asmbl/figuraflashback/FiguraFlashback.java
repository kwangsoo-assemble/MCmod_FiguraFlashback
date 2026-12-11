package kr.asmbl.figuraflashback;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.figuramc.figura.avatar.AvatarManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Figura Flashback — Flashback 리플레이에 녹화 당시 Figura 아바타를 넣고 꺼낸다 · 숨긴 플레이어를 아예 안 그린다.
 * 설계: 하네스 projects/mc_repositories/design/플래시백_애드온/plan.md (M42)
 * 남 세팅용 옷장(디버그 막대기 우클릭)은 Figura 코어 포크 0.1.6.5 의 기능이다 — 리플레이 밖에서도 쓴다.
 */
public class FiguraFlashback implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("FiguraFlashback");

    @Override
    public void onInitializeClient() {
        // 재생 때 Flashback 이 녹화된 패킷을 클라 파이프라인으로 다시 흘린다 — 타입이 등록돼 있어야 풀린다
        PayloadTypeRegistry.clientboundPlay().register(AvatarPayload.TYPE, AvatarPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(AvatarPayload.TYPE, (payload, context) -> AvatarReplay.onPayload(payload));

        AvatarManager.addAvatarLoadListener(AvatarRecording::onAvatarLoaded);
        ClientTickEvents.END_CLIENT_TICK.register(AvatarReplay::tick);
    }
}
