package avo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = "avo")
public class Sounds {
    /* зона, этап, осколки, загадка */
    private static final Map<UUID, int[]> LAST = new HashMap<>();

    private static void play(EntityPlayer p, SoundEvent s, SoundCategory c, float volume, float pitch) {
        p.world.playSound(null, p.posX, p.posY, p.posZ, s, c, volume, pitch);
    }

    private static void sfx(EntityPlayer p, SoundEvent s, float pitch) {
        play(p, s, SoundCategory.PLAYERS, 1F, pitch);
    }

    private static void music(EntityPlayer p, SoundEvent s) {
        if (p.getServer() != null)
            p.getServer().getCommandManager().executeCommand(p.getServer(), "stopsound " + p.getName() + " record");
        if (s != null) play(p, s, SoundCategory.RECORDS, 4F, 1F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote || e.phase != TickEvent.Phase.END || p.ticksExisted % 10 != 0) return;

        int zone = p.dimension == 0 && p.posY >= 145 && p.posX > 9900
                ? (int) Math.round((p.posX - 10000) / 200.0) : 0;
        int stage = Story.get(p, "stage");
        if (p.dimension == Mod_.DIM) {
            int[] prev = LAST.get(p.getUniqueID());
            zone = prev == null ? 0 : prev[0];
            for (int i = 0; i < World_.PLACES.length; i++)
                if (Math.hypot(p.posX - World_.PLACES[i][0], p.posZ - World_.PLACES[i][1]) < 30) zone = i + 1;
        }
        int shards = Story.get(p, "shards");
        int puzzle = Story.get(p, "puzzle");
        int[] old = LAST.get(p.getUniqueID());
        if (old == null) old = new int[]{0, stage, shards, puzzle};
        LAST.put(p.getUniqueID(), new int[]{zone, stage, shards, puzzle});

        if (zone != old[0]) {
            sfx(p, SoundEvents.BLOCK_PORTAL_TRAVEL, 1.4F);
            SoundEvent[] tracks = {SoundEvents.RECORD_CAT, SoundEvents.RECORD_STRAD, SoundEvents.RECORD_STAL,
                    SoundEvents.RECORD_MELLOHI, SoundEvents.RECORD_WARD, SoundEvents.RECORD_WAIT};
            music(p, zone >= 1 && zone <= 6 ? tracks[zone - 1] : null);
        }
        if (shards > old[2]) sfx(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F);
        if (puzzle > old[3]) sfx(p, SoundEvents.BLOCK_NOTE_PLING, 0.8F + puzzle * 0.3F);
        if (puzzle < old[3] && stage == 4) sfx(p, SoundEvents.BLOCK_NOTE_BASS, 0.6F);
        if (stage > old[1]) {
            if (stage == 6) sfx(p, SoundEvents.ENTITY_WITHER_SPAWN, 1.3F);
            if (stage == 7) {
                sfx(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1F);
                music(p, SoundEvents.RECORD_CHIRP);
            } else sfx(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1F);
        }

        if (p.ticksExisted % 160 == 0
                && !p.world.getEntitiesWithinAABB(EntityAvocado.class, p.getEntityBoundingBox().grow(12)).isEmpty())
            play(p, SoundEvents.ENTITY_WOLF_PANT, SoundCategory.NEUTRAL, 1F, 1.1F);
    }

    @SubscribeEvent
    public static void pet(PlayerInteractEvent.EntityInteract e) {
        if (e.getWorld().isRemote || e.getHand() != EnumHand.MAIN_HAND) return;
        if (e.getTarget() instanceof EntityAvocado)
            play(e.getEntityPlayer(), SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 1F, 1.2F);
    }
}
