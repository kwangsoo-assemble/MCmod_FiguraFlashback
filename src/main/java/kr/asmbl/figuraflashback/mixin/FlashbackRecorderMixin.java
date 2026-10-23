package kr.asmbl.figuraflashback.mixin;

import kr.asmbl.figuraflashback.AvatarRecording;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Flashback 이 덩어리(5분)마다 쓰는 스냅샷에 아바타를 넣는다. {@code writeCustomSnapshot} 은 몸이 빈 확장 자리다(0.39.10).
 * 코어(server_data)도 같은 자리에 넣는다 — 둘 다 HEAD 라 순서는 상관없다.
 */
@Pseudo
@Mixin(targets = "com.moulberry.flashback.record.Recorder")
public class FlashbackRecorderMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "writeCustomSnapshot", at = @At("HEAD"), remap = false, require = 0)
    private void figuraFlashback$avatars(Consumer consumer, CallbackInfo ci) {
        AvatarRecording.writeSnapshot(this, consumer);
    }
}
