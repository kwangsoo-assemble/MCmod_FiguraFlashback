package kr.asmbl.figuraflashback;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 리플레이에 넣는 아바타 한 조각.
 * FULL — 압축한 아바타 NBT(크면 여러 조각으로 나눈다) · REF — 해시만(이미 스냅샷에 FULL 로 쓴 아바타).
 * 바닐라 커스텀 페이로드 한 개 한도가 약 1 MiB 라 조각은 {@link #MAX_PART} 를 넘지 않는다.
 */
public record AvatarPayload(UUID owner, String hash, boolean full, int part, int parts, byte[] data) implements CustomPacketPayload {
    public static final int MAX_PART = 900_000;

    public static final Type<AvatarPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("figura_flashback", "avatar"));

    public static final StreamCodec<FriendlyByteBuf, AvatarPayload> CODEC = CustomPacketPayload.codec(AvatarPayload::write, AvatarPayload::read);

    public static AvatarPayload ref(UUID owner, String hash) {
        return new AvatarPayload(owner, hash, false, 0, 0, new byte[0]);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(owner);
        buf.writeUtf(hash, 64);
        buf.writeBoolean(full);
        buf.writeVarInt(part);
        buf.writeVarInt(parts);
        buf.writeByteArray(data);
    }

    private static AvatarPayload read(FriendlyByteBuf buf) {
        UUID owner = buf.readUUID();
        String hash = buf.readUtf(64);
        boolean full = buf.readBoolean();
        int part = buf.readVarInt();
        int parts = buf.readVarInt();
        byte[] data = buf.readByteArray(MAX_PART);
        return new AvatarPayload(owner, hash, full, part, parts, data);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
