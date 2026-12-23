package avo;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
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
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;

/* Глава 1. Этапы: 0 пропажа, 1 Подлунье, 2 мельник, 3 маяк, 4 роща, 5 святилище, 6 бой, 7 конец главы */
@Mod.EventBusSubscriber(modid = "avo")
public class Story {
    private static final Map<UUID, Deque<String>> SCENE = new HashMap<>();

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
    static boolean has(EntityPlayer p, Item i) { return p.inventory.hasItemStack(new ItemStack(i)); }
    static void take(EntityPlayer p, Item i) { p.inventory.clearMatchingItems(i, -1, 1, null); }

    /* сцена: реплики появляются по очереди */
    static void scene(EntityPlayer p, String... lines) {
        SCENE.computeIfAbsent(p.getUniqueID(), k -> new ArrayDeque<>()).addAll(Arrays.asList(lines));
    }

    static void option(EntityPlayer p, String id, String text) {
        TextComponentString c = new TextComponentString("  ▶ " + text);
        c.getStyle().setColor(TextFormatting.AQUA)
                .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/avo " + id));
        p.sendMessage(c);
    }

    static void goal(EntityPlayer p) {
        String[] g = {"Найди следы Авокадо (ошейник, клок шерсти, медальон), сделай факел и скрафти из всего этого лунный фонарь.",
                "Поговори с Тишей у колодца.",
                "Мельница на востоке. Мельнику нужен хлеб памяти: 3 пшеницы и синяя орхидея.",
                "Маяк на западе. Ответь на вопросы Фомы.",
                "Ткачиха на юге, роща колоколов на севере.",
                "Скрафти колокольчик (3 золота из маяка + лента) и неси в святилище на северо-востоке.",
                "Одолей Забвение!",
                "Первая глава пройдена."};
        say(p, "§eЦель: " + g[get(p, "stage")]);
    }

