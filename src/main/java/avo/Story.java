package avo;

import net.minecraft.block.Block;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;

/* Этапы: 0 пропажа, 1 Подлунье, 2 мельник, 3 маяк, 4 роща, 5 святилище, 6 бой, 7 конец главы.
   Реплики: "кто:текст" (0 Тиша, 1 Бран, 2 Фома, 3 Ила, 4 Вероника, 5 Авокадо, 6 рассказчик, 7 Олег) */
@Mod.EventBusSubscriber(modid = "avo")
public class Story {
    static final String[] GOALS = {
            "Найди у дома ошейник, шерсть и медальон. Сделай фонарь (рецепт в дневнике).",
            "Поговори с девочкой у Древа Имён.",
            "Мельница на востоке. Испеки мельнику хлеб памяти.",
            "Маяк на западе. Выслушай Фому и ответь ему.",
            "Поговори с ткачихой на юге. Потом роща колоколов на севере.",
            "Сделай колокольчик и позвони у белого стержня в святилище (северо-восток).",
            "Защити Авокадо: одолей Забвение!",
            "Глава пройдена. Поговори с жителями и найди все огни памяти."};

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
    static int get(EntityPlayer p, String k) { return data(p).getInteger("avo_" + k); }
    static void set(EntityPlayer p, String k, int v) { data(p).setInteger("avo_" + k, v); }
    static void add(EntityPlayer p, String k, int v) { set(p, k, get(p, k) + v); }
    static void say(EntityPlayer p, String text) { p.sendMessage(new TextComponentString(text)); }
    static void dlg(EntityPlayer p, String... lines) { Net.send(p, "D\n" + String.join("\n", lines)); }
    static void give(EntityPlayer p, Item i, int n) { ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(i, n)); }
    static boolean has(EntityPlayer p, Item i) { return p.inventory.hasItemStack(new ItemStack(i)); }
    static void take(EntityPlayer p, Item i) { p.inventory.clearMatchingItems(i, -1, 1, null); }
    static void sync(EntityPlayer p) { Net.send(p, "H\n" + get(p, "stage") + "\n" + GOALS[get(p, "stage")]); }

    static void burst(World w, double x, double y, double z, EnumParticleTypes t, int n) {
        ((WorldServer) w).spawnParticle(t, x, y, z, n, 0.8, 1.0, 0.8, 0.05);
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
        p.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 120));
        give(p, Mod_.NOTE, 1);
        give(p, Mod_.JOURNAL, 1);
        clue(p, Mod_.COLLAR, 9, 2);
        clue(p, Mod_.FUR, -7, 8);
        clue(p, Mod_.MEDAL, 2, -11);
        set(p, "intro", 1);
    }

    static void readNote(EntityPlayer p) {
        dlg(p, "6:Листок в отпечатках лап. Буквы кривые, будто писавший впервые держал карандаш.",
                "5:«Ника. Не ищи меня. Я начал забывать дорогу домой, и лучше уйти, пока я помню, что это был дом».",
                "4:Собаки не пишут записок... Авокадо, что с тобой происходит?");
    }

    static void useKey(EntityPlayer p) { Net.send(p, "J"); }

    static void lantern(EntityPlayer p) {
        if (!(p instanceof EntityPlayerMP)) return;
        burst(p.world, p.posX, p.posY + 1, p.posZ, EnumParticleTypes.PORTAL, 80);
        if (p.dimension == Mod_.DIM) {
            p.changeDimension(0, (w, en, yaw) -> {
                BlockPos s = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
                en.setLocationAndAngles(s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5, 0, 0);
            });
            return;
        }
        p.changeDimension(Mod_.DIM, new World_.Tp());
        if (get(p, "stage") == 0) {
            set(p, "stage", 1);
            give(p, Mod_.FANG, 1);
            dlg(p, "6:Пламя в фонаре вытягивается вверх, и комната складывается, как бумажная.",
                    "4:Это... не наш двор. Небо фиолетовое. А дерево выше любого дома!",
                    "4:Так. Спокойно, Вероника. Ты либо спишь, либо нет. В обоих случаях надо найти собаку.",
                    "7:(записка на рукояти меча) Ника, я увидел свет и прошёл раньше тебя. Иду по следам дальше. Меч тебе. Поешь хоть что-нибудь.",
                    "4:Олег?! Ну конечно. Ушёл первым и даже не разбудил.",
                    "6:У огромного дерева девочка с фонарём смотрит на тебя так, будто увидела привидение.");
        }
    }

    static void talkNpc(EntityPlayer p, Npc n) {
        int s = get(p, "stage"), k = n.kind();
        n.emote(s >= 7 ? EnumParticleTypes.HEART : k == 3 ? EnumParticleTypes.SMOKE_LARGE : EnumParticleTypes.NOTE);
        if (k == 0) {
            if (s == 1) {
                set(p, "stage", 2);
                dlg(p, "0:Ой! Ты настоящая?! У тебя тень есть... и румянец!",
                        "4:Вроде настоящая. Привет. Я Вероника. А ты кто?",
                        "0:Ти... Тиша. Подожди, да, Тиша. Я написала на ладошке, чтобы не забыть.",
                        "4:Забыть собственное имя?",
                        "0:Тут так. Это Подлунье. Всё, что здесь есть, живо, пока кто-то помнит, как оно называется.",
                        "0:Помнил за всех один. Хранитель имён. А потом он исчез, и мы начали выцветать.",
                        "4:Я ищу собаку. Серый, с бородой как у деда, белые лапки.",
                        "0:...Белые лапки? Вероника. Это и есть Хранитель.",
                        "4:Он ест носки. Он боится пылесоса! Какой ещё Хранитель?!",
                        "0:(смеётся и тут же шмыгает носом) Значит, ему у вас было хорошо. Я рада. Правда.",
                        "0:Последним его видел мельник, на востоке. Только он забыл даже себя. Помоги ему, ладно? Он раньше угощал меня булочками.");
            } else if (s < 7) dlg(p, s < 3 ? "0:Мельник всегда пах хлебом и синими цветами. Вдруг запах ему что-то напомнит?"
                    : "0:Ты возвращаешься! Тут редко кто возвращается. Я поставила тебе фонарь у дерева.");
            else dlg(p, "0:Я проснулась и помню маму. Первый раз за год. Спасибо тебе, Ника.", "4:(Почему у меня щиплет глаза...)");
        } else if (k == 1) {
            if (s == 2 && has(p, Mod_.BREAD)) {
                take(p, Mod_.BREAD);
                set(p, "stage", 3);
                n.setCustomNameTag("Бран, мельник");
                n.emote(EnumParticleTypes.HEART);
                dlg(p, "6:Он берёт хлеб обеими руками и долго, долго нюхает.",
                        "1:Орхидеи... Марта клала их в тесто. Марта. У меня была жена.",
                        "1:Меня зовут Бран. Бран! Девочка, ты хоть понимаешь, что сейчас сделала?",
                        "4:Испекла хлеб. Я, если честно, боялась, что подгорит.",
                        "1:(вытирает глаза) Садись. Пёс приходил в полнолуние. Ложился вот тут и вздыхал по-стариковски.",
                        "1:Говорил: «Бран, я тысячу лет помню за всех и ни разу никто не помнил меня».",
                        "4:Он так и сказал?.. А дома просто клал голову мне на колено.",
                        "1:И ещё: «Ила не виновата». Что это значит, спроси Фому на маяке. Он всё записывает.");
            } else dlg(p, s < 2 ? "1:Вы ко мне? А я... кто?" : s == 2
                    ? "1:Что-то крутится... тёплое, из печи, с синими лепестками. Нет, ушло."
                    : "1:Бран. Я Бран. Марта, мука, мельница. Повторяю, пока мелю.");
        } else if (k == 2) {
            if (s == 3) quiz(p, 0);
            else dlg(p, s < 3 ? "2:Я Фома. А вы без свидетеля. Приходите, когда кто-нибудь здесь сможет за вас поручиться."
                    : "2:Золото в сундуке внизу. Берите. И наденьте что-нибудь тёплое, юная леди.");
        } else {
            if (s == 4 && get(p, "ribbon") == 0) {
                set(p, "ribbon", 1);
                dlg(p, "3:Пахнет им. Ты та, у кого он прятался.",
                        "4:Он не прятался. Он жил. Спал у меня в ногах.",
                        "3:(нить рвётся в её пальцах) Спал. А моя Лада осталась за дверью между мирами, и он отказался открыть.",
                        "3:Я распускаю Подлунье по нитке, пока дверь не откроется сама. Мне всё равно, что будет потом.",
                        "4:Это неправда. Тебе не всё равно. Ты до сих пор вяжешь детский шарф.",
                        "3:...Замолчи.",
                        "3:Хочешь позвать его? Нужна её лента. Я отдала ленту колоколам, потому что не могла на неё смотреть.",
                        "3:Лада пела им так: «Сначала небо, потом коленка разбитая, за ней трава, а солнце напоследок».");
            } else dlg(p, s < 4 ? "3:Уходи, пока помнишь куда." : s < 7
                    ? "3:Небо, коленка, трава, солнце. Роща на севере. Не заставляй меня повторять."
                    : "3:Она жива... Ты пойдёшь со мной за ней? Я больше не хочу быть одна.");
        }
    }

    static void quiz(EntityPlayer p, int q) {
        set(p, "quiz", q);
        if (q == 0) dlg(p, "2:Здравствуйте! Простите, гостей не было сорок лун. Фома. Смотритель, летописец, любитель чая.",
                "4:Вероника. Мне нужно знать про пса... про Хранителя.",
                "2:Летопись открывают только тому, кто умеет слушать. Как зовут мельника?",
                "?q0_1:Бран", "?q0_2:Фома", "?q0_3:Яр");
        else if (q == 1) dlg(p, "2:Верно. От чего устал Хранитель?",
                "?q1_1:Охранять дом", "?q1_2:Помнить за всех, когда не помнят его", "?q1_3:Гулять");
        else dlg(p, "2:Да... И нам всем должно быть стыдно. О ком он сказал «не виновата»?",
                "?q2_1:О Тише", "?q2_2:О Веронике", "?q2_3:Об Иле");
    }

    static void talkAvocado(EntityPlayer p) {
        dlg(p, "5:Почеши за ухом. Я серьёзно. Тысячу лет никто не догадывался.",
                "4:Ты мог бы попросить.", "5:Я просил. Ты говорила: «кто у нас хороший мальчик».");
    }

    static void memory(EntityPlayer p) { say(p, "§fАвокадо: §7Я помню, как ты несла меня домой под курткой."); }

    static void choose(EntityPlayer p, String id) {
        int s = get(p, "stage");
        if (id.equals("help")) Net.send(p, "J");
        else if (id.equals("reset")) {
            for (String k : new String[]{"stage", "started", "love", "ribbon", "puzzle", "quiz", "lights"}) set(p, k, 0);
        } else if (id.equals("call") && s >= 6) {
            for (Object o : p.world.loadedEntityList) if (o instanceof EntityAvocado) ((EntityAvocado) o).setDead();
            avocado(p.world, new BlockPos(p));
        } else if (s == 3 && id.startsWith("q" + get(p, "quiz") + "_")) {
            int q = get(p, "quiz");
            if (!id.equals(new String[]{"q0_1", "q1_2", "q2_3"}[q]))
                dlg(p, "2:Хм, нет. Не обижайтесь. Вспомните, что говорил Бран, и спросите меня снова.");
            else if (q < 2) quiz(p, q + 1);
            else {
                set(p, "stage", 4);
                dlg(p, "2:Вы и правда слушали. Тогда читаю.",
                        "2:«Ила, ткачиха, была Хранителю ближайшим другом. Её дочь Лада шагнула в дверь между мирами».",
                        "2:«Дверь открывается только сердцем Хранителя. Открыть значит остановить это сердце».",
                        "4:То есть... чтобы вернуть девочку, он должен умереть?",
                        "2:(долго молчит) Да. Он отказался. Ила решила, что он струсил. А он решил так же.",
                        "4:Мой бедный дедуля...",
                        "2:Позвать его может колокольчик: золото из моего сундука и лента Лады. Ленту знает Ила.");
            }
        }
    }

    static void avocado(World w, BlockPos pos) {
        EntityAvocado a = new EntityAvocado(w);
        a.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        w.spawnEntity(a);
    }

    static void light(EntityPlayer p, int i) {
        int mask = get(p, "lights");
        if ((mask & 1 << i) != 0) return;
        set(p, "lights", mask | 1 << i);
        String[] m = {"Щенок в коробке у подъезда. Дождь. Кто-то говорит: «Ну и куда тебя такого?» и расстёгивает куртку.",
                "Первая ночь. Он воет, и ты ложишься спать на пол рядом.",
                "Он болел, а ты читала ему вслух инструкцию от лекарства смешным голосом.",
                "Ты плачешь на кухне. Он приносит свой самый ценный носок.",
                "Он смотрит на вас с Олегом и впервые за тысячу лет думает: «Здесь помнят и меня»."};
        give(p, Mod_.TREAT, 3);
        dlg(p, "6:Огонь памяти " + Integer.bitCount(mask | 1 << i) + " из 5.", "6:" + m[i], "4:...Я это помню.");
    }

    @SubscribeEvent
    public static void click(PlayerInteractEvent.RightClickBlock e) {
        World w = e.getWorld();
        if (w.isRemote || e.getHand() != EnumHand.MAIN_HAND || w.provider.getDimension() != Mod_.DIM) return;
        EntityPlayer p = e.getEntityPlayer();
        BlockPos pos = e.getPos();
        Block b = w.getBlockState(pos).getBlock();
        int s = get(p, "stage");
        for (int i = 0; i < World_.LIGHTS.length; i++)
            if (b == Blocks.SEA_LANTERN && pos.getX() == World_.LIGHTS[i][0] && pos.getZ() == World_.LIGHTS[i][1]) light(p, i);
        if (s == 4 && get(p, "ribbon") == 1 && pos.getZ() < -80 && pos.getX() < 50) {
            Block[] order = {Blocks.LAPIS_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.EMERALD_BLOCK, Blocks.GOLD_BLOCK};
            int which = java.util.Arrays.asList(order).indexOf(b);
            if (which < 0) return;
            int i = get(p, "puzzle");
            i = which == Math.min(i, 3) ? i + 1 : 0;
            set(p, "puzzle", i);
            w.playSound(null, pos, SoundEvents.BLOCK_NOTE_BELL, SoundCategory.BLOCKS, 2F, i == 0 ? 0.5F : 0.7F + which * 0.2F);
            burst(w, pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, i == 0 ? EnumParticleTypes.SMOKE_LARGE : EnumParticleTypes.NOTE, 12);
            if (i == 4) {
                set(p, "stage", 5);
                give(p, Mod_.RIBBON, 1);
                dlg(p, "6:Колокола допевают мелодию сами. С ветки опускается детская лента.", "4:Маленькая какая... Лада, мы постараемся.");
            }
        } else if (s == 5 && b == Blocks.END_ROD && has(p, Mod_.BELL)) {
            take(p, Mod_.BELL);
            set(p, "stage", 6);
            avocado(w, pos.add(2, 0, 0));
            burst(w, pos.getX() + 2.5, pos.getY() + 1, pos.getZ() + 0.5, EnumParticleTypes.FIREWORKS_SPARK, 120);
            EntityWitherSkeleton m = new EntityWitherSkeleton(w);
            m.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 8.5);
            m.setCustomNameTag("Забвение");
            m.addTag("avo_boss");
            m.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(80);
            m.setHealth(80);
            m.enablePersistence();
            w.spawnEntity(m);
            dlg(p, "6:Колокольчик звенит. По ступеням стучат лапы. Белые.",
                    "4:АВОКАДО!", "5:Ника... ты пришла. Дурочка. Моя.",
                    "4:Ты разговариваешь.", "5:Всегда разговаривал. Ты не всегда слушала.",
                    "4:Почему ты ушёл?",
                    "5:Если я останусь, мне придётся выбрать: Ладу вернуть или к тебе возвращаться.",
                    "4:Мы придумаем третье. Слышишь? Вместе.",
                    "6:Небо чернеет. То, что приходит за забытыми, услышало звон.", "5:Оно хочет твоё имя. Дерись!");
        } else if (s == 6 && b == Blocks.END_ROD && w.getEntitiesWithinAABB(EntityWitherSkeleton.class, new AxisAlignedBB(pos).grow(60)).isEmpty()) {
            set(p, "stage", 5);
            give(p, Mod_.BELL, 1);
            say(p, "§7Туман ускользнул. Позвони ещё раз.");
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        World w = e.getEntity().world;
        if (w.isRemote) return;
        if (e.getEntity() instanceof EntityPlayer && e.getEntity().dimension == Mod_.DIM) {
            EntityPlayer p = (EntityPlayer) e.getEntity();
            e.setCanceled(true);                       // в Подлунье не умирают, а забываются
            p.setHealth(p.getMaxHealth());
            p.extinguish();
            p.clearActivePotions();
            p.fallDistance = 0;
            p.setPositionAndUpdate(0.5, 68, 8.5);
            p.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60));
            burst(w, 0.5, 69, 8.5, EnumParticleTypes.TOTEM, 100);
            add(p, "deaths", 1);
            dlg(p, "6:Ты начинаешь забываться. Пальцы становятся прозрачными...",
                    "0:Вероника! ВЕРОНИКА! Слышишь? Я помню, как тебя зовут!",
                    "6:Имя притягивает тебя обратно к Древу.",
                    get(p, "deaths") == 1 ? "4:Я что, только что умерла?" : "4:Опять. Тиша, с меня булочка.");
        } else if (e.getEntity().getTags().contains("avo_boss")) {
            for (EntityPlayer p : w.playerEntities)
                if (get(p, "stage") == 6) {
                    set(p, "stage", 7);
                    burst(w, e.getEntity().posX, e.getEntity().posY + 1, e.getEntity().posZ, EnumParticleTypes.FIREWORKS_SPARK, 250);
                    dlg(p, "6:Забвение распадается на тысячи шёпотов. Это имена. Небо светлеет.",
                            "5:Одно я поймал на лету. «Лада». Она жива, Ника. Она помнит маму.",
                            "4:Значит, ищем другой ключ к двери. Без твоего сердца.",
                            "5:Ты даже не спрашиваешь, смогу ли я вернуться домой обычным псом.",
                            "4:Ты никогда не был обычным. Носки отдашь.",
                            "7:(кричит издалека) Ника! Я нашёл что-то под маяком! Там ещё одна дверь!",
                            "6:Конец первой главы.");
                }
        }
    }

    @SubscribeEvent
    public static void drops(PlayerDropsEvent e) {
        NBTTagList kept = new NBTTagList();
        e.getDrops().removeIf(d -> {
            if (!d.getItem().getItem().getRegistryName().getResourceDomain().equals("avo")) return false;
            kept.appendTag(d.getItem().writeToNBT(new NBTTagCompound()));
            return true;
        });
        data(e.getEntityPlayer()).setTag("avo_kept", kept);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        NBTTagList kept = data(e.player).getTagList("avo_kept", 10);
        for (int i = 0; i < kept.tagCount(); i++)
            ItemHandlerHelper.giveItemToPlayer(e.player, new ItemStack(kept.getCompoundTagAt(i)));
        data(e.player).removeTag("avo_kept");
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote || e.phase != TickEvent.Phase.END || p.ticksExisted % 20 != 0) return;
        sync(p);
        if (get(p, "intro") == 1 && p.ticksExisted >= 80) {
            set(p, "intro", 0);
            dlg(p, "6:Ты просыпаешься оттого, что никто не сопит у тебя в ногах.",
                    "4:Авокадо? Дедуль? Завтрак!", "6:Миска полная. Он никогда в жизни не оставлял еду.",
                    "4:Дверь закрыта. Окна закрыты. Куда ты мог деться?..",
                    "6:На лежанке записка. А во дворе что-то слабо светится в трёх местах.");
        }
    }
}
