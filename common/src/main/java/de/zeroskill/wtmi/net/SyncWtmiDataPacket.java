package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * S2C payload synchronizing the server's validated {@link WtmiDataSnapshot}
 * (ingredients, condiments, fixed recipes, calculator rules, effective power settings)
 * to clients on join and after {@code /reload}.
 */
public record SyncWtmiDataPacket(byte[] compressedJson) {
    public static final Identifier ID = new Identifier(Wtmi.MOD_ID, "sync_wtmi_data");

    public void encode(PacketByteBuf buf) {
        buf.writeByteArray(compressedJson);
    }

    public static SyncWtmiDataPacket decode(PacketByteBuf buf) {
        return new SyncWtmiDataPacket(buf.readByteArray());
    }

    public static SyncWtmiDataPacket fromSnapshot(WtmiDataSnapshot snapshot) {
        String json = WtmiDataLoader.serializeSnapshotToJson(snapshot);
        return new SyncWtmiDataPacket(gzip(json.getBytes(StandardCharsets.UTF_8)));
    }

    public static void sendToPlayer(ServerPlayerEntity player, WtmiDataSnapshot snapshot) {
        if (player == null || snapshot == null) {
            return;
        }
        SyncWtmiDataPacket packet = fromSnapshot(snapshot);
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        packet.encode(buf);
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    public WtmiDataSnapshot toSnapshot() {
        byte[] raw = gunzip(compressedJson);
        return WtmiDataLoader.deserializeSnapshotFromJson(new String(raw, StandardCharsets.UTF_8));
    }

    private static byte[] gzip(byte[] data) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             GZIPOutputStream gzip = new GZIPOutputStream(baos)) {
            gzip.write(data);
            gzip.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to compress WTMI snapshot", e);
        }
    }

    private static byte[] gunzip(byte[] compressed) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(compressed);
             GZIPInputStream gzip = new GZIPInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int len;
            while ((len = gzip.read(buf)) > 0) {
                baos.write(buf, 0, len);
            }
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to decompress WTMI snapshot", e);
        }
    }
}
