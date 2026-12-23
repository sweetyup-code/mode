package avo;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class Npc extends EntityCreature {
    static final String[] NAMES = {"Тиша, фонарщица", "Мельник без имени", "Фома, смотритель маяка", "Ила, ткачиха"};
    private static final DataParameter<Integer> KIND = EntityDataManager.createKey(Npc.class, DataSerializers.VARINT);

    public Npc(World w) {
        super(w);
        setSize(0.6F, 1.8F);
        setEntityInvulnerable(true);
        enablePersistence();
        setAlwaysRenderNameTag(true);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(KIND, 0);
    }

    int kind() { return dataManager.get(KIND); }

    void setKind(int k) {
        dataManager.set(KIND, k);
        setCustomNameTag(NAMES[k]);
    }

    @Override
    protected void initEntityAI() { tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 8F)); }

    @Override
    public void writeEntityToNBT(NBTTagCompound t) { super.writeEntityToNBT(t); t.setInteger("kind", kind()); }

    @Override
    public void readEntityFromNBT(NBTTagCompound t) { super.readEntityFromNBT(t); dataManager.set(KIND, t.getInteger("kind")); }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (!world.isRemote && hand == EnumHand.MAIN_HAND) {
            swingArm(EnumHand.MAIN_HAND);
            Story.talkNpc(p, kind());
        }
        return true;
    }
}
