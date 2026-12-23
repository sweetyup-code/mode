package avo;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class Items_ {
    public static class Note extends Item {
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            if (!w.isRemote) Story.readNote(p);
            return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
        }
    }
    public static class Key extends Item {
        public Key() { setMaxStackSize(1); }
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            if (!w.isRemote) Story.lantern(p);
            return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
        }
    }
    public static class Treat extends Item {
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            if (!w.isRemote) {
                p.heal(8F);
                Story.say(p, "Ты перекусила печеньем Авокадо. Вкусно, но он бы обиделся.");
                p.getHeldItem(h).shrink(1);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
        }
    }
    public static class Journal extends Item {
        public Journal() { setMaxStackSize(1); }
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            if (!w.isRemote) Story.useKey(p);
            return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
        }
    }
    public static class Fang extends ItemSword {
        public Fang() { super(Item.ToolMaterial.DIAMOND); }
    }
}
