package avo;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.items.ItemHandlerHelper;

/* Этапы: 0 записка, 1 лес, 2 деревня, 3 пещеры, 4 храм, 5 между мирами, 6 источник, 7 финал */
@Mod.EventBusSubscriber(modid = "avo")
public class Story {
    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
    static int get(EntityPlayer p, String k) { return data(p).getInteger("avo_" + k); }
    static void set(EntityPlayer p, String k, int v) { data(p).setInteger("avo_" + k, v); }
    static void add(EntityPlayer p, String k, int v) { set(p, k, get(p, k) + v); }
    static void say(EntityPlayer p, String text) { p.sendMessage(new TextComponentString(text)); }
    static void give(EntityPlayer p, Item i, int n) { ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(i, n)); }

    static void option(EntityPlayer p, String id, String text) {
        TextComponentString c = new TextComponentString("  ▶ " + text);
        c.getStyle().setColor(TextFormatting.AQUA)
                .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/avo " + id));
        p.sendMessage(c);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        EntityPlayer p = e.player;
        if (get(p, "started") == 1) return;
        set(p, "started", 1);
        give(p, Mod_.NOTE, 1);
        say(p, "Вероника, дома подозрительно тихо. Авокадо пропал. На его лежанке лежит записка...");
    }

    static void readNote(EntityPlayer p) {
        say(p, "Записка: «АВОКАДО. Долг пришло время вернуть. Ищи белые следы».");
        if (get(p, "stage") == 0) {
            set(p, "stage", 1);
            give(p, Mod_.KEY, 1);
            give(p, Mod_.TREAT, 5);
            say(p, "Под запиской тёплый ключ-косточка. ПКМ: идти по следу. Shift+ПКМ: домой.");
        } else if (!p.inventory.hasItemStack(new ItemStack(Mod_.KEY))) give(p, Mod_.KEY, 1);
    }

    static void useKey(EntityPlayer p) {
        if (p.dimension != 0) { say(p, "Ключ работает только в обычном мире."); return; }
        NBTTagCompound d = data(p);
        if (p.isSneaking()) {
            if (d.hasKey("avo_hy")) p.setPositionAndUpdate(d.getDouble("avo_hx"), d.getDouble("avo_hy"), d.getDouble("avo_hz"));
            return;
        }
        int stage = get(p, "stage");
        if (stage < 1 || stage > 6) { say(p, "Ключ остыл. История завершена (/avo reset, чтобы начать заново)."); return; }
        if (p.posY < 140 || p.posX < 9000) {
            d.setDouble("avo_hx", p.posX); d.setDouble("avo_hy", p.posY); d.setDouble("avo_hz", p.posZ);
        }
        travel(p, stage);
    }

    static void travel(EntityPlayer p, int stage) {
        World w = p.world;
        BlockPos c = new BlockPos(10000 + stage * 200, 150, 10000);
        Block[] floors = {Blocks.GRASS, Blocks.PLANKS, Blocks.STONE, Blocks.PRISMARINE, Blocks.END_STONE, Blocks.QUARTZ_BLOCK};
        for (int x = -10; x <= 10; x++)
            for (int z = -10; z <= 10; z++) {
                put(w, c.add(x, -1, z), floors[stage - 1]);
                boolean edge = Math.abs(x) == 10 || Math.abs(z) == 10;
                for (int y = 0; y < 3; y++) put(w, c.add(x, y, z), edge ? Blocks.GLASS : Blocks.AIR);
            }
        for (int x = -8; x <= 8; x += 16)
            for (int z = -8; z <= 8; z += 16) put(w, c.add(x, -1, z), Blocks.SEA_LANTERN);
        p.setPositionAndUpdate(c.getX() + 0.5, c.getY() + 0.1, c.getZ() - 6.5);
        for (Entity en : w.getEntitiesWithinAABB(Entity.class, p.getEntityBoundingBox().grow(40)))
            if (en.getTags().contains("avo_temp") || en instanceof EntityAvocado) en.setDead();

        if (stage == 1) {
            say(p, "§2Заброшенный лес воспоминаний. §fНайди 3 осколка памяти (кликни по светящимся блокам под деревьями).");
            int[][] t = {{-6, 0}, {6, 2}, {0, 7}};
            for (int[] a : t) {
                BlockPos b = c.add(a[0], 0, a[1]);
                put(w, b, Blocks.SEA_LANTERN);
                for (int y = 1; y < 4; y++) put(w, b.add(0, y, 0), Blocks.LOG);
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) put(w, b.add(x, 4, z), Blocks.LEAVES);
            }
            set(p, "shards", 0);
        } else if (stage == 2) {
            say(p, "§6Деревня потерянных душ. §fПоговори со старостой. Кажется, тут есть и знакомое лицо...");
            npc(w, c.add(0, 0, 3), "Староста Эйра");
            npc(w, c.add(4, 0, -3), "Олег");
        } else if (stage == 3) {
            say(p, "§bХрустальные пещеры. §fПобеди Тень Собирателя! За колонной есть тайник.");
            for (int y = 0; y < 3; y++) put(w, c.add(7, y, 6), Blocks.GLOWSTONE);
            put(w, c.add(8, 0, 7), Blocks.EMERALD_ORE);
            EntityWitherSkeleton b = new EntityWitherSkeleton(w);
            b.setPosition(c.getX() + 0.5, c.getY(), c.getZ() + 6.5);
            b.setCustomNameTag("Тень Собирателя");
            b.addTag("avo_temp"); b.addTag("avo_boss");
            b.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(60);
            b.setHealth(60);
            b.enablePersistence();
            w.spawnEntity(b);
        } else if (stage == 4) {
            say(p, "§3Затонувший храм. §fНадпись: «Сначала солнце прогулки, потом трава под лапами, в конце блеск твоих глаз».");
            put(w, c.add(4, 0, 4), Blocks.DIAMOND_BLOCK);
            put(w, c.add(0, 0, 4), Blocks.GOLD_BLOCK);
            put(w, c.add(-4, 0, 4), Blocks.EMERALD_BLOCK);
            set(p, "puzzle", 0);
        } else if (stage == 5) {
            say(p, "§5Царство между мирами. §fАвокадо здесь! Поговори с ним, потом с Морвеном.");
            avocado(w, c.add(2, 0, 0));
            npc(w, c.add(0, 0, 6), "Морвен");
        } else {
            say(p, "§eИсточник силы Авокадо. §fПодойди и поговори с Авокадо. Пора решать.");
            put(w, c.add(0, 0, 5), Blocks.BEACON);
            avocado(w, c.add(0, 0, 2));
        }
    }

    static void put(World w, BlockPos pos, Block b) { w.setBlockState(pos, b.getDefaultState()); }

    static void npc(World w, BlockPos pos, String name) {
        EntityVillager v = new EntityVillager(w);
        v.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        prepare(v, name);
        w.spawnEntity(v);
    }
    static void prepare(EntityLiving v, String name) {
        v.setCustomNameTag(name);
        v.setAlwaysRenderNameTag(true);
        v.setNoAI(true);
        v.setEntityInvulnerable(true);
        v.enablePersistence();
        v.addTag("avo_temp");
    }
    static void avocado(World w, BlockPos pos) {
        EntityAvocado a = new EntityAvocado(w);
        a.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        w.spawnEntity(a);
    }

    @SubscribeEvent
    public static void talk(PlayerInteractEvent.EntityInteract e) {
        Entity t = e.getTarget();
        if (!(t instanceof EntityVillager) || !t.getTags().contains("avo_temp")) return;
        e.setCanceled(true);
        EntityPlayer p = e.getEntityPlayer();
        if (e.getWorld().isRemote || e.getHand() != EnumHand.MAIN_HAND) return;
        String n = t.getCustomNameTag();
        int stage = get(p, "stage");
        if (n.equals("Олег")) {
            if (get(p, "fang") == 0) {
                set(p, "fang", 1);
                give(p, Mod_.FANG, 1);
                say(p, "Олег: Ника! Я пошёл по следам раньше тебя. Держи Клык памяти. Я всегда прикрою.");
            } else say(p, "Олег: Ты справишься. А ужин с меня.");
        } else if (n.equals("Староста Эйра") && stage == 2) {
            say(p, "Эйра: Авокадо когда-то был Стражем двери между мирами. Веришь мне?");
            option(p, "trust", "Верю. Расскажи, где он");
            option(p, "doubt", "Ты что-то скрываешь");
        } else if (n.equals("Морвен") && stage == 5) {
            say(p, "Морвен: Его сердце открывает проход. Я лишь хочу вернуть свой погибший мир.");
            option(p, "help", "Мы поможем найти другой способ");
            option(p, "fight", "Ты не тронешь мою собаку");
        }
    }

    static void talkAvocado(EntityPlayer p) {
        int stage = get(p, "stage");
        if (stage == 6) {
            say(p, "Авокадо: Я сбежал, чтобы беда не пришла в наш дом. Что мне делать с силой, Ника?");
            option(p, "home", "Отдай силу. Пойдём домой");
            option(p, "guard", "Останься Стражем, я буду навещать");
            if (get(p, "love") >= 3) option(p, "both", "Мы будем охранять дверь вместе");
        } else if (stage == 5) say(p, "Авокадо: Гав! ...Да, я умею говорить. Только не говори Олегу, что я съел его носок.");
        else say(p, "Авокадо виляет хвостом и кладёт белую лапу тебе на ногу.");
    }

    static void memory(EntityPlayer p) {
        String m = get(p, "trust") == 1 ? "Помнишь, ты поверила Эйре? Ты всегда веришь в хорошее."
                : "Помнишь деревню? Осторожность тебе идёт.";
        say(p, "Авокадо: " + m);
    }

    static void choose(EntityPlayer p, String id) {
        int stage = get(p, "stage");
        if (id.equals("reset")) {
            for (String k : new String[]{"stage", "love", "trust", "fang", "shards", "puzzle", "started"}) set(p, k, 0);
            give(p, Mod_.NOTE, 1);
        } else if (id.equals("call") && stage >= 5) {
            for (Entity en : p.world.loadedEntityList) if (en instanceof EntityAvocado) en.setDead();
            avocado(p.world, new BlockPos(p));
        } else if (stage == 2 && (id.equals("trust") || id.equals("doubt"))) {
            set(p, "trust", id.equals("trust") ? 1 : 0);
            set(p, "stage", 3);
            say(p, "Эйра: Он ушёл в пещеры, уводя Собирателя от тебя. Используй ключ снова.");
        } else if (stage == 5 && (id.equals("help") || id.equals("fight"))) {
            add(p, "love", id.equals("help") ? 1 : 0);
            set(p, "stage", 6);
            say(p, id.equals("help") ? "Морвен опускает руки: «Идите к Источнику. Я подожду»."
                    : "Морвен исчезает в тумане: «Тогда решайте у Источника».");
            say(p, "Используй ключ снова.");
        } else if (stage == 6 && (id.equals("home") || id.equals("guard") || id.equals("both") && get(p, "love") >= 3)) {
            set(p, "stage", 7);
            if (id.equals("home")) say(p, "§6Концовка «Просто пёс»: сила угасла, зато по вечерам он снова храпит у твоих ног.");
            else if (id.equals("guard")) say(p, "§9Концовка «Страж»: Авокадо остался у двери. Каждую ночь у порога появляются белые следы.");
            else say(p, "§dНастоящая концовка «Стая»: дверь открыта только вам. Ты, Авокадо и Олег, который опять несёт ужин.");
            say(p, "§cС любовью, Олег.");
        }
    }

    @SubscribeEvent
    public static void click(PlayerInteractEvent.RightClickBlock e) {
        World w = e.getWorld();
        if (w.isRemote || e.getHand() != EnumHand.MAIN_HAND) return;
        EntityPlayer p = e.getEntityPlayer();
        BlockPos pos = e.getPos();
        if (pos.getX() < 9000 || pos.getY() < 150) return;
        Block b = w.getBlockState(pos).getBlock();
        int stage = get(p, "stage");
        if (stage == 1 && b == Blocks.SEA_LANTERN && pos.getY() == 150) {
            put(w, pos, Blocks.LOG);
            add(p, "shards", 1);
            String[] m = {"Щенок дрожит под дождём, и ты несёшь его домой.", "Первая прогулка: белые лапы в луже.",
                    "Дверь из света. Кто-то зовёт его: «Страж»."};
            int n = get(p, "shards");
            say(p, "Воспоминание " + n + "/3: " + m[Math.min(n, 3) - 1]);
            if (n >= 3) { set(p, "stage", 2); say(p, "Следы ведут дальше. Используй ключ."); }
        } else if (stage == 3 && b == Blocks.EMERALD_ORE) {
            put(w, pos, Blocks.AIR);
            give(p, Mod_.TREAT, 5);
            add(p, "love", 1);
            say(p, "Тайник! Печенье и старый ошейник. (Дружба +1)");
        } else if (stage == 4 && (b == Blocks.GOLD_BLOCK || b == Blocks.EMERALD_BLOCK || b == Blocks.DIAMOND_BLOCK)) {
            Block[] order = {Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK};
            int i = get(p, "puzzle");
            i = b == order[Math.min(i, 2)] ? i + 1 : 0;
            set(p, "puzzle", i);
            say(p, i == 0 ? "Вода булькает. Неверно, начни сначала." : "Щёлк! " + i + "/3");
            if (i == 3) { set(p, "stage", 5); say(p, "Храм открыт. Используй ключ."); }
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity().world.isRemote || !e.getEntity().getTags().contains("avo_boss")) return;
        for (EntityPlayer p : e.getEntity().world.playerEntities)
            if (get(p, "stage") == 3) { set(p, "stage", 4); say(p, "Тень рассеялась. Используй ключ."); }
    }
}