    static void clue(EntityPlayer p, Item i, int dx, int dz) {
        BlockPos at = p.world.getTopSolidOrLiquidBlock(new BlockPos(p).add(dx, 0, dz));
        EntityItem e = new EntityItem(p.world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, new ItemStack(i));
        e.setGlowing(true);
        e.setNoDespawn();
        p.world.spawnEntity(e);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        EntityPlayer p = e.player;
        if (get(p, "started") == 1) return;
        set(p, "started", 1);
        p.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 160));
        give(p, Mod_.NOTE, 1);
        clue(p, Mod_.COLLAR, 9, 2);
        clue(p, Mod_.FUR, -7, 8);
        clue(p, Mod_.MEDAL, 2, -11);
        scene(p, "§7Ты просыпаешься. За окном ещё темно.", "Вероника: Авокадо? Песик, ты где?",
                "§7Миска полная. Лежанка холодная.", "Вероника: Он никогда не пропускает завтрак...",
                "§7Где-то рядом что-то слабо светится. Осмотрись.");
    }

    static void readNote(EntityPlayer p) {
        say(p, "§oЗаписка неровными буквами: «Не ищи. Я скоро забуду дорогу домой, и так будет лучше. А.»");
        goal(p);
    }

    /* старый ключ-косточка теперь напоминает цель */
    static void useKey(EntityPlayer p) { goal(p); }

    static void lantern(EntityPlayer p) {
        if (!(p instanceof EntityPlayerMP)) return;
        if (p.dimension == Mod_.DIM) { p.changeDimension(0, (w, en, yaw) -> {
            BlockPos s = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
            en.setLocationAndAngles(s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5, 0, 0);
        }); return; }
        p.changeDimension(Mod_.DIM, new World_.Tp());
        if (get(p, "stage") == 0) {
            set(p, "stage", 1);
            give(p, Mod_.FANG, 1);
            scene(p, "§5Свет фонаря гаснет, а небо остаётся сиреневым.",
                    "Олег (записка на рукояти меча): «Ника, я пошёл вперёд. Это тебе. Не геройствуй без ужина».",
                    "§7У колодца кто-то машет фонарём.");
        }
    }

    static void talkNpc(EntityPlayer p, int kind) {
        int s = get(p, "stage");
        if (kind == 0) {
            if (s == 1) {
                set(p, "stage", 2);
                scene(p, "Тиша: Новенькая! Быстро скажи своё имя, пока помнишь.", "Вероника: Вероника. Я ищу собаку.",
                        "Тиша: Серый, с бородой, белые лапы? Это не собака. Это Хранитель имён.",
                        "Тиша: Пока он помнил нас, мы были. Он ушёл, и мы тускнеем.",
                        "Тиша: Мельник его видел. Только он забыл даже себя. Иди на восток.");
            } else say(p, "Тиша: " + (s < 3 ? "Мельника будит только запах хлеба с синей орхидеей." : "Я всё ещё помню твоё имя. Это хорошо."));
        } else if (kind == 1) {
            if (s == 2 && has(p, Mod_.BREAD)) {
                take(p, Mod_.BREAD);
                set(p, "stage", 3);
                scene(p, "§7Он долго нюхает хлеб.", "Мельник: Орхидеи... Так пекла моя жена. Меня зовут Бран!",
                        "Бран: Пёс приходил в полнолуние. Сказал, что устал помнить за всех.",
                        "Бран: Ещё он повторял: «Ила не виновата». Спроси Фому на маяке, он всё записывает.");
            } else say(p, s < 2 ? "Мельник: Я вас знаю? Я себя-то не знаю." : s == 2
                    ? "Мельник: Пахло чем-то... хлебом? И синими цветами." : "Бран: Бран. Бран. Повторяю, чтобы не потерять.");
        } else if (kind == 2) {
            if (s == 3) quiz(p, 0);
            else say(p, "Фома: " + (s < 3 ? "Без имени свидетеля я ничего не открою." : "Лента у ткачихи, золото в моём сундуке."));
        } else {
            if (s == 4 && get(p, "ribbon") == 0) {
                set(p, "ribbon", 1);
                scene(p, "Ила: Я распускаю этот мир нитка за ниткой. За ним, в другом, осталась моя дочь Лада.",
                        "Ила: Хранитель отказался открыть дверь и убежал к вам. Стал простым псом.",
                        "Ила: Хочешь ленту Лады? Разбуди колокола в роще. Она пела так:",
                        "§d«Сначала небо, потом кровь разбитой коленки, за ней трава, а солнце последним»");
            } else say(p, s < 4 ? "Ила: Уходи. Ты ещё ничего не знаешь."
                    : "Ила: Небо, коленка, трава, солнце. Север, в роще.");
        }
    }

    static void quiz(EntityPlayer p, int q) {
        set(p, "quiz", q);
        String[][] t = {{"Как зовут мельника?", "Бран", "Фома", "Яр"},
                {"Что Хранитель устал делать?", "Охранять дом", "Помнить за всех", "Гулять"},
                {"О ком он сказал «не виновата»?", "О Тише", "О Веронике", "Об Иле"}};
        say(p, "Фома: " + t[q][0]);
        for (int i = 1; i <= 3; i++) option(p, "q" + q + "_" + i, t[q][i]);
    }

    static void talkAvocado(EntityPlayer p) {
        say(p, get(p, "stage") >= 7 ? "Авокадо: Пойдём дальше вместе. Только сначала почеши за ухом."
                : "Авокадо тихо скулит и жмётся к твоим ногам.");
    }

    static void memory(EntityPlayer p) {
        say(p, "Авокадо: Я помню, как ты несла меня домой. Это имя я не отдам: Вероника.");
    }

    static void choose(EntityPlayer p, String id) {
        int s = get(p, "stage");
        if (id.equals("help")) goal(p);
        else if (id.equals("reset")) {
            for (String k : new String[]{"stage", "started", "love", "ribbon", "puzzle", "quiz"}) set(p, k, 0);
        } else if (id.equals("call") && s >= 6) {
            for (Object o : p.world.loadedEntityList) if (o instanceof EntityAvocado) ((EntityAvocado) o).setDead();
            avocado(p.world, new BlockPos(p));
        } else if (s == 3 && id.startsWith("q" + get(p, "quiz") + "_")) {
            int q = get(p, "quiz");
            if (!id.equals(new String[]{"q0_1", "q1_2", "q2_3"}[q])) {
                say(p, "Фома: Неверно. Вспомни, что говорил мельник, и приходи снова.");
                set(p, "quiz", 0);
            } else if (q < 2) quiz(p, q + 1);
            else {
                set(p, "stage", 4);
                scene(p, "Фома: Запомнила. Тогда слушай.", "Фома: Ткачиха Ила была ему другом. Потом перестала.",
                        "Фома: Чтобы его позвать, нужен колокольчик: золото из моего сундука и лента её дочери.");
            }
        }
    }

    static void avocado(World w, BlockPos pos) {
        EntityAvocado a = new EntityAvocado(w);
        a.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        w.spawnEntity(a);
    }

    @SubscribeEvent
    public static void click(PlayerInteractEvent.RightClickBlock e) {
        World w = e.getWorld();
        if (w.isRemote || e.getHand() != EnumHand.MAIN_HAND || w.provider.getDimension() != Mod_.DIM) return;
        EntityPlayer p = e.getEntityPlayer();
        BlockPos pos = e.getPos();
        Block b = w.getBlockState(pos).getBlock();
        int s = get(p, "stage");
        if (s == 4 && get(p, "ribbon") == 1 && pos.getZ() < -80 && pos.getX() < 50) {
            Block[] order = {Blocks.LAPIS_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.EMERALD_BLOCK, Blocks.GOLD_BLOCK};
            if (!Arrays.asList(order).contains(b)) return;
            int i = get(p, "puzzle");
            i = b == order[Math.min(i, 3)] ? i + 1 : 0;
            set(p, "puzzle", i);
            say(p, i == 0 ? "Колокол фальшивит. Мелодия сбилась." : "Дзынь... " + i + "/4");
            if (i == 4) {
                set(p, "stage", 5);
                give(p, Mod_.RIBBON, 1);
                say(p, "С ветки падает детская лента.");
            }
        } else if (s == 5 && b == Blocks.END_ROD && has(p, Mod_.BELL)) {
            take(p, Mod_.BELL);
            set(p, "stage", 6);
            avocado(w, pos.add(2, 0, 0));
            scene(p, "§6Колокольчик звенит. По ступеням стучат белые лапы.", "Авокадо: Ты нашла меня. Зря. И хорошо.",
                    "Авокадо: Я тысячу лет помнил каждое имя. А потом одно забыл: Лада.",
                    "Авокадо: Ила решила, что я стёр его нарочно. Я испугался и сбежал. У вас можно было просто быть псом.",
                    "§8Туман сгущается. Это то, что приходит за забытыми.", "Авокадо: Ника, бей! Оно хочет твоё имя!");
            EntityWitherSkeleton m = new EntityWitherSkeleton(w);
            m.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 6.5);
            m.setCustomNameTag("Забвение");
            m.addTag("avo_boss");
            m.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(80);
            m.setHealth(80);
            m.enablePersistence();
            w.spawnEntity(m);
        } else if (s == 6 && b == Blocks.END_ROD && w.getEntitiesWithinAABB(EntityWitherSkeleton.class,
                new net.minecraft.util.math.AxisAlignedBB(pos).grow(60)).isEmpty()) {
            set(p, "stage", 5);
            give(p, Mod_.BELL, 1);
            say(p, "Туман ускользнул. Позвони ещё раз.");
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity().world.isRemote || !e.getEntity().getTags().contains("avo_boss")) return;
        for (EntityPlayer p : e.getEntity().world.playerEntities)
            if (get(p, "stage") == 6) {
                set(p, "stage", 7);
                scene(p, "§7Туман распадается на тысячи шёпотов. Это имена.",
                        "Авокадо: Одно я поймал. «Лада». Она жива, Ника. За той дверью.",
                        "Авокадо: Но дверь открывается моим сердцем. Поможешь придумать другой ключ?",
                        "§dКонец первой главы. С любовью, Олег.");
            }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote || e.phase != TickEvent.Phase.END || p.ticksExisted % 60 != 0) return;
        Deque<String> q = SCENE.get(p.getUniqueID());
        if (q != null && !q.isEmpty()) {
            say(p, q.poll());
            if (q.isEmpty()) goal(p);
        }
    }
}
