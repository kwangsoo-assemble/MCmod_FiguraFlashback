package kr.asmbl.figuraflashback;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 아바타 NBT ↔ 압축 바이트 · 해시 · 디스크 캐시.
 * 같은 NBT 객체(= 같은 아바타)는 한 번만 압축한다 — 스냅샷이 5분마다 같은 아바타를 다시 쓴다.
 * 디스크 캐시 {@code figura/cache/flashback/<해시>.nbt} — 녹화한 PC 와 같은 PC 에서 재생하면 REF 가 늘 찾아진다.
 */
public final class AvatarData {
    public record Encoded(String hash, byte[] bytes) {}

    private static final Map<CompoundTag, Encoded> ENCODED = new WeakHashMap<>();
    private static final Map<String, CompoundTag> DECODED = new ConcurrentHashMap<>();

    private AvatarData() {}

    public static synchronized Encoded encode(CompoundTag nbt) throws IOException {
        Encoded cached = ENCODED.get(nbt);
        if (cached != null)
            return cached;

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NbtIo.writeCompressed(nbt, out);
        byte[] bytes = out.toByteArray();
        Encoded encoded = new Encoded(hash(bytes), bytes);
        ENCODED.put(nbt, encoded);
        return encoded;
    }

    public static String hash(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(digest, 0, 16);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** FULL 을 조각으로 — 한 조각이 {@link AvatarPayload#MAX_PART} 를 넘지 않게 */
    public static List<byte[]> split(byte[] bytes, int max) {
        List<byte[]> parts = new ArrayList<>();
        for (int i = 0; i < bytes.length; i += max)
            parts.add(Arrays.copyOfRange(bytes, i, Math.min(bytes.length, i + max)));
        if (parts.isEmpty())
            parts.add(new byte[0]);
        return parts;
    }

    /** 압축 바이트 → NBT · 메모리에 해시로 둔다 · 디스크에도 쓴다 */
    public static CompoundTag remember(String hash, byte[] bytes) throws IOException {
        CompoundTag nbt = NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.unlimitedHeap());
        DECODED.put(hash, nbt);
        writeDisk(hash, bytes);
        return nbt;
    }

    /** 메모리 → 디스크 순으로 찾는다 · 없으면 null */
    public static CompoundTag lookup(String hash) {
        CompoundTag nbt = DECODED.get(hash);
        if (nbt != null)
            return nbt;
        Path file = cacheFile(hash);
        if (file == null || !Files.isRegularFile(file))
            return null;
        try {
            byte[] bytes = Files.readAllBytes(file);
            if (!hash.equals(hash(bytes)))
                return null; // 깨진 파일
            nbt = NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.unlimitedHeap());
            DECODED.put(hash, nbt);
            return nbt;
        } catch (IOException e) {
            FiguraFlashback.LOGGER.warn("아바타 캐시를 못 읽었다: " + file, e);
            return null;
        }
    }

    public static void writeDisk(String hash, byte[] bytes) {
        Path file = cacheFile(hash);
        if (file == null || Files.exists(file))
            return;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, bytes);
        } catch (IOException e) {
            FiguraFlashback.LOGGER.warn("아바타 캐시를 못 썼다: " + file, e);
        }
    }

    public static void forgetDecoded() {
        DECODED.clear();
    }

    private static Path cacheFile(String hash) {
        if (!hash.matches("[0-9a-f]{32}"))
            return null;
        return FabricLoader.getInstance().getGameDir().resolve("figura").resolve("cache").resolve("flashback").resolve(hash + ".nbt");
    }
}
