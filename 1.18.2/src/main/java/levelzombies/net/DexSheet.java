package levelzombies.net;

import levelzombies.dex.DexNotes.Note;
import net.minecraft.network.FriendlyByteBuf;

import java.util.HashMap;
import java.util.Map;

/**
 * 도감에 적힌 것 모두. 받으면 책이 펼쳐진다.
 *
 * @param gifts 받은 보상. 비트마다 하나
 */
public record DexSheet(Map<String, Note> notes, int gifts) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(notes.size());
        notes.forEach((id, note) -> {
            buffer.writeUtf(id);
            buffer.writeVarInt(note.met());
            buffer.writeVarInt(note.slain());
            buffer.writeBoolean(note.known());
        });
        buffer.writeByte(gifts);
    }

    public static DexSheet read(FriendlyByteBuf buffer) {
        Map<String, Note> notes = new HashMap<>();
        int count = buffer.readVarInt();
        for (int i = 0; i < count; i++) notes.put(buffer.readUtf(), new Note(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean()));
        return new DexSheet(notes, buffer.readByte());
    }
}
