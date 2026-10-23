package kr.asmbl.figuraflashback;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.Entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Flashback 을 리플렉션으로만 부른다 — 컴파일 의존이 없다(Flashback 은 «Do not redistribute» 라 jar 를 저장소에 두지 않는다).
 * 이름은 Flashback 0.39.10 을 javap 로 본 것. 못 찾으면 그 기능만 꺼지고 로그 한 줄.
 * <p>
 * Minecraft 클래스(Packet · Entity)는 실행 때 intermediary 이름이지만, 이 모드도 같은 이름으로 리맵되므로 Class 객체를 그대로 넘기면 맞는다.
 */
public final class FlashbackAccess {
    private static Method isInReplay;
    private static Field recorder;
    private static Method writePacketAsync;
    private static Method getEditorState;
    private static Method isEntityHidden;
    private static boolean broken;

    static {
        try {
            Class<?> flashback = Class.forName("com.moulberry.flashback.Flashback");
            isInReplay = flashback.getMethod("isInReplay");
            recorder = flashback.getField("RECORDER");
            Class<?> recorderClass = Class.forName("com.moulberry.flashback.record.Recorder");
            writePacketAsync = recorderClass.getMethod("writePacketAsync", Packet.class, ConnectionProtocol.class);
            getEditorState = Class.forName("com.moulberry.flashback.state.EditorStateManager").getMethod("getCurrent");
            isEntityHidden = Class.forName("com.moulberry.flashback.state.EditorState").getMethod("isEntityHidden", Entity.class);
        } catch (Throwable e) {
            broken = true;
            FiguraFlashback.LOGGER.error("Flashback 을 찾지 못했다 — 이 모드의 기능이 꺼진다", e);
        }
    }

    private FlashbackAccess() {}

    public static boolean isInReplay() {
        if (broken) return false;
        try {
            return (boolean) isInReplay.invoke(null);
        } catch (Throwable e) {
            return false;
        }
    }

    /** 녹화 중이면 Recorder · 아니면 null */
    public static Object recorder() {
        if (broken) return null;
        try {
            return recorder.get(null);
        } catch (Throwable e) {
            return null;
        }
    }

    /** 녹화 도중 패킷 하나를 끼운다 — 재생 때 그 시점에 다시 들어온다 */
    public static boolean writePacket(Object recorder, Packet<?> packet) {
        if (broken || recorder == null) return false;
        try {
            writePacketAsync.invoke(recorder, packet, ConnectionProtocol.PLAY);
            return true;
        } catch (Throwable e) {
            FiguraFlashback.LOGGER.warn("녹화 중 패킷 끼우기 실패", e);
            return false;
        }
    }

    /** 리플레이 편집에서 «내보낼 때 숨김» 을 켠 엔티티인가 */
    public static boolean isHidden(Entity entity) {
        if (broken) return false;
        try {
            Object state = getEditorState.invoke(null);
            return state != null && (boolean) isEntityHidden.invoke(state, entity);
        } catch (Throwable e) {
            return false;
        }
    }
}
