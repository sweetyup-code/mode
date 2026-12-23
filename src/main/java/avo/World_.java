package avo;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProviderSingle;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.util.ITeleporter;

public class World_ {
    /* центр деревни, мельница, маяк, ткацкий дом, роща колоколов, святилище */
    static final int[][] PLACES = {{0, 0}, {110, 0}, {-110, 0}, {0, 110}, {0, -100}, {100, -100}};

    static int skyStage = 1;
    static final int[][] LIGHTS = {{40, 30}, {-50, 45}, {60, -55}, {-60, -60}, {8, 145}};

    static int height(int x, int z) {
        double h = 68 + 5 * Math.sin(x / 23.0) * Math.cos(z / 31.0) + 3 * Math.sin((x + z) / 13.0);
        for (int[] c : PLACES) {
            double d = Math.sqrt((x - c[0]) * (x - c[0]) + (z - c[1]) * (z - c[1]));
            if (d < 34) h = d < 20 ? 66 : 66 + (h - 66) * (d - 20) / 14;
        }
        double r = Math.sqrt((double) x * x + (double) z * z);
        if (r > 170) h -= (r - 170) * 0.5;
        return (int) Math.max(40, h);
    }

    static boolean path(int x, int z) {
        for (int i = 1; i < PLACES.length; i++) {
            double ax = PLACES[i][0], az = PLACES[i][1];
            double t = Math.max(0, Math.min(1, (x * ax + z * az) / (ax * ax + az * az)));
            if (Math.hypot(x - ax * t, z - az * t) < 2) return true;
        }
        return false;
    }

    public static class Provider extends WorldProvider {
        @Override protected void init() { super.init(); biomeProvider = new BiomeProviderSingle(Biomes.PLAINS); }
        @Override public DimensionType getDimensionType() { return Mod_.MOON; }
        @Override public IChunkGenerator createChunkGenerator() { return new Gen(world); }
        @Override public boolean canRespawnHere() { return false; }
        @Override public int getRespawnDimension(EntityPlayerMP p) { return 0; }
        @Override public float calculateCelestialAngle(long time, float partial) { return 0.27F; }
        @Override public float getStarBrightness(float partial) { return skyStage == 7 ? 0.2F : 0.9F; }
        @Override public Vec3d getSkyColor(Entity e, float partial) { return sky(1.0); }
        @Override public Vec3d getFogColor(float angle, float partial) { return sky(1.5); }
        @Override public boolean isSkyColored() { return false; }
        private Vec3d sky(double k) {
            double[] c = skyStage == 6 ? new double[]{0.25, 0.02, 0.05} : skyStage == 7 ? new double[]{0.62, 0.42, 0.45}
                    : skyStage >= 4 ? new double[]{0.08, 0.16, 0.30} : new double[]{0.20, 0.09, 0.32};
            return new Vec3d(Math.min(1, c[0] * k), Math.min(1, c[1] * k), Math.min(1, c[2] * k));
        }
    }

    static class Gen implements IChunkGenerator {
        private final World world;
        Gen(World w) { world = w; }

        @Override
        public Chunk generateChunk(int cx, int cz) {
            ChunkPrimer p = new ChunkPrimer();
            Random rnd = new Random(cx * 341873128712L + cz * 132897987541L);
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++) {
                    int wx = cx * 16 + x, wz = cz * 16 + z, h = height(wx, wz);
                    for (int y = 0; y <= Math.max(h, 62); y++) {
                        Block b = y == 0 ? Blocks.BEDROCK : y < h - 3 ? Blocks.STONE : y < h ? Blocks.DIRT
                                : y == h ? (h < 63 ? Blocks.SAND : path(wx, wz) ? Blocks.GRAVEL : Blocks.GRASS) : Blocks.WATER;
                        p.setBlockState(x, y, z, b.getDefaultState());
                    }
                    if (h > 63 && !path(wx, wz) && !nearPlace(wx, wz) && rnd.nextInt(25) == 0)
                        p.setBlockState(x, h + 1, z, Blocks.RED_FLOWER.getStateFromMeta(BlockFlower.EnumFlowerType.BLUE_ORCHID.getMeta()));
                }
            for (int i = 0; i < 3; i++) {
                int x = 2 + rnd.nextInt(12), z = 2 + rnd.nextInt(12), wx = cx * 16 + x, wz = cz * 16 + z, h = height(wx, wz);
                if (h <= 63 || nearPlace(wx, wz) || path(wx, wz)) continue;
                IBlockState leaves = Blocks.LEAVES.getStateFromMeta(6); // берёзовые, не опадают
                for (int dy = 3; dy <= 6; dy++)
                    for (int dx = -2; dx <= 2; dx++)
                        for (int dz = -2; dz <= 2; dz++)
                            if (Math.abs(dx) + Math.abs(dz) <= (dy > 4 ? 1 : 3)) p.setBlockState(x + dx, h + dy, z + dz, leaves);
                for (int dy = 1; dy <= 4; dy++) p.setBlockState(x, h + dy, z, Blocks.LOG.getStateFromMeta(2));
            }
            Chunk c = new Chunk(world, p, cx, cz);
            byte[] biomes = c.getBiomeArray();
            for (int i = 0; i < biomes.length; i++) biomes[i] = (byte) Biome.getIdForBiome(Biomes.PLAINS);
            c.generateSkylightMap();
            return c;
        }

