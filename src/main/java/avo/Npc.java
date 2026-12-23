package avo;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class Npc extends EntityCreature {
    static final String[] NAMES = {"Тиша, фонарщица", "Мельник", "Фома, смотритель маяка", "Ила, ткачиха"};
    private static final DataParameter<Integer> KIND = EntityDataManager.createKey(Npc.class, DataSerializers.VARINT);

    public Npc(World w) {
        super(w);
        setSize(0.6F, 1.8F);
        setEntityInvulnerable(true);
        enablePersistence();
        setAlwaysRenderNameTag(true);
    }

    @Override protected void entityInit() { super.entityInit(); dataManager.register(KIND, 0); }
    int kind() { return dataManager.get(KIND); }
    void setKind(int k) { dataManager.set(KIND, k); setCustomNameTag(NAMES[k]); }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIMoveTowardsRestriction(this, 0.6D));
        tasks.addTask(3, new EntityAIWanderAvoidWater(this, 0.5D));
        tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 10F));
        tasks.addTask(5, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
    }

    @Override
    public void onLivingUpdate() {
        updateArmSwingProgress();
        super.onLivingUpdate();
        if (world.isRemote) return;
        EntityPlayer p = world.getClosestPlayerToEntity(this, 3.5);
        if (p != null) { getNavigator().clearPath(); getLookHelper().setLookPositionWithEntity(p, 30F, 30F); }
    }

    void emote(EnumParticleTypes t) {
        ((WorldServer) world).spawnParticle(t, posX, posY + 2.2, posZ, 5, 0.3, 0.2, 0.3, 0.0);
    }

    @Override public void writeEntityToNBT(NBTTagCompound t) {
        super.writeEntityToNBT(t);
        t.setInteger("kind", kind());
        t.setLong("home", getHomePosition().toLong());
    }

    @Override public void readEntityFromNBT(NBTTagCompound t) {
        super.readEntityFromNBT(t);
        dataManager.set(KIND, t.getInteger("kind"));
        setHomePosAndDistance(BlockPos.fromLong(t.getLong("home")), 6);
    }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (!world.isRemote && hand == EnumHand.MAIN_HAND) {
            swingArm(EnumHand.MAIN_HAND);
            getLookHelper().setLookPositionWithEntity(p, 30F, 30F);
            Story.talkNpc(p, this);
        }
        return true;
    }
}
