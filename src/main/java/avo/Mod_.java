package avo;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = "avo", name = "Тайна Авокадо", version = "1.0", acceptedMinecraftVersions = "[1.12.2]")
public class Mod_ {
    @Mod.Instance("avo") public static Mod_ instance;
    static final Item NOTE = new Items_.Note().setRegistryName("avo", "note");
    static final Item KEY = new Items_.Key().setRegistryName("avo", "key");
    static final Item TREAT = new Items_.Treat().setRegistryName("avo", "treat");
    static final Item FANG = new Items_.Fang().setRegistryName("avo", "fang");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        EntityRegistry.registerModEntity(new ResourceLocation("avo", "avocado"), EntityAvocado.class,
                "avo.avocado", 1, this, 64, 3, true);
    }

    @Mod.EventHandler
    public void start(FMLServerStartingEvent e) { e.registerServerCommand(new Command_()); }

    @Mod.EventBusSubscriber(modid = "avo")
    public static class Common {
        @SubscribeEvent
        public static void items(RegistryEvent.Register<Item> e) {
            Item[] all = {NOTE, KEY, TREAT, FANG};
            for (Item i : all) {
                i.setUnlocalizedName("avo." + i.getRegistryName().getResourcePath());
                i.setCreativeTab(CreativeTabs.MISC);
                e.getRegistry().register(i);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = "avo", value = Side.CLIENT)
    public static class Client {
        @SubscribeEvent
        public static void models(ModelRegistryEvent e) {
            Item[] all = {NOTE, KEY, TREAT, FANG};
            for (Item i : all)
                ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
            RenderingRegistry.registerEntityRenderingHandler(EntityAvocado.class, m -> new RenderAvocado(m));
        }
    }
}
