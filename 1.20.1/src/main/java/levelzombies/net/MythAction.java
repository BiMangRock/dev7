package levelzombies.net;

import levelzombies.myth.AnvilRecipe;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MedusaShield;
import levelzombies.reward.Boons;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** 플레이어가 신화 아이템으로 하려는 일. number의 뜻은 일마다 다르다. */
public record MythAction(Kind kind, BlockPos pos, int number) {
    public enum Kind {
        /** 막으면서 좌클릭했다. */
        GARDEN,
        /** 모루에서 number번째 것을 만든다. */
        CRAFT,
        /** 모루에서 가방의 number번째 것에 별을 붙인다. */
        STAR,
        /** 모루에서 가방의 number번째 것의 잠재능력을 다시 뽑는다. */
        CUBE,
        /** 모루에서 가방의 number번째 부서진 무기를 고친다. */
        REPAIR,
        /** 모루에서 가방의 number번째 여명의 유물을 여신의 조각이나 에메랄드로 강화한다. */
        DAWN_SHARDS, DAWN_EMERALDS,
        /** 겹친 여명의 유물을 부순다. */
        DAWN_CRUSH,
        /** 모루에서 주문서의 재를 number번째 보스의 주문서로 바꾼다. */
        SCROLL,
        /** 가방의 (number / 16)번째 무기에서 (number % 16)번째 힘을 지운다. */
        ERASE,
        /** 가방의 number번째 무기에서 타 버린 칸 하나를 되살린다. */
        RESTORE,
        /** 부적을 모두 올려 두거나 가져간다. */
        CHARM_PUT, CHARM_TAKE
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(number);
    }

    public static MythAction read(FriendlyByteBuf buffer) {
        return new MythAction(buffer.readEnum(Kind.class), buffer.readBlockPos(), buffer.readVarInt());
    }

    void run(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        if (kind == Kind.GARDEN) {
            MedusaShield.garden(player);
            return;
        }
        if (!player.level().isLoaded(pos) || !(player.level().getBlockEntity(pos) instanceof GodsAnvilEntity anvil)) return;
        switch (kind) {
            case CRAFT -> {
                if (number >= 0 && number < AnvilRecipe.values().length) anvil.craft(player, AnvilRecipe.values()[number]);
            }
            case STAR -> anvil.star(player, number);
            case CUBE -> anvil.cube(player, number);
            case REPAIR -> anvil.repair(player, number);
            case DAWN_SHARDS -> anvil.upgrade(player, number, true);
            case DAWN_EMERALDS -> anvil.upgrade(player, number, false);
            case DAWN_CRUSH -> {
                if (anvil.isNear(player)) Boons.crush(player, number);
            }
            case SCROLL -> {
                if (number >= 0 && number < Engraving.TRADED.size()) anvil.trade(player, Engraving.TRADED.get(number));
            }
            case ERASE, RESTORE -> {
                int slot = kind == Kind.ERASE ? number / 16 : number;
                if (!anvil.isNear(player) || slot < 0 || slot >= player.getInventory().getContainerSize()) return;
                ItemStack weapon = player.getInventory().getItem(slot);
                if (weapon.isEmpty()) return;
                if (kind == Kind.ERASE) Carving.erase(player, weapon, number % 16);
                else Carving.restore(player, weapon);
            }
            case CHARM_PUT -> anvil.putCharms(player);
            case CHARM_TAKE -> anvil.takeCharms(player);
            default -> { }
        }
    }
}
