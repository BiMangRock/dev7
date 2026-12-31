package levelzombies.net;

import levelzombies.ability.Ability;
import levelzombies.ability.Abilities;
import levelzombies.ability.Domains;
import levelzombies.ability.Dooms;
import levelzombies.data.ZombieData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 적응, 영역 전개, 복사, 사망 선고의 지금 상태. 좀비 정보에 함께 실어 보내서 늦게 온 사람도 볼 수 있다.
 *
 * @param hits       마지막 무기로 맞은 횟수
 * @param remembered 기억하는 무기마다 한 자리씩
 * @param copied     복사한 능력. 붙은 차례대로
 * @param copyTicks  복사한 능력이 남은 시간
 * @param marked     사망 선고를 받은 플레이어의 번호. 없으면 -1
 * @param radius     돔의 반지름(블록). 없으면 0
 * @param age        돔이 솟기 시작한 뒤 지난 시간
 */
public record Grim(int hits, int remembered, List<Ability> copied, int copyTicks, int marked, int doomTicks, Vec3 dome, float radius, int age, int domeTicks) {
    public static final Grim NONE = new Grim(0, 0, List.of(), 0, -1, 0, Vec3.ZERO, 0, 0, 0);

    public static Grim of(ZombieData data, long now) {
        Domains.Domain domain = data.domain;
        Dooms.Doom doom = data.doom;
        return new Grim(data.adapting.count(), data.adapting.remembered(), List.copyOf(data.copied().keySet()), data.copyLeft(now),
                doom == null ? -1 : doom.victim().getId(), doom == null ? 0 : doom.left(),
                domain == null ? Vec3.ZERO : domain.center, domain == null ? 0 : (float) domain.radius, domain == null ? 0 : domain.age(now), domain == null ? 0 : domain.left(now));
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeByte(hits);
        buffer.writeByte(remembered);
        buffer.writeVarInt(copied.size());
        for (Ability ability : copied) buffer.writeUtf(ability.id);
        buffer.writeVarInt(copyTicks);
        buffer.writeVarInt(marked + 1);
        buffer.writeVarInt(doomTicks);
        buffer.writeFloat(radius);
        if (radius <= 0) return;
        buffer.writeDouble(dome.x);
        buffer.writeDouble(dome.y);
        buffer.writeDouble(dome.z);
        buffer.writeVarInt(age);
        buffer.writeVarInt(domeTicks);
    }

    static Grim read(FriendlyByteBuf buffer) {
        int hits = buffer.readByte(), remembered = buffer.readByte(), count = buffer.readVarInt();
        List<Ability> copied = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Ability ability = Abilities.byId(buffer.readUtf());
            if (ability != null) copied.add(ability);
        }
        int copyTicks = buffer.readVarInt(), marked = buffer.readVarInt() - 1, doomTicks = buffer.readVarInt();
        float radius = buffer.readFloat();
        if (radius <= 0) return new Grim(hits, remembered, copied, copyTicks, marked, doomTicks, Vec3.ZERO, 0, 0, 0);
        return new Grim(hits, remembered, copied, copyTicks, marked, doomTicks, new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), radius,
                buffer.readVarInt(), buffer.readVarInt());
    }
}
