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
        @Override public float calculateCelestialAngle(long time, float partial) { return 0.22F; } // вечные сумерки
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

    static void house(World w, int cx, int cz, Block wall, Block roof) {
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                put(w, cx + x, 66, cz + z, Blocks.PLANKS);
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4, corner = Math.abs(x) == 4 && Math.abs(z) == 4;
                if (edge) for (int y = 67; y <= 70; y++)
                    put(w, cx + x, y, cz + z, corner ? Blocks.LOG : y == 68 && (x == 0 || z == 0) ? Blocks.GLASS : wall);
            }
        for (int i = 0; i <= 4; i++)
            for (int x = -5 + i; x <= 5 - i; x++)
                for (int z = -5 + i; z <= 5 - i; z++) put(w, cx + x, 71 + i, cz + z, roof);
        put(w, cx, 67, cz + 4, Blocks.AIR);
        put(w, cx, 68, cz + 4, Blocks.AIR);
        put(w, cx, 70, cz, Blocks.GLOWSTONE);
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
        w.spawnEntity(n);
    }

    static void build(World w) {
        if (w.getBlockState(new BlockPos(0, 60, 0)).getBlock() == Blocks.GOLD_BLOCK) return; // уже построено
        put(w, 0, 60, 0, Blocks.GOLD_BLOCK);
        // деревня и колодец
        house(w, -14, -10, Blocks.PLANKS, Blocks.BRICK_BLOCK);
        house(w, 14, -10, Blocks.COBBLESTONE, Blocks.PLANKS);
        house(w, -14, 12, Blocks.STONEBRICK, Blocks.PLANKS);
        house(w, 14, 12, Blocks.PLANKS, Blocks.COBBLESTONE);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                put(w, x, 67, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? Blocks.STONEBRICK : Blocks.WATER);
        chest(w, 14, 67, -12, new ItemStack(Items.BREAD, 6), new ItemStack(Blocks.TORCH, 16));
        put(w, -14, 67, 12, Blocks.CRAFTING_TABLE);
        // мельница и пшеничное поле
        house(w, 110, -6, Blocks.COBBLESTONE, Blocks.HAY_BLOCK);
        for (int x = 102; x <= 118; x++)
            for (int z = 5; z <= 14; z++) {
                boolean ditch = z == 9;
                put(w, x, 66, z, ditch ? Blocks.WATER.getDefaultState() : Blocks.FARMLAND.getStateFromMeta(7));
                if (!ditch) put(w, x, 67, z, Blocks.WHEAT.getStateFromMeta(7));
            }
        // маяк
        for (int y = 67; y <= 90; y++)
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++)
                    if (Math.max(Math.abs(x), Math.abs(z)) == 3 && !(x == 3 && z == 0 && y < 69))
                        put(w, -110 + x, y, z, y % 6 < 3 ? Blocks.QUARTZ_BLOCK : Blocks.BRICK_BLOCK);
        put(w, -110, 91, 0, Blocks.SEA_LANTERN);
        chest(w, -112, 67, -2, new ItemStack(Items.GOLD_INGOT, 3));
        // дом ткачихи в паутине
        house(w, 0, 110, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR);
        for (int x = -6; x <= 6; x += 3) { put(w, x, 67, 117, Blocks.WEB); put(w, x, 68, 118, Blocks.WEB); }
        // роща: четыре колокола
        int[][] bells = {{-6, 0}, {0, -6}, {6, 0}, {0, 6}};
        for (int i = 0; i < 4; i++) {
            Block stone = new Block[]{Blocks.GOLD_BLOCK, Blocks.LAPIS_BLOCK, Blocks.EMERALD_BLOCK, Blocks.REDSTONE_BLOCK}[i];
            int x = bells[i][0], z = -100 + bells[i][1];
            put(w, x, 67, z, stone);
            put(w, x, 68, z, Blocks.OAK_FENCE);
            put(w, x, 69, z, Blocks.GLOWSTONE);
        }
        // святилище
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                put(w, 100 + x, 66, -100 + z, Blocks.QUARTZ_BLOCK);
                if (Math.abs(x) == 7 && z % 7 == 0 || Math.abs(z) == 7 && x % 7 == 0)
                    for (int y = 67; y <= 72; y++) put(w, 100 + x, y, -100 + z, y == 72 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_BLOCK);
            }
        put(w, 100, 67, -100, Blocks.END_ROD);
        npc(w, 0, 3.5, 4.5);
        npc(w, 1, 110.5, 1.5);
        npc(w, 2, -110.5, 0.5);
        npc(w, 3, 0.5, 108.5);
    }
}
