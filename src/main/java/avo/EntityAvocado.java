package avo;

import java.util.List;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityAvocado extends EntityCreature {
    public EntityAvocado(World w) {
        super(w);
        setSize(0.6F, 0.8F);
        setCustomNameTag("Авокадо");
        setAlwaysRenderNameTag(true);
        enablePersistence();
        setEntityInvulnerable(true);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIWatchClosest(this, EntityPlayer.class, 8F));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote || ticksExisted % 10 != 0) return;
        EntityPlayer p = world.getClosestPlayerToEntity(this, 64);
        if (p == null) return;
        double d = getDistanceSq(p);
        if (d > 196) setPositionAndUpdate(p.posX, p.posY, p.posZ);
        else if (d > 9) getNavigator().tryMoveToEntityLiving(p, 1.1D);
        if (ticksExisted % 100 == 0) {
            List<EntityMob> mobs = world.getEntitiesWithinAABB(EntityMob.class, getEntityBoundingBox().grow(10));
            if (!mobs.isEmpty()) Story.say(p, "Авокадо: Ррр... ГАВ! Рядом кто-то злой!");
        }
        if (ticksExisted % 900 == 0) Story.memory(p);
    }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
        ItemStack s = p.getHeldItem(hand);
        if (s.getItem() == Mod_.TREAT) {
            s.shrink(1);
            Story.add(p, "love", 1);
            Story.say(p, "Авокадо радостно хрустит и виляет хвостом. (Дружба +1)");
            ((WorldServer) world).spawnParticle(EnumParticleTypes.HEART, posX, posY + 1, posZ, 7, 0.4, 0.3, 0.4, 0.0);
        } else Story.talkAvocado(p);
        return true;
    }
}
