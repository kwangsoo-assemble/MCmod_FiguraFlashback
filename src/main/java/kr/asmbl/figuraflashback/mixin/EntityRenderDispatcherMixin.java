package kr.asmbl.figuraflashback.mixin;

import kr.asmbl.figuraflashback.FlashbackAccess;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 리플레이에서 숨긴 엔티티는 아예 안 그린다(설계 §3 ⑧ · 26.4 이식 M84).
 * Flashback 은 숨긴 엔티티를 «투명화» 로 만들고 내보낼 때만 렌더를 건너뛴다 — 편집 화면에서는 반투명이 남는다.
 * 26.x 는 엔티티를 «그릴 것» 으로 고른 뒤 렌더 상태를 뽑아 제출한다 — 고르는 입구에서 빼면
 * 상태가 안 생겨 몸 · 이름표 · 그림자 · 든 아이템과 Figura 파츠(월드 파츠도 제출 단계에서 상태에 기대 그린다)가 한 번에 빠진다.
 * ⚠ 1.21.8 은 LevelRenderer.renderEntity HEAD 였다 — 26.4 에는 그 메서드가 없다.
 * 코어는 EntityRenderer.shouldRender 에 건다(디스패처가 부르는 안쪽) — 여기 디스패처 입구가 먼저 끊는다.
 */
@Mixin(value = EntityRenderDispatcher.class, priority = 100)
public class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void figuraFlashback$hideFully(E entity, Frustum frustum, double camX, double camY, double camZ, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (FlashbackAccess.isInReplay() && FlashbackAccess.isHidden(entity))
            cir.setReturnValue(false);
    }
}
