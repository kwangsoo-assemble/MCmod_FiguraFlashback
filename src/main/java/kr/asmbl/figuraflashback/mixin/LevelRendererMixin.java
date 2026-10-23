package kr.asmbl.figuraflashback.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kr.asmbl.figuraflashback.FlashbackAccess;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 리플레이에서 숨긴 엔티티는 아예 안 그린다(설계 §3 ⑧).
 * Flashback 은 숨긴 엔티티를 «투명화» 로 만들고 내보낼 때만 렌더를 건너뛴다 — 편집 화면에서는 반투명이 남는다.
 * 여기서 끊으면 몸 · 이름표 · 그림자 · 든 아이템과 Figura 파츠가 한 번에 빠진다.
 * ⚠ Figura 월드 파츠(ParentType.World)는 코어가 같은 renderEntity 의 HEAD 에서 그린다 — 우선순위를 앞에 둬 이 취소가 먼저 돌게 한다
 */
@Mixin(value = LevelRenderer.class, priority = 100)
public class LevelRendererMixin {
    @Inject(method = "renderEntity", at = @At("HEAD"), cancellable = true)
    private void figuraFlashback$hideFully(Entity entity, double cameraX, double cameraY, double cameraZ, float tickDelta, PoseStack matrices, MultiBufferSource bufferSource, CallbackInfo ci) {
        if (FlashbackAccess.isInReplay() && FlashbackAccess.isHidden(entity))
            ci.cancel();
    }
}