        private static boolean nearPlace(int x, int z) {
            for (int[] c : PLACES) if (Math.hypot(x - c[0], z - c[1]) < 22) return true;
            return false;
        }

        @Override public void populate(int x, int z) {}
        @Override public boolean generateStructures(Chunk c, int x, int z) { return false; }
        @Override public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType t, BlockPos p) { return Collections.emptyList(); }
        @Override public BlockPos getNearestStructurePos(World w, String n, BlockPos p, boolean f) { return null; }
        @Override public void recreateStructures(Chunk c, int x, int z) {}
        @Override public boolean isInsideStructure(World w, String n, BlockPos p) { return false; }
    }

    static class Tp implements ITeleporter {
        @Override
        public void placeEntity(World w, Entity e, float yaw) {
            build(w);
            e.setLocationAndAngles(0.5, 68, 8.5, 180F, 0F);
            e.motionX = e.motionY = e.motionZ = 0;
        }
    }

    static void put(World w, int x, int y, int z, IBlockState s) { w.setBlockState(new BlockPos(x, y, z), s, 2); }
    static void put(World w, int x, int y, int z, Block b) { put(w, x, y, z, b.getDefaultState()); }

    @SuppressWarnings("deprecation")
    static IBlockState m(Block b, int meta) { return b.getStateFromMeta(meta); }
    static IBlockState concrete(int c) { return m(Blocks.CONCRETE, c); }
    static IBlockState glass(int c) { return m(Blocks.STAINED_GLASS, c); }

    static void disc(World w, int cx, int y, int cz, double r, double inner, IBlockState s) {
        int n = (int) Math.ceil(r);
        for (int x = -n; x <= n; x++)
            for (int z = -n; z <= n; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= r + 0.3 && d >= inner) put(w, cx + x, y, cz + z, s);
            }
    }

    static void blob(World w, int cx, int cy, int cz, int r, IBlockState a, IBlockState b, Random rnd) {
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + y * y * 2 + z * z);
                    if (d <= r && d > r - 2.2 && rnd.nextInt(6) > 0) put(w, cx + x, cy + y, cz + z, rnd.nextInt(5) == 0 ? b : a);
                }
    }

    static void line(World w, double x1, double y1, double z1, double x2, double y2, double z2, IBlockState s) {
        int n = (int) Math.max(1, Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1))) * 1.5);
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            put(w, (int) Math.round(x1 + (x2 - x1) * t), (int) Math.round(y1 + (y2 - y1) * t), (int) Math.round(z1 + (z2 - z1) * t), s);
        }
    }

    /* кольцо, стоящее вертикально в плоскости X-Y */
    static void halo(World w, int cx, int cy, int cz, int r, IBlockState s, int lightEvery) {
        for (int a = 0; a < 360; a += 2) {
            int x = cx + (int) Math.round(r * Math.cos(Math.toRadians(a))), y = cy + (int) Math.round(r * Math.sin(Math.toRadians(a)));
            put(w, x, y, cz, lightEvery > 0 && a % lightEvery == 0 ? Blocks.SEA_LANTERN.getDefaultState() : s);
        }
    }

    static void lamp(World w, int x, int z) {
        int y = height(x, z);
        for (int i = 1; i <= 3; i++) put(w, x, y + i, z, Blocks.DARK_OAK_FENCE);
        put(w, x, y + 4, z, Blocks.GLOWSTONE);
        put(w, x, y + 5, z, m(Blocks.WOODEN_SLAB, 5));
    }

    /* круглый дом с изогнутой конусной крышей */
    static void cottage(World w, int cx, int cz, int wall, int roof) {
        disc(w, cx, 66, cz, 4, 0, m(Blocks.PLANKS, 5));
        for (int y = 67; y <= 70; y++) disc(w, cx, y, cz, 4, 3.2, y == 67 ? Blocks.STONEBRICK.getDefaultState() : concrete(wall));
        for (int[] d : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            for (int y = 67; y <= 70; y++) put(w, cx + d[0], y, cz + d[1], m(Blocks.LOG2, 13));
            put(w, cx + d[0] * 3 / 4, 70, cz + d[1] * 3 / 4, Blocks.GLOWSTONE);
        }
        for (int[] d : new int[][]{{3, 2}, {-3, 2}, {3, -2}, {-3, -2}}) put(w, cx + d[0], 68, cz + d[1], glass(4));
        double[] radius = {5.8, 4.8, 4.0, 3.2, 2.6, 2.0, 1.5, 1.0, 0.5, 0};
        for (int i = 0; i < radius.length; i++)
            disc(w, cx, 71 + i, cz, radius[i], Math.max(0, radius[i] - 1.6), m(Blocks.STAINED_HARDENED_CLAY, i % 3 == 0 ? 7 : roof));
        put(w, cx, 81, cz, Blocks.END_ROD);
        int door = cx > 0 ? -1 : 1;
        for (int y = 67; y <= 69; y++)
            for (int x = 2; x <= 4; x++) put(w, cx + door * x, y, cz, Blocks.AIR);
    }

    /* Древо Имён с фонарями-именами */
    static void tree(World w, Random rnd) {
        IBlockState wood = m(Blocks.LOG2, 13);
        for (int y = 66; y <= 92; y++) {
            double r = y < 70 ? 4.5 - (y - 66) * 0.5 : 2.4;
            disc(w, (int) Math.round(Math.sin(y / 6.0) * 2), y, (int) Math.round(Math.cos(y / 6.0) * 2) - 2, r, 0, wood);
        }
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7;
            int ex = (int) (Math.cos(a) * 17), ez = (int) (Math.sin(a) * 17), ey = 88 + i % 3 * 5;
            line(w, 0, 82, -2, ex, ey, ez, wood);
            blob(w, ex, ey + 2, ez, 8, glass(i % 2 == 0 ? 6 : 2), m(Blocks.LEAVES, 6), rnd);
            line(w, ex, ey - 1, ez, ex, ey - 8, ez, Blocks.IRON_BARS.getDefaultState());
            put(w, ex, ey - 9, ez, Blocks.GLOWSTONE);
        }
        blob(w, 0, 99, -2, 12, glass(6), glass(0), rnd);
    }

    static void island(World w, int cx, int cy, int cz, int r, Random rnd) {
        for (int i = 0; i <= r; i++) disc(w, cx, cy - i, cz, r - i - rnd.nextDouble(), 0,
                i == 0 ? Blocks.GRASS.getDefaultState() : i < 3 ? Blocks.DIRT.getDefaultState() : Blocks.STONE.getDefaultState());
        for (int y = 1; y <= 4; y++) put(w, cx, cy + y, cz, Blocks.LOG);
        blob(w, cx, cy + 6, cz, 4, glass(3), m(Blocks.LEAVES, 6), rnd);
        line(w, cx + r / 2, cy - r, cz, cx + r / 2, cy - r - 12, cz, Blocks.IRON_BARS.getDefaultState());
        put(w, cx + r / 2, cy - r - 13, cz, Blocks.SEA_LANTERN);
    }

    static void chest(World w, int x, int y, int z, ItemStack... items) {
        put(w, x, y, z, Blocks.CHEST);
        TileEntity t = w.getTileEntity(new BlockPos(x, y, z));
        if (t instanceof TileEntityChest)
            for (int i = 0; i < items.length; i++) ((TileEntityChest) t).setInventorySlotContents(i, items[i]);
    }

    static void npc(World w, int kind, double x, double z) {
        Npc n = new Npc(w);
        n.setKind(kind);
        n.setPosition(x, 67, z);
        n.setHomePosAndDistance(new BlockPos(x, 67, z), 6);
        w.spawnEntity(n);
    }

    static void build(World w) {
        if (w.getBlockState(new BlockPos(0, 60, 0)).getBlock() == Blocks.GOLD_BLOCK) return; // уже построено
        put(w, 0, 60, 0, Blocks.GOLD_BLOCK);
        Random rnd = new Random(77);

        // площадь с мозаикой и Древо
        for (int r = 16; r > 0; r--) disc(w, 0, 66, 0, r, r - 1.5, r % 4 == 0 ? m(Blocks.PRISMARINE, 2) : r % 2 == 0 ? concrete(8) : Blocks.STONEBRICK.getDefaultState());
        tree(w, rnd);
        cottage(w, -20, -9, 0, 14);
        cottage(w, -20, 11, 4, 11);
        cottage(w, 20, 11, 3, 10);
        cottage(w, 20, -5, 6, 9);
        chest(w, 20, 67, -7, new ItemStack(Items.BREAD, 8), new ItemStack(Blocks.TORCH, 16));
        put(w, -20, 67, 11, Blocks.CRAFTING_TABLE);
        for (int i = 1; i < PLACES.length; i++)
            for (double t = 0.25; t < 0.85; t += 0.15) lamp(w, (int) (PLACES[i][0] * t) + 3, (int) (PLACES[i][1] * t) + 3);
        island(w, 40, 100, 35, 8, rnd);
        island(w, -45, 108, -35, 10, rnd);
        island(w, -35, 96, 50, 6, rnd);
        island(w, 60, 112, -45, 7, rnd);

        // мельница-башня с огромными крыльями и поле
        disc(w, 110, 66, -8, 6, 0, m(Blocks.PLANKS, 1));
        for (int y = 67; y <= 82; y++) disc(w, 110, y, -8, y < 72 ? 6 : 5, y < 72 ? 5 : 4, y % 5 == 0 ? m(Blocks.LOG, 13) : Blocks.COBBLESTONE.getDefaultState());
        for (int i = 0; i <= 7; i++) disc(w, 110, 83 + i, -8, 7 - i, Math.max(0, 5 - i), m(Blocks.STAINED_HARDENED_CLAY, 12));
        for (int y = 67; y <= 69; y++) for (int z = -3; z <= -2; z++) put(w, 110, y, z, Blocks.AIR);
        put(w, 110, 71, -8, Blocks.GLOWSTONE);
        for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}})
            for (int k = 0; k < 3; k++)
                line(w, 110 + d[0] * k, 80, -1, 110 + d[0] * (12 + k), 80 + d[1] * 12, -1, k == 0 ? m(Blocks.LOG2, 13) : concrete(0));
        for (int x = 101; x <= 119; x++)
            for (int z = 5; z <= 16; z++) {
                boolean ditch = z == 10;
                put(w, x, 66, z, ditch ? Blocks.WATER.getDefaultState() : m(Blocks.FARMLAND, 7));
                if (!ditch) put(w, x, 67, z, m(Blocks.WHEAT, 7));
            }

        // маяк: спираль и стеклянный купол
        disc(w, -110, 66, 0, 5, 0, Blocks.STONEBRICK.getDefaultState());
        for (int y = 67; y <= 100; y++) {
            double r = y < 80 ? 4 : 3;
            disc(w, -110, y, 0, r, r - 0.9, concrete((y / 4) % 2 == 0 ? 0 : 11));
            double a = y * 0.45;
            put(w, -110 + (int) Math.round(Math.cos(a) * (r + 1)), y, (int) Math.round(Math.sin(a) * (r + 1)), m(Blocks.PRISMARINE, 2));
        }
        for (int y = 67; y <= 69; y++) for (int x = -108; x <= -105; x++) put(w, x, y, 0, Blocks.AIR);
        disc(w, -110, 101, 0, 6, 0, Blocks.QUARTZ_BLOCK.getDefaultState());
        disc(w, -110, 102, 0, 6, 5, Blocks.DARK_OAK_FENCE.getDefaultState());
        blob(w, -110, 108, 0, 6, glass(4), glass(0), rnd);
        blob(w, -110, 107, 0, 2, Blocks.GLOWSTONE.getDefaultState(), Blocks.SEA_LANTERN.getDefaultState(), rnd);
        put(w, -110, 71, 0, Blocks.AIR);
        put(w, -112, 70, 1, Blocks.GLOWSTONE);
        chest(w, -112, 67, -2, new ItemStack(Items.GOLD_INGOT, 3));

        // дом ткачихи и гигантское колесо прялки с нитями
        cottage(w, 0, 118, 10, 10);
        for (int y = 67; y <= 69; y++) for (int z = 114; z <= 116; z++) put(w, 0, y, z, Blocks.AIR);
        halo(w, 0, 90, 126, 18, m(Blocks.LOG2, 13), 45);
        for (int a = 0; a < 360; a += 45) {
            double x = 18 * Math.cos(Math.toRadians(a)), y = 90 + 18 * Math.sin(Math.toRadians(a));
            line(w, 0, 90, 126, x, y, 126, m(Blocks.LOG2, 13));
            if (y > 85) line(w, x, y, 126, x * 1.6, 67, 100, glass(a % 90 == 0 ? 2 : 14));
        }

        // роща: колокола внутри круга арок
        for (int a = 22; a < 360; a += 45) {
            int x = (int) Math.round(12 * Math.cos(Math.toRadians(a))), z = -100 + (int) Math.round(12 * Math.sin(Math.toRadians(a)));
            for (int y = 67; y <= 74; y++) put(w, x, y, z, Blocks.QUARTZ_BLOCK);
            line(w, x, 74, z, 0, 84, -100, glass(9));
            blob(w, x, 77, z, 4, glass(5), m(Blocks.LEAVES, 6), rnd);
        }
        put(w, 0, 84, -100, Blocks.SEA_LANTERN);
        int[][] bells = {{-6, 0}, {0, -6}, {6, 0}, {0, 6}};
        Block[] stones = {Blocks.GOLD_BLOCK, Blocks.LAPIS_BLOCK, Blocks.EMERALD_BLOCK, Blocks.REDSTONE_BLOCK};
        for (int i = 0; i < 4; i++) {
            int x = bells[i][0], z = -100 + bells[i][1];
            put(w, x, 67, z, stones[i]);
            put(w, x, 68, z, Blocks.OAK_FENCE);
            put(w, x, 69, z, Blocks.GLOWSTONE);
        }

        // святилище: ступени, колонны и парящие нимбы
        disc(w, 100, 66, -100, 16, 0, Blocks.QUARTZ_BLOCK.getDefaultState());
        for (int r = 14; r > 2; r -= 4) disc(w, 100, 66, -100, r, r - 1, m(Blocks.PRISMARINE, 2));
        for (int a = 0; a < 360; a += 30) {
            int x = 100 + (int) Math.round(14 * Math.cos(Math.toRadians(a))), z = -100 + (int) Math.round(14 * Math.sin(Math.toRadians(a)));
            int top = 73 + a % 90 / 15;
            for (int y = 67; y <= top; y++) put(w, x, y, z, m(Blocks.QUARTZ_BLOCK, 2));
            put(w, x, top + 1, z, Blocks.SEA_LANTERN);
        }
        halo(w, 100, 88, -112, 15, Blocks.QUARTZ_BLOCK.getDefaultState(), 30);
        halo(w, 100, 88, -113, 11, glass(3), 0);
        put(w, 100, 67, -100, Blocks.END_ROD);

        // огни памяти
        for (int[] l : LIGHTS) {
            int y = height(l[0], l[1]);
            disc(w, l[0], y, l[1], 2, 0, Blocks.QUARTZ_BLOCK.getDefaultState());
            put(w, l[0], y + 1, l[1], m(Blocks.QUARTZ_BLOCK, 2));
            put(w, l[0], y + 2, l[1], Blocks.SEA_LANTERN);
            put(w, l[0], y + 5, l[1], Blocks.END_ROD);
        }

        npc(w, 0, 4.5, 5.5);
        npc(w, 1, 110.5, 1.5);
        npc(w, 2, -103.5, 0.5);
        npc(w, 3, 0.5, 109.5);
    }
}
