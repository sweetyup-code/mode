package avo;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.DimensionType;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.DimensionManager;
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
    static final int DIM = 77;
    static DimensionType MOON;
    static final Item NOTE = new Items_.Note().setRegistryName("avo", "note");
    static final Item KEY = new Items_.Key().setRegistryName("avo", "key");
    static final Item TREAT = new Items_.Treat().setRegistryName("avo", "treat");
    static final Item FANG = new Items_.Fang().setRegistryName("avo", "fang");
    static final Item COLLAR = plain("collar"), FUR = plain("fur"), MEDAL = plain("medal"),
            BREAD = plain("bread"), RIBBON = plain("ribbon"), BELL = plain("bell");

    static final Item JOURNAL = new Items_.Journal().setRegistryName("avo", "journal");

    private static Item plain(String n) { return new Item().setRegistryName("avo", n); }
    private static Item[] all() {
        return new Item[]{NOTE, KEY, TREAT, FANG, COLLAR, FUR, MEDAL, BREAD, RIBBON, BELL, JOURNAL};
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Net.init();
        EntityRegistry.registerModEntity(new ResourceLocation("avo", "avocado"), EntityAvocado.class,
                "avo.avocado", 1, this, 64, 3, true);
        EntityRegistry.registerModEntity(new ResourceLocation("avo", "npc"), Npc.class,
                "avo.npc", 2, this, 64, 3, true);
        MOON = DimensionType.register("podlunie", "_podlunie", DIM, World_.Provider.class, false);
        DimensionManager.registerDimension(DIM, MOON);
    }

    @Mod.EventHandler
    public void start(FMLServerStartingEvent e) { e.registerServerCommand(new Command_()); }

    @Mod.EventBusSubscriber(modid = "avo")
    public static class Common {
        @SubscribeEvent
        public static void items(RegistryEvent.Register<Item> e) {
            for (Item i : all()) {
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
            for (Item i : all())
                ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
            RenderingRegistry.registerEntityRenderingHandler(EntityAvocado.class, m -> new RenderAvocado(m));
            RenderingRegistry.registerEntityRenderingHandler(Npc.class, m -> new RenderNpc(m));
        }
    }
}
