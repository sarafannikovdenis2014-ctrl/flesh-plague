package com.fleshplague;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.LanguageRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.ShapedOreRecipe;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import org.lwjgl.opengl.GL11;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

@Mod(modid = MainMod.MODID, name = "Flesh Plague", version = "1.0.0")
public class MainMod {

    public static final String MODID = "fleshplague";

    public static SimpleNetworkWrapper NETWORK;
    public static CreativeTabs tabFleshPlague;

    // Блоки (7 штук)
    public static Block blockFlesh;
    public static Block blockGastricWall;
    public static Block blockMouth;
    public static Block blockProtective;
    public static Block blockProtectiveDoor;
    public static Block blockHiveCore;
    public static Block blockAcid;

    // Предметы
    public static Item itemInfectedLungs;
    public static Item itemMutatedLungs;
    public static Item itemSlimeCannon;
    public static Item itemSlimeCannonUpgraded;
    public static Item itemAcidSlimeAmmo;
    public static Item itemDNAPiece1;
    public static Item itemDNAPiece2;
    public static Item itemDNAPiece3;
    public static Item itemColossusCore;
    public static Item itemColossusEmitter;
    public static Item itemAntidote;
    public static Item itemProtectiveDoor;

    // Яйца призыва (по одному на каждое из 11 существ)
    public static Item eggParasiteBeetle;
    public static Item eggInfectedHuman;
    public static Item eggEnhancedInfected;
    public static Item eggSmallBombardier;
    public static Item eggHiveBuilder;
    public static Item eggHiveQueen;
    public static Item eggDevourer;
    public static Item eggLargeBombardier;
    public static Item eggColossus;
    public static Item eggAncientTitan;
    public static Item eggFleshBlob;

    // Счётчик ID модовых существ (правило 9: никаких ручных чисел)
    public static int nextEntityId = 0;

    @SidedProxy(clientSide = "com.fleshplague.MainMod$ClientProxy", serverSide = "com.fleshplague.MainMod$CommonProxy")
    public static CommonProxy proxy;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("fleshplague");

        tabFleshPlague = new CreativeTabs("fleshplague") {
            @Override
            public Item getTabIconItem() {
                return MainMod.itemAntidote;
            }
        };

        registerBlocks();
        registerItems();
        registerEntities();
        registerLocalizations();

        proxy.preInit(event);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
        // Тики мира — на шину FML, как требует правило 4
        FMLCommonHandler.instance().bus().register(new WorldTickHandler());
    }

    private void registerBlocks() {
        // Кислота: зелёная жидкость на BlockFluidClassic (полная логика урона — в Шаге 4)
        Fluid fluidAcid = new Fluid("fleshplague_acid");
        fluidAcid.setUnlocalizedName("fleshplague.acid");
        FluidRegistry.registerFluid(fluidAcid);
        blockAcid = new BlockAcid(fluidAcid);
        GameRegistry.registerBlock(blockAcid, "acid");

        blockFlesh = new BlockFlesh();
        GameRegistry.registerBlock(blockFlesh, "flesh");

        blockGastricWall = new BlockGastricWall();
        GameRegistry.registerBlock(blockGastricWall, "gastric_wall");

        blockMouth = new BlockMouth();
        GameRegistry.registerBlock(blockMouth, "mouth");

        blockProtective = new BlockProtective();
        GameRegistry.registerBlock(blockProtective, "protective");

        blockProtectiveDoor = new BlockProtectiveDoor();
        blockProtectiveDoor.setCreativeTab(null);
        GameRegistry.registerBlock(blockProtectiveDoor, "protective_door_block");

        blockHiveCore = new BlockHiveCore();
        GameRegistry.registerBlock(blockHiveCore, "hive_core");
    }

    private void registerItems() {
        itemInfectedLungs = new ItemInfectedLungs();
        GameRegistry.registerItem(itemInfectedLungs, "infected_lungs");

        itemMutatedLungs = new ItemMutatedLungs();
        GameRegistry.registerItem(itemMutatedLungs, "mutated_lungs");

        itemSlimeCannon = new ItemSlimeCannon();
        GameRegistry.registerItem(itemSlimeCannon, "slime_cannon");

        itemSlimeCannonUpgraded = new ItemSlimeCannonUpgraded();
        GameRegistry.registerItem(itemSlimeCannonUpgraded, "slime_cannon_upgraded");

        itemAcidSlimeAmmo = new ItemAcidSlimeAmmo();
        GameRegistry.registerItem(itemAcidSlimeAmmo, "acid_slime_ammo");

        itemDNAPiece1 = new ItemDNAPiece(1);
        GameRegistry.registerItem(itemDNAPiece1, "dna_piece_1");

        itemDNAPiece2 = new ItemDNAPiece(2);
        GameRegistry.registerItem(itemDNAPiece2, "dna_piece_2");

        itemDNAPiece3 = new ItemDNAPiece(3);
        GameRegistry.registerItem(itemDNAPiece3, "dna_piece_3");

        itemColossusCore = new ItemColossusCore();
        GameRegistry.registerItem(itemColossusCore, "colossus_core");

        itemColossusEmitter = new ItemColossusEmitter();
        GameRegistry.registerItem(itemColossusEmitter, "colossus_emitter");

        itemAntidote = new ItemAntidote();
        GameRegistry.registerItem(itemAntidote, "antidote");

        // Защитная дверь: блок-дверь + предмет-дверь, как у ванильных дверей
        itemProtectiveDoor = new ItemDoor(blockProtectiveDoor.getMaterial());
        GameRegistry.registerItem(itemProtectiveDoor, "protective_door");

        // Яйца призыва: наследники ItemMonsterPlacer, по одному на каждое существо
        eggParasiteBeetle = new ItemFleshEgg(EntityParasiteBeetle.class, 0x1A1A1A, 0x6E1F1F);
        GameRegistry.registerItem(eggParasiteBeetle, "egg_parasite_beetle");

        eggInfectedHuman = new ItemFleshEgg(EntityInfectedHuman.class, 0x8A2B2B, 0x3B0F0F);
        GameRegistry.registerItem(eggInfectedHuman, "egg_infected_human");

        eggEnhancedInfected = new ItemFleshEgg(EntityEnhancedInfected.class, 0x9C1F1F, 0x2A0A0A);
        GameRegistry.registerItem(eggEnhancedInfected, "egg_enhanced_infected");

        eggSmallBombardier = new ItemFleshEgg(EntitySmallBombardier.class, 0x7A1E1E, 0x2E0D0D);
        GameRegistry.registerItem(eggSmallBombardier, "egg_small_bombardier");

        eggHiveBuilder = new ItemFleshEgg(EntityHiveBuilder.class, 0x5C1414, 0x120404);
        GameRegistry.registerItem(eggHiveBuilder, "egg_hive_builder");

        eggHiveQueen = new ItemFleshEgg(EntityHiveQueen.class, 0x8F2A2A, 0x431010);
        GameRegistry.registerItem(eggHiveQueen, "egg_hive_queen");

        eggDevourer = new ItemFleshEgg(EntityDevourer.class, 0x6B1818, 0x1E0808);
        GameRegistry.registerItem(eggDevourer, "egg_devourer");

        eggLargeBombardier = new ItemFleshEgg(EntityLargeBombardier.class, 0x872222, 0x2B0B0B);
        GameRegistry.registerItem(eggLargeBombardier, "egg_large_bombardier");

        eggColossus = new ItemFleshEgg(EntityColossus.class, 0x3A3A3A, 0x6E1414);
        GameRegistry.registerItem(eggColossus, "egg_colossus");

        eggAncientTitan = new ItemFleshEgg(EntityAncientTitan.class, 0x141414, 0x7A1414);
        GameRegistry.registerItem(eggAncientTitan, "egg_ancient_titan");

        eggFleshBlob = new ItemFleshEgg(EntityFleshBlob.class, 0x551010, 0x0F0505);
        GameRegistry.registerItem(eggFleshBlob, "egg_flesh_blob");
    }

    private void registerEntities() {
        registerEntity(EntityParasiteBeetle.class, "parasite_beetle");
        registerEntity(EntityInfectedHuman.class, "infected_human");
        registerEntity(EntityEnhancedInfected.class, "enhanced_infected");
        registerEntity(EntitySmallBombardier.class, "small_bombardier");
        registerEntity(EntityHiveBuilder.class, "hive_builder");
        registerEntity(EntityHiveQueen.class, "hive_queen");
        registerEntity(EntityDevourer.class, "devourer");
        registerEntity(EntityLargeBombardier.class, "large_bombardier");
        registerEntity(EntityColossus.class, "colossus");
        registerEntity(EntityAncientTitan.class, "ancient_titan");
        registerEntity(EntityFleshBlob.class, "flesh_blob");
    }

    private void registerEntity(Class clazz, String name) {
        EntityRegistry.registerGlobalEntityID(clazz, "fleshplague." + name, EntityRegistry.findGlobalUniqueEntityId());
        EntityRegistry.registerModEntity(clazz, name, nextEntityId, this, 128, 3, true);
        nextEntityId++;
    }

    private void registerLocalizations() {
        // Блоки
        lang("tile.fleshplague.acid.name", "Кислота");
        lang("tile.fleshplague.flesh.name", "Блок плоти");
        lang("tile.fleshplague.gastric_wall.name", "Желудочная стенка");
        lang("tile.fleshplague.mouth.name", "Блок-пасть");
        lang("tile.fleshplague.protective.name", "Защитный блок");
        lang("tile.fleshplague.protective_door_block.name", "Защитная дверь");
        lang("tile.fleshplague.hive_core.name", "Блок Улья");

        // Предметы
        lang("item.fleshplague.infected_lungs.name", "Заражённые лёгкие");
        lang("item.fleshplague.mutated_lungs.name", "Мутировавшие лёгкие Босса");
        lang("item.fleshplague.slime_cannon.name", "Слизистая пушка");
        lang("item.fleshplague.slime_cannon_upgraded.name", "Улучшенная слизистая пушка");
        lang("item.fleshplague.acid_slime_ammo.name", "Слизистый снаряд");
        lang("item.fleshplague.dna_piece_1.name", "Кусочек ДНК №1");
        lang("item.fleshplague.dna_piece_2.name", "Кусочек ДНК №2");
        lang("item.fleshplague.dna_piece_3.name", "Кусочек ДНК №3");
        lang("item.fleshplague.colossus_core.name", "Ядро Колосса");
        lang("item.fleshplague.colossus_emitter.name", "Излучатель Колосса");
        lang("item.fleshplague.antidote.name", "Антидот");
        lang("item.fleshplague.protective_door.name", "Защитная дверь");

        // Яйца
        lang("item.fleshplague.egg_parasite_beetle.name", "Яйцо призыва: Жук-паразит");
        lang("item.fleshplague.egg_infected_human.name", "Яйцо призыва: Заражённый человек");
        lang("item.fleshplague.egg_enhanced_infected.name", "Яйцо призыва: Усиленный заражённый");
        lang("item.fleshplague.egg_small_bombardier.name", "Яйцо призыва: Малый бомбардир");
        lang("item.fleshplague.egg_hive_builder.name", "Яйцо призыва: Строитель ульев");
        lang("item.fleshplague.egg_hive_queen.name", "Яйцо призыва: Матка");
        lang("item.fleshplague.egg_devourer.name", "Яйцо призыва: Пожиратель");
        lang("item.fleshplague.egg_large_bombardier.name", "Яйцо призыва: Большой бомбардир");
        lang("item.fleshplague.egg_colossus.name", "Яйцо призыва: Колосс");
        lang("item.fleshplague.egg_ancient_titan.name", "Яйцо призыва: Древний Исполин");
        lang("item.fleshplague.egg_flesh_blob.name", "Яйцо призыва: Главный Босс");

        // Существа
        lang("entity.fleshplague.parasite_beetle.name", "Жук-паразит");
        lang("entity.fleshplague.infected_human.name", "Заражённый человек");
        lang("entity.fleshplague.enhanced_infected.name", "Усиленный заражённый");
        lang("entity.fleshplague.small_bombardier.name", "Малый бомбардир");
        lang("entity.fleshplague.hive_builder.name", "Строитель ульев");
        lang("entity.fleshplague.hive_queen.name", "Матка");
        lang("entity.fleshplague.devourer.name", "Пожиратель");
        lang("entity.fleshplague.large_bombardier.name", "Большой бомбардир");
        lang("entity.fleshplague.colossus.name", "Колосс");
        lang("entity.fleshplague.ancient_titan.name", "Древний Исполин");
        lang("entity.fleshplague.flesh_blob.name", "Гига-плоть");
    }

    private void lang(String key, String value) {
        LanguageRegistry.instance().addStringLocalization(key, value);
    }

    // ================= ПРОКСИ =================

    public static class CommonProxy {

        public void preInit(FMLPreInitializationEvent event) {
        }

        public void init() {
        }
    }

    public static class ClientProxy extends CommonProxy {

        @Override
        public void preInit(FMLPreInitializationEvent event) {
            super.preInit(event);
        }

        @Override
        public void init() {
            super.init();
            // Клиентские классы регистрируются только здесь: на выделенном сервере
            // ClientProxy.init() не вызывается, поэтому клиентский код не грузится (нет NoClassDefFoundError)
            FMLCommonHandler.instance().bus().register(new WeaponService.JetpackInputHandler());
            ClientRenderService.registerAllRenders();
        }
    }

    // ================= МАРКЕР МОДОВЫХ МОБОВ =================

    public interface IFleshMob {
    }

    // ================= БАЗОВЫЕ КЛАССЫ СУЩЕСТВ =================

    public static abstract class EntityFleshBase extends EntityMob implements IFleshMob {

        public EntityFleshBase(World world) {
            super(world);
            this.stepHeight = 1.5F;
            this.isImmuneToFire = true;
        }

        public EntityFleshBase(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static abstract class EntityFleshBaseFlying extends EntityFlying implements IFleshMob {

        public EntityFleshBaseFlying(World world) {
            super(world);
            this.stepHeight = 1.5F;
            this.isImmuneToFire = true;
        }

        public EntityFleshBaseFlying(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    // ================= БЛОКИ =================

    public static class BlockAcid extends BlockFluidClassic {

        public BlockAcid(Fluid fluid) {
            super(fluid, Material.water);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class BlockFlesh extends Block {

        public BlockFlesh() {
            super(Material.ground);
            this.setBlockName("fleshplague.flesh");
            this.setHardness(0.5F);
            this.setStepSound(Block.soundTypeGravel);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class BlockGastricWall extends Block {

        public BlockGastricWall() {
            super(Material.rock);
            this.setBlockName("fleshplague.gastric_wall");
            this.setHardness(3.0F);
            this.setResistance(10.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class BlockMouth extends Block {

        public BlockMouth() {
            super(Material.rock);
            this.setBlockName("fleshplague.mouth");
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
            this.setHardness(1.0F);
            this.setStepSound(Block.soundTypeGravel);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }

        @Override
        public boolean renderAsNormalBlock() {
            return false;
        }
    }

    public static class BlockProtective extends Block {

        public BlockProtective() {
            super(Material.iron);
            this.setBlockName("fleshplague.protective");
            this.setHardness(5.0F);
            this.setResistance(6000.0F);
            this.setStepSound(Block.soundTypeMetal);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class BlockProtectiveDoor extends BlockDoor {

        public BlockProtectiveDoor() {
            super(Material.iron);
            this.setBlockName("fleshplague.protective_door_block");
            this.setHardness(5.0F);
            this.setResistance(6000.0F);
        }
    }

    public static class BlockHiveCore extends Block {

        public BlockHiveCore() {
            super(Material.rock);
            this.setBlockName("fleshplague.hive_core");
            this.setHardness(4.0F);
            this.setResistance(15.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    // ================= ПРЕДМЕТЫ =================

    public static class ItemInfectedLungs extends ItemArmor {

        public ItemInfectedLungs() {
            super(ItemArmor.ArmorMaterial.IRON, 2, 1);
            this.setUnlocalizedName("fleshplague.infected_lungs");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class ItemMutatedLungs extends ItemArmor {

        public ItemMutatedLungs() {
            super(ItemArmor.ArmorMaterial.IRON, 2, 1);
            this.setUnlocalizedName("fleshplague.mutated_lungs");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class ItemSlimeCannon extends Item {

        public ItemSlimeCannon() {
            super();
            this.setUnlocalizedName("fleshplague.slime_cannon");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            return new WeaponService().onSlimeCannonRightClick(stack, world, player, false);
        }
    }

    public static class ItemSlimeCannonUpgraded extends Item {

        public ItemSlimeCannonUpgraded() {
            super();
            this.setUnlocalizedName("fleshplague.slime_cannon_upgraded");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            return new WeaponService().onSlimeCannonRightClick(stack, world, player, true);
        }
    }

    public static class ItemAcidSlimeAmmo extends Item {

        public ItemAcidSlimeAmmo() {
            super();
            this.setUnlocalizedName("fleshplague.acid_slime_ammo");
            this.setMaxStackSize(64);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class ItemDNAPiece extends Item {

        private final int tier;

        public ItemDNAPiece(int tier) {
            super();
            this.tier = tier;
            this.setUnlocalizedName("fleshplague.dna_piece_" + tier);
            this.setMaxStackSize(64);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        public int getTier() {
            return this.tier;
        }
    }

    public static class ItemColossusCore extends Item {

        public ItemColossusCore() {
            super();
            this.setUnlocalizedName("fleshplague.colossus_core");
            this.setMaxStackSize(64);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class ItemColossusEmitter extends Item {

        public ItemColossusEmitter() {
            super();
            this.setUnlocalizedName("fleshplague.colossus_emitter");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            new WeaponService().fireColossusEmitter(world, player);
            return stack;
        }
    }

    public static class ItemAntidote extends Item {

        public ItemAntidote() {
            super();
            this.setUnlocalizedName("fleshplague.antidote");
            this.setMaxStackSize(1);
            this.setCreativeTab(MainMod.tabFleshPlague);
        }
    }

    public static class ItemFleshEgg extends ItemMonsterPlacer {

        private final Class entityClass;
        private final int colorPrimary;
        private final int colorSecondary;

        public ItemFleshEgg(Class entityClass, int colorPrimary, int colorSecondary) {
            super();
            this.entityClass = entityClass;
            this.colorPrimary = colorPrimary;
            this.colorSecondary = colorSecondary;
            this.setCreativeTab(MainMod.tabFleshPlague);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
            if (side == 1) {
                y++;
            }

            Entity entity = this.createEntity(world);
            if (entity == null) {
                return false;
            }

            double px = (double) x + 0.5D;
            double pz = (double) z + 0.5D;
            entity.setLocationAndAngles(px, (double) y, pz, MathHelper.wrapAngleTo180_float(world.rand.nextFloat() * 360.0F), 0.0F);
            world.spawnEntityInWorld(entity);
            world.playSoundEffect(px, (double) y, pz, "mob.chicken.plop", 0.7F, 0.8F);

            if (!player.capabilities.isCreativeMode) {
                --stack.stackSize;
            }

            return true;
        }

        private Entity createEntity(World world) {
            try {
                return (Entity) this.entityClass.getConstructor(new Class[]{World.class}).newInstance(new Object[]{world});
            } catch (Exception exception) {
                return null;
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            list.add(new ItemStack(item, 1, 0));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage) {
            return this.itemIcon;
        }

        public int getColorPrimary() {
            return this.colorPrimary;
        }

        public int getColorSecondary() {
            return this.colorSecondary;
        }
    }

    // ================= СУЩЕСТВА (заготовки, полный ИИ — в Шагах 6–11) =================

    public static class EntityParasiteBeetle extends EntityFleshBase {

        public EntityParasiteBeetle(World world) {
            super(world);
            this.setSize(0.5F, 0.4F);
            this.stepHeight = 1.0F;
        }

        public EntityParasiteBeetle(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityInfectedHuman extends EntityFleshBase {

        public EntityInfectedHuman(World world) {
            super(world);
            this.setSize(0.6F, 1.8F);
        }

        public EntityInfectedHuman(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityEnhancedInfected extends EntityFleshBase {

        public EntityEnhancedInfected(World world) {
            super(world);
            this.setSize(0.8F, 3.4F);
        }

        public EntityEnhancedInfected(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntitySmallBombardier extends EntityFleshBaseFlying {

        public EntitySmallBombardier(World world) {
            super(world);
            this.setSize(0.7F, 0.6F);
        }

        public EntitySmallBombardier(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityHiveBuilder extends EntityFleshBase {

        public EntityHiveBuilder(World world) {
            super(world);
            this.setSize(2.4F, 1.4F);
        }

        public EntityHiveBuilder(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityHiveQueen extends EntityFleshBase {

        public EntityHiveQueen(World world) {
            super(world);
            this.setSize(3.0F, 2.2F);
            this.stepHeight = 2.0F;
        }

        public EntityHiveQueen(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityDevourer extends EntityFleshBase {

        public EntityDevourer(World world) {
            super(world);
            this.setSize(3.0F, 1.8F);
            this.stepHeight = 2.0F;
        }

        public EntityDevourer(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityLargeBombardier extends EntityFleshBaseFlying {

        public EntityLargeBombardier(World world) {
            super(world);
            this.setSize(2.0F, 1.2F);
        }

        public EntityLargeBombardier(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityColossus extends EntityFleshBase {

        public EntityColossus(World world) {
            super(world);
            this.setSize(4.0F, 15.0F);
            this.stepHeight = 2.5F;
        }

        public EntityColossus(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityAncientTitan extends EntityFleshBase {

        public EntityAncientTitan(World world) {
            super(world);
            this.setSize(3.5F, 12.0F);
            this.stepHeight = 2.5F;
        }

        public EntityAncientTitan(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    public static class EntityFleshBlob extends EntityFleshBase {

        public EntityFleshBlob(World world) {
            super(world);
            this.setSize(8.0F, 10.0F);
            this.stepHeight = 2.5F;
        }

        public EntityFleshBlob(World world, double x, double y, double z) {
            this(world);
            this.setPosition(x, y, z);
        }
    }

    // ================= ШАГ 2: МИРОВЫЕ ДАННЫЕ, ТИКИ, МЕТЕОРИТ =================

    public static class ModWorldData extends WorldSavedData {

        public static final String DATA_NAME = "FleshPlagueWorldData";

        public boolean meteorFallen = false;
        public int killPoints = 0;

        // Центры всех Желудочков
        public List<ChunkCoordinates> gastricCenters = new ArrayList<ChunkCoordinates>();

        // Карта "упакованная координата -> [ID блока, метадата]" исходных блоков
        public HashMap<Long, int[]> originalBlocks = new HashMap<Long, int[]>();

        // Излеченные зоны: {x, y, z, radius}
        public List<int[]> curedZones = new ArrayList<int[]>();

        public ModWorldData() {
            super(DATA_NAME);
        }

        public ModWorldData(String name) {
            super(name);
        }

        // Единая точка доступа: строго perWorldStorage измерения 0
        public static ModWorldData get(World world) {
            ModWorldData data = (ModWorldData) world.perWorldStorage.loadData(ModWorldData.class, DATA_NAME);
            if (data == null) {
                data = new ModWorldData();
                world.perWorldStorage.setData(DATA_NAME, data);
            }
            return data;
        }

        // Упаковка координаты в один long: 26 бит X | 26 бит Z | 12 бит Y
        public static long packCoords(int x, int y, int z) {
            return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (long) (y & 0xFFF);
        }

        // ---------- Желудочки ----------

        public void addGastricCenter(int x, int y, int z) {
            gastricCenters.add(new ChunkCoordinates(x, y, z));
            this.markDirty();
        }

        public boolean hasGastricNear(int x, int y, int z, double radius) {
            for (int i = 0; i < gastricCenters.size(); i++) {
                ChunkCoordinates c = gastricCenters.get(i);
                double dx = c.posX - x;
                double dy = c.posY - y;
                double dz = c.posZ - z;
                if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                    return true;
                }
            }
            return false;
        }

        // ---------- Исходные блоки ----------

        public void addOriginalBlock(int x, int y, int z, int blockId, int meta) {
            originalBlocks.put(Long.valueOf(packCoords(x, y, z)), new int[]{blockId, meta});
            this.markDirty();
        }

        // Возвращает null, если исходный блок не записан
        public int[] getOriginalBlock(int x, int y, int z) {
            return originalBlocks.get(Long.valueOf(packCoords(x, y, z)));
        }

        // ---------- Излеченные зоны ----------

        public void markCuredZone(int x, int y, int z, int radius) {
            curedZones.add(new int[]{x, y, z, radius});
            this.markDirty();
        }

        // Заражение в излеченной зоне больше никогда не стартует
        public boolean isCuredAt(int x, int y, int z) {
            for (int i = 0; i < curedZones.size(); i++) {
                int[] zone = curedZones.get(i);
                int dx = zone[0] - x;
                int dy = zone[1] - y;
                int dz = zone[2] - z;
                if (dx * dx + dy * dy + dz * dz <= zone[3] * zone[3]) {
                    return true;
                }
            }
            return false;
        }

        // ---------- Очки ----------

        public void addKillPoints(int points) {
            killPoints += points;
            this.markDirty();
        }

        // ---------- NBT ----------

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            this.meteorFallen = nbt.getBoolean("MeteorFallen");
            this.killPoints = nbt.getInteger("KillPoints");

            this.gastricCenters.clear();
            NBTTagList gastricList = nbt.getTagList("GastricCenters", 10);
            for (int i = 0; i < gastricList.tagCount(); i++) {
                NBTTagCompound tag = gastricList.getCompoundTagAt(i);
                gastricCenters.add(new ChunkCoordinates(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z")));
            }

            this.originalBlocks.clear();
            NBTTagList blocksList = nbt.getTagList("OriginalBlocks", 10);
            for (int i = 0; i < blocksList.tagCount(); i++) {
                NBTTagCompound tag = blocksList.getCompoundTagAt(i);
                long key = tag.getLong("K");
                int[] value = new int[]{tag.getInteger("Id"), tag.getInteger("M")};
                originalBlocks.put(Long.valueOf(key), value);
            }

            this.curedZones.clear();
            NBTTagList curedList = nbt.getTagList("CuredZones", 10);
            for (int i = 0; i < curedList.tagCount(); i++) {
                NBTTagCompound tag = curedList.getCompoundTagAt(i);
                curedZones.add(new int[]{tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z"), tag.getInteger("R")});
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound nbt) {
            nbt.setBoolean("MeteorFallen", this.meteorFallen);
            nbt.setInteger("KillPoints", this.killPoints);

            NBTTagList gastricList = new NBTTagList();
            for (int i = 0; i < gastricCenters.size(); i++) {
                ChunkCoordinates c = gastricCenters.get(i);
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("X", c.posX);
                tag.setInteger("Y", c.posY);
                tag.setInteger("Z", c.posZ);
                gastricList.appendTag(tag);
            }
            nbt.setTag("GastricCenters", gastricList);

            NBTTagList blocksList = new NBTTagList();
            for (HashMap.Entry<Long, int[]> entry : originalBlocks.entrySet()) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setLong("K", entry.getKey().longValue());
                tag.setInteger("Id", entry.getValue()[0]);
                tag.setInteger("M", entry.getValue()[1]);
                blocksList.appendTag(tag);
            }
            nbt.setTag("OriginalBlocks", blocksList);

            NBTTagList curedList = new NBTTagList();
            for (int i = 0; i < curedZones.size(); i++) {
                int[] zone = curedZones.get(i);
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("X", zone[0]);
                tag.setInteger("Y", zone[1]);
                tag.setInteger("Z", zone[2]);
                tag.setInteger("R", zone[3]);
                curedList.appendTag(tag);
            }
            nbt.setTag("CuredZones", curedList);
        }
    }

    // ================= ОБРАБОТЧИК ТИКОВ МИРА =================

    public static class WorldTickHandler {

        // Зафиксированные значения (в ТЗ не заданы; поменяю, если скажешь)
        public static final int METEOR_FALL_TIME = 72000;      // 3 игровых дня
        public static final double METEOR_EXPLOSION_POWER = 6.0D; // сила кратера
        public static final int METEOR_RADIUS = 5;             // радиус метеорита

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);

            if (!data.meteorFallen && world.getTotalWorldTime() >= METEOR_FALL_TIME) {
                // Если игроков нет — ждём первого игрока, флаг пока не ставим
                MinecraftServer server = MinecraftServer.getServer();
                if (server == null || server.getConfigurationManager().playerEntityList.isEmpty()) {
                    return;
                }

                data.meteorFallen = true;
                data.markDirty();
                spawnMeteorNearRandomPlayer(world);
            }
        }

        private void spawnMeteorNearRandomPlayer(World world) {
            MinecraftServer server = MinecraftServer.getServer();
            if (server == null) {
                return;
            }

            List players = server.getConfigurationManager().playerEntityList;
            if (players == null || players.isEmpty()) {
                return;
            }

            EntityPlayer player = (EntityPlayer) players.get(world.rand.nextInt(players.size()));

            // 50–100 блоков от игрока в случайном направлении
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double distance = 50.0D + world.rand.nextDouble() * 50.0D;
            int mx = (int) Math.round(player.posX + Math.cos(angle) * distance);
            int mz = (int) Math.round(player.posZ + Math.sin(angle) * distance);
            int my = world.getTopSolidOrLiquidBlock(mx, mz);

            // Взрыв, образующий кратер
            world.newExplosion(null, (double) mx + 0.5D, (double) my + 1.0D, (double) mz + 0.5D,
                    (float) METEOR_EXPLOSION_POWER, false, true);

            // Строим метеорит из Обсидиана и Блоков плоти с одним Желудочком внутри
            buildMeteor(world, mx, my, mz);

            world.playSoundEffect((double) mx + 0.5D, (double) my + 1.0D, (double) mz + 0.5D,
                    "ambient.weather.thunder", 5.0F, 0.4F);
        }

        public void buildMeteor(World world, int cx, int cy, int cz) {
            int r = METEOR_RADIUS;
            int rSq = r * r;
            int innerSq = (r - 1) * (r - 1);

            ModWorldData data = ModWorldData.get(world);

            // Оболочка из обсидиана, внутренность — плоть
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        int distSq = dx * dx + dy * dy + dz * dz;
                        if (distSq > rSq) {
                            continue;
                        }
                        int bx = cx + dx;
                        int by = cy + dy;
                        int bz = cz + dz;

                        if (distSq >= innerSq) {
                            setBlockRecorded(world, data, bx, by, bz, Blocks.obsidian, 0);
                        } else {
                            setBlockRecorded(world, data, bx, by, bz, MainMod.blockFlesh, 0);
                        }
                    }
                }
            }

            // Желудочек внутри: полый кокон 3x3x3 из Желудочных стенок, в центре — Кислота
            int gy = cy;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int bx = cx + dx;
                        int by = gy + dy;
                        int bz = cz + dz;
                        if (dx == 0 && dy == 0 && dz == 0) {
                            setBlockRecorded(world, data, bx, by, bz, MainMod.blockAcid, 0);
                        } else {
                            setBlockRecorded(world, data, bx, by, bz, MainMod.blockGastricWall, 0);
                        }
                    }
                }
            }

            // Регистрируем Желудочек в мировых данных
            data.addGastricCenter(cx, gy, cz);
        }

        // Записывает исходный блок перед заменой (для отката Антидотом в Шаге 13)
        public void setBlockRecorded(World world, ModWorldData data, int x, int y, int z, Block block, int meta) {
            int existingId = Block.getIdFromBlock(world.getBlock(x, y, z));
            if (existingId != 0) {
                int existingMeta = world.getBlockMetadata(x, y, z);
                data.addOriginalBlock(x, y, z, existingId, existingMeta);
            }
            world.setBlock(x, y, z, block, meta, 3);
        }
    }
    // ================= ШАГ 3 (ЧАСТЬ 1 ИЗ 3): МИНИ-МЕТЕОРИТ БОССА + СФЕРА УЛЬЯ =================

    public static class StructureGenerator {

        // Зафиксированные значения: сфера 50 блоков в диаметре (радиус 25 — по ТЗ),
        // ножки и лабиринт достроим в частях 2 и 3
        public static final int HIVE_RADIUS = 25;
        public static final int HIVE_CENTER_HEIGHT = 25; // центр сферы над уровнем земли

        // ---------- Мини-метеорит Босса: 7x7 основание, 2 блока высоты ----------
        // Вызывается из снаряда Босса (Шаг 11): сначала взрыв, потом структура
        // Перегрузка без высоты: берём верхнюю поверхность в колонке
        public static void buildBossMiniMeteor(World world, int cx, int cz) {
            buildBossMiniMeteor(world, cx, world.getTopSolidOrLiquidBlock(cx, cz), cz);
        }

        public static void buildBossMiniMeteor(World world, int cx, int cy, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            // Взрыв при падении
            world.newExplosion(null, (double) cx + 0.5D, (double) cy + 2.5D, (double) cz + 0.5D,
                    6.0F, false, true);

            // Основание 7x7: края — обсидиан, внутренность — плоть; второй слой только внутри
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (edge) {
                        ticks.setBlockRecorded(world, data, cx + dx, cy, cz + dz, Blocks.obsidian, 0);
                    } else {
                        ticks.setBlockRecorded(world, data, cx + dx, cy, cz + dz, MainMod.blockFlesh, 0);
                        ticks.setBlockRecorded(world, data, cx + dx, cy + 1, cz + dz, MainMod.blockFlesh, 0);
                    }
                }
            }

            // Кислота в ядре
            ticks.setBlockRecorded(world, data, cx, cy, cz, MainMod.blockAcid, 0);

            world.playSoundEffect((double) cx + 0.5D, (double) cy + 1.0D, (double) cz + 0.5D,
                    "ambient.weather.thunder", 5.0F, 0.5F);
        }

        // ---------- Улей: сфера-оболочка из Желудочных стенок ----------
        // Центр сферы: (cx, groundY + 25, cz). Строится со 2-й по 48-ю высоту над землёй.
        // Ножки пробьют её снизу в части 2, лабиринт и купол — там же и в части 3.
        public static void buildHiveSphere(World world, int cx, int groundY, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            int cy = groundY + HIVE_CENTER_HEIGHT;
            int r = HIVE_RADIUS;
            int rSq = r * r;
            int innerSq = (r - 1) * (r - 1);

            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        int distSq = dx * dx + dy * dy + dz * dz;
                        if (distSq > rSq || distSq < innerSq) {
                            continue;
                        }
                        int by = cy + dy;
                        if (by < 1 || by > 255) {
                            continue;
                        }
                        ticks.setBlockRecorded(world, data, cx + dx, by, cz + dz, MainMod.blockGastricWall, 0);
                    }
                }
            }
        }
        // ---------- Ножки Улья: полые опоры со сквозными выходами 3x3 на поверхность ----------
        // 4 ножки на диагоналях от центра, каждая — шахта от земли до сферы с выходом внутрь.
        public static void buildHiveLegs(World world, int cx, int groundY, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            int cy = groundY + HIVE_CENTER_HEIGHT;
            int r = HIVE_RADIUS;

            // 4 ножки на диагоналях, отступ 8 блоков от центра
            int[][] legOffsets = new int[][]{{8, 8}, {-8, 8}, {8, -8}, {-8, -8}};

            for (int leg = 0; leg < 4; leg++) {
                int lx = cx + legOffsets[leg][0];
                int lz = cz + legOffsets[leg][1];

                // Ствол ножки: полая труба 5x5 (стена 1 блок) от земли до центра сферы
                for (int y = groundY; y <= cy; y++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                            int bx = lx + dx;
                            int bz = lz + dz;
                            if (wall) {
                                ticks.setBlockRecorded(world, data, bx, y, bz, MainMod.blockGastricWall, 0);
                            } else if (y > groundY) {
                                // Внутренность ножки пустая (проход мобов), не трогаем землю на уровне groundY
                                ticks.setBlockRecorded(world, data, bx, y, bz, Blocks.air, 0);
                            }
                        }
                    }
                }

                // Сквозной выход на поверхность у подножия: арка 4x4 в стене ножки,
                // ориентирована от центра Улья наружу
                int outX = Integer.signum(legOffsets[leg][0]);
                int outZ = Integer.signum(legOffsets[leg][1]);
                for (int h = 0; h < 4; h++) {
                    for (int t = -1; t <= 2; t++) {
                        // Вырезаем проём 4 ширины x 4 высоты на внешней стороне ствола
                        int bx = lx + outX * 2 + outX * (h >= 0 ? 0 : 0) + (outZ != 0 ? t : 0) - (outZ != 0 ? 0 : 0);
                        int bz = lz + outZ * 2 + (outX != 0 ? t : 0);
                        int by = groundY + h + 1;
                        ticks.setBlockRecorded(world, data, bx, by, bz, Blocks.air, 0);
                    }
                }

                // Проход из ножки внутрь Улья: пробиваем стенку сферы на уровне центра
                int entryX = lx + outX * 0;
                int entryZ = lz + outZ * 0;
                for (int h = -1; h <= 2; h++) {
                    for (int t = -1; t <= 1; t++) {
                        int bx = entryX + (outZ != 0 ? t : 0);
                        int bz = entryZ + (outX != 0 ? t : 0);
                        int by = cy + h;
                        if (by < 1 || by > 255) {
                            continue;
                        }
                        // Пробиваем тоннель от ножки к центру через толщу оболочки
                        for (int step = 0; step <= 12; step++) {
                            int px = bx + outX * step;
                            int pz = bz + outZ * step;
                            ticks.setBlockRecorded(world, data, px, by, pz, Blocks.air, 0);
                        }
                    }
                }
            }
        }

        // ---------- Нижний лабиринт Улья (внутренняя половина сферы) ----------
        // Круговой коридор радиуса 16 с 8 радиальными коридорами и комнатами 5x5,
        // пол — Блоки-пасти, стены — Желудочные стенки, высота прохода 3.
        public static void buildHiveLabyrinth(World world, int cx, int groundY, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            int cy = groundY + HIVE_CENTER_HEIGHT;
            int corridorR = 16;

            // Кольцевой коридор: вычищаем туннель 3 высоты по окружности
            for (int angleStep = 0; angleStep < 360; angleStep++) {
                double rad = Math.toRadians((double) angleStep);
                int px = cx + (int) Math.round(Math.cos(rad) * (double) corridorR);
                int pz = cz + (int) Math.round(Math.sin(rad) * (double) corridorR);
                for (int h = -1; h <= 1; h++) {
                    for (int w = -1; w <= 1; w++) {
                        ticks.setBlockRecorded(world, data, px + w, cy + h, pz, Blocks.air, 0);
                        ticks.setBlockRecorded(world, data, px, cy + h, pz + w, Blocks.air, 0);
                    }
                }
                // Пол коридора — Блок-пасть
                ticks.setBlockRecorded(world, data, px, cy - 2, pz, MainMod.blockMouth, 0);
            }

            // 8 радиальных коридоров от центра к кольцу
            for (int spoke = 0; spoke < 8; spoke++) {
                double rad = Math.toRadians((double) spoke * 45.0D);
                double dirX = Math.cos(rad);
                double dirZ = Math.sin(rad);
                for (int step = 0; step <= corridorR; step++) {
                    int px = cx + (int) Math.round(dirX * (double) step);
                    int pz = cz + (int) Math.round(dirZ * (double) step);
                    for (int h = -1; h <= 1; h++) {
                        for (int w = -1; w <= 1; w++) {
                            int bx = px + (Math.abs(dirZ) > Math.abs(dirX) ? w : 0);
                            int bz = pz + (Math.abs(dirX) > Math.abs(dirZ) ? w : 0);
                            ticks.setBlockRecorded(world, data, bx, cy + h, bz, Blocks.air, 0);
                        }
                    }
                    // Пол — Блок-пасть
                    int fx = px + (Math.abs(dirZ) > Math.abs(dirX) ? 0 : 0);
                    int fz = pz;
                    ticks.setBlockRecorded(world, data, fx, cy - 2, fz, MainMod.blockMouth, 0);
                }
            }

            // 4 комнаты 5x5x4 в рёбрах между радиальными коридорами
            int[] roomAngles = new int[]{1, 3, 5, 7};
            for (int i = 0; i < roomAngles.length; i++) {
                double rad = Math.toRadians((double) roomAngles[i] * 45.0D);
                int rx = cx + (int) Math.round(Math.cos(rad) * 10.0D);
                int rz = cz + (int) Math.round(Math.sin(rad) * 10.0D);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int dy = -1; dy <= 2; dy++) {
                            ticks.setBlockRecorded(world, data, rx + dx, cy + dy, rz + dz, Blocks.air, 0);
                        }
                        ticks.setBlockRecorded(world, data, rx + dx, cy - 2, rz + dz, MainMod.blockMouth, 0);
                    }
                }
            }

            // Соединяем лабиринт с ножками: вычищаем подходы от кольца к устьям ножек
            for (int leg = 0; leg < 4; leg++) {
                int lx = cx + (leg == 0 || leg == 2 ? 8 : -8);
                int lz = cz + (leg == 0 || leg == 1 ? 8 : -8);
                for (int h = -1; h <= 1; h++) {
                    for (int w = -1; w <= 1; w++) {
                        ticks.setBlockRecorded(world, data, lx + w, cy + h, lz, Blocks.air, 0);
                        ticks.setBlockRecorded(world, data, lx, cy + h, lz + w, Blocks.air, 0);
                    }
                }
            }
        }
        // ---------- Купол Улья (верхняя половина): пустой, закрытый, пол выстелен Блоками-пасть ----------
        public static void buildHiveDome(World world, int cx, int groundY, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            int cy = groundY + HIVE_CENTER_HEIGHT;
            int r = HIVE_RADIUS;

            // Купол: внутренность верхней половины сферы вычищаем, пол купола выстилаем Пастями
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = 0; dy <= r; dy++) {
                        int distSq = dx * dx + dy * dy + dz * dz;
                        int bx = cx + dx;
                        int by = cy + dy;
                        int bz = cz + dz;
                        if (by > 255) {
                            continue;
                        }
                        if (distSq < (r - 1) * (r - 1)) {
                            // Внутренность купола — воздух
                            ticks.setBlockRecorded(world, data, bx, by, bz, Blocks.air, 0);
                        }
                    }
                    // Пол купола — Блоки-пасти (в пределах купола)
                    if (dx * dx + dz * dz <= (r - 2) * (r - 2)) {
                        ticks.setBlockRecorded(world, data, cx + dx, cy, cz + dz, MainMod.blockMouth, 0);
                    }
                }
            }
        }
        // ---------- Блок Улья + Матка ----------
        public static void buildHiveCore(World world, int cx, int groundY, int cz) {
            ModWorldData data = ModWorldData.get(world);
            WorldTickHandler ticks = new WorldTickHandler();

            int cy = groundY + HIVE_CENTER_HEIGHT;

            // Блок Улья в центре пола купола
            ticks.setBlockRecorded(world, data, cx, cy, cz, MainMod.blockHiveCore, 0);

            // Матка рядом с Блоком Улья (со смещением, чтобы не пересекались)
            try {
                EntityHiveQueen queen = new EntityHiveQueen(world,
                        (double) cx + 5.5D, (double) cy + 0.5D, (double) cz + 5.5D);
                queen.setHomeArea(cx, cy, cz, 20);
                world.spawnEntityInWorld(queen);
            } catch (Exception ignored) {
            }

            // Регистрируем центр Улья как Желудочек: мобы спавнятся вокруг него без порога очков (Шаг 10)
            data.addGastricCenter(cx, cy, cz);
        }

        // ---------- Единая точка входа: строит Улей целиком ----------
        public static void buildHive(World world, int cx, int groundY, int cz) {
            buildHiveSphere(world, cx, groundY, cz);
            buildHiveLegs(world, cx, groundY, cz);
            buildHiveLabyrinth(world, cx, groundY, cz);
            buildHiveDome(world, cx, groundY, cz);
            buildHiveCore(world, cx, groundY, cz);
        }
    }
    // ================= ШАГ 4 (ЧАСТЬ 1 ИЗ 3): ДАННЫЕ ЗАРАЖЕНИЯ =================

    public static class InfectionData extends WorldSavedData {

        public static final String DATA_NAME = "FleshPlagueInfectionData";

        // Очередь фронта заражения: упакованная координата -> время готовности (тики)
        public HashMap<Long, Long> infectionFront = new HashMap<Long, Long>();

        // Недавние блоки плоти (семпл для спавна мобов), максимум 512
        public List<Long> recentFleshBlocks = new ArrayList<Long>();

        public InfectionData() {
            super(DATA_NAME);
        }

        public InfectionData(String name) {
            super(name);
        }

        public static InfectionData get(World world) {
            InfectionData data = (InfectionData) world.perWorldStorage.loadData(InfectionData.class, DATA_NAME);
            if (data == null) {
                data = new InfectionData();
                world.perWorldStorage.setData(DATA_NAME, data);
            }
            return data;
        }

        public void queueInfection(int x, int y, int z, long readyTime) {
            infectionFront.put(Long.valueOf(ModWorldData.packCoords(x, y, z)), Long.valueOf(readyTime));
            this.markDirty();
        }

        public void removeQueued(int x, int y, int z) {
            infectionFront.remove(Long.valueOf(ModWorldData.packCoords(x, y, z)));
            this.markDirty();
        }

        public void addRecentFlesh(int x, int y, int z) {
            recentFleshBlocks.add(Long.valueOf(ModWorldData.packCoords(x, y, z)));
            while (recentFleshBlocks.size() > 512) {
                recentFleshBlocks.remove(0);
            }
            this.markDirty();
        }

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            infectionFront.clear();
            NBTTagList front = nbt.getTagList("Front", 10);
            for (int i = 0; i < front.tagCount(); i++) {
                NBTTagCompound tag = front.getCompoundTagAt(i);
                infectionFront.put(Long.valueOf(tag.getLong("K")), Long.valueOf(tag.getLong("T")));
            }

            recentFleshBlocks.clear();
            NBTTagList recent = nbt.getTagList("Recent", 10);
            for (int i = 0; i < recent.tagCount(); i++) {
                NBTTagCompound tag = recent.getCompoundTagAt(i);
                recentFleshBlocks.add(Long.valueOf(tag.getLong("K")));
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound nbt) {
            NBTTagList front = new NBTTagList();
            for (java.util.Map.Entry<Long, Long> entry : infectionFront.entrySet()) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setLong("K", entry.getKey().longValue());
                tag.setLong("T", entry.getValue().longValue());
                front.appendTag(tag);
            }
            nbt.setTag("Front", front);

            NBTTagList recent = new NBTTagList();
            for (int i = 0; i < recentFleshBlocks.size(); i++) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setLong("K", recentFleshBlocks.get(i).longValue());
                recent.appendTag(tag);
            }
            nbt.setTag("Recent", recent);
        }
    }

    // Второй обработчик событий: FML подхватывает ВСЕ методы с @EventHandler
    @EventHandler
    public void initPhaseTwo(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new FleshLogicHandler());
    }
    // ================= ШАГ 4 (ЧАСТЬ 2 ИЗ 3): ДВИЖОК РАСПРОСТРАНЕНИЯ ПЛОТИ =================

    public static class FleshLogicHandler {

        public static final int MAX_INFECTIONS_PER_TICK = 8;
        public static final int INFECT_INTERVAL = 160;        // новый блок каждые 8 секунд
        public static final float ACID_DAMAGE = 4.0F;
        public static final float MOUTH_BITE_DAMAGE = 3.0F;
        public static final double MOUTH_SURFACE_CHANCE = 0.10D; // 10% пасть над поверхностью
        public static final int BEETLE_SPAWN_INTERVAL = 400;
        public static final double BEETLE_SPAWN_CHANCE = 0.50D;
        public static final int MAX_BEETLES_NEAR = 6;
        public static final double BEETLE_CHECK_RADIUS = 64.0D;

        private int beetleTimer = 0;
        private Random rand = new Random();

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            processInfectionFront(world, data);
            spawnBeetles(world, data);
        }

        // ---------- Фронт заражения: плоть расползается ----------

        private void processInfectionFront(World world, ModWorldData data) {
            InfectionData inf = InfectionData.get(world);
            long now = world.getTotalWorldTime();

            // Собираем готовые к заражению блоки (до лимита за тик)
            List<Long> ready = new ArrayList<Long>();
            for (java.util.Map.Entry<Long, Long> entry : inf.infectionFront.entrySet()) {
                if (ready.size() >= MAX_INFECTIONS_PER_TICK) {
                    break;
                }
                if (entry.getValue().longValue() <= now) {
                    ready.add(entry.getKey());
                }
            }

            for (int i = 0; i < ready.size(); i++) {
                long packed = ready.get(i).longValue();
                int[] coords = unpackCoords(packed);
                inf.infectionFront.remove(Long.valueOf(packed));

                int x = coords[0];
                int y = coords[1];
                int z = coords[2];

                // Проверки: блок всё ещё заменяемый и не в излеченной зоне
                if (data.isCuredAt(x, y, z)) {
                    continue;
                }
                int blockId = Block.getIdFromBlock(world.getBlock(x, y, z));
                if (blockId == 0 || !isInfectable(world, x, y, z)) {
                    continue;
                }

                // Заражаем: исходный блок -> Блок плоти
                data.addOriginalBlock(x, y, z, blockId, world.getBlockMetadata(x, y, z));
                world.setBlock(x, y, z, MainMod.blockFlesh, 0, 3);
                inf.addRecentFlesh(x, y, z);

                // 10% шанс поставить Блок-пасть над поверхностью
                if (world.rand.nextDouble() < MOUTH_SURFACE_CHANCE) {
                    int above = y + 1;
                    if (above <= 255 && world.getBlock(x, above, z) == Blocks.air && world.isAirBlock(x, above, z)) {
                        data.addOriginalBlock(x, above, z, 0, 0);
                        world.setBlock(x, above, z, MainMod.blockMouth, 0, 3);
                        inf.addRecentFlesh(x, above, z);
                    }
                }

                // Добавляем в очередь соседей снизу и по бокам (вверх — только через случайный шанс,
                // иначе плоть ползёт по поверхности слишком быстро)
                queueNeighbor(world, data, inf, x - 1, y, z, now);
                queueNeighbor(world, data, inf, x + 1, y, z, now);
                queueNeighbor(world, data, inf, x, y, z - 1, now);
                queueNeighbor(world, data, inf, x, y, z + 1, now);
                queueNeighbor(world, data, inf, x, y - 1, z, now);
                if (world.rand.nextDouble() < 0.15D) {
                    queueNeighbor(world, data, inf, x, y + 1, z, now);
                }
            }

            inf.markDirty();
        }

        private void queueNeighbor(World world, ModWorldData data, InfectionData inf, int x, int y, int z, long now) {
            if (y < 0 || y > 255) {
                return;
            }
            if (inf.infectionFront.containsKey(Long.valueOf(ModWorldData.packCoords(x, y, z)))) {
                return;
            }
            if (!isInfectable(world, x, y, z)) {
                return;
            }
            long jitter = rand.nextInt(INFECT_INTERVAL / 2);
            inf.infectionFront.put(Long.valueOf(ModWorldData.packCoords(x, y, z)), Long.valueOf(now + INFECT_INTERVAL + jitter));
        }

        // Заражаемое: природные блоки, простые постройки; не трогаем обсидиан, жидкости, воздух
        private boolean isInfectable(World world, int x, int y, int z) {
            int id = Block.getIdFromBlock(world.getBlock(x, y, z));
            if (id == 0) {
                return false;
            }
            Block block = Block.getBlockById(id);
            if (block == null) {
                return false;
            }
            // Наши блоки не заражаются повторно
            if (block == MainMod.blockFlesh || block == MainMod.blockGastricWall
                    || block == MainMod.blockMouth || block == MainMod.blockProtective
                    || block == MainMod.blockProtectiveDoor || block == MainMod.blockHiveCore
                    || block == MainMod.blockAcid) {
                return false;
            }
            if (block == Blocks.obsidian || block == Blocks.bedrock) {
                return false;
            }
            Material m = block.getMaterial();
            if (m == Material.water || m == Material.lava || m == Material.air) {
                return false;
            }
            // Защитный блок не заражается по определению
            return true;
        }

        public static int[] unpackCoords(long packed) {
            int y = (int) (packed & 0xFFF);
            int z = (int) ((packed >> 12) & 0x3FFFFFF);
            int x = (int) ((packed >> 38) & 0x3FFFFFF);
            // Знаковое расширение для отрицательных координат
            if (x >= 0x2000000) {
                x -= 0x4000000;
            }
            if (z >= 0x2000000) {
                z -= 0x4000000;
            }
            if (y >= 0x800) {
                y -= 0x1000;
            }
            return new int[]{x, y, z};
        }

        // ---------- Спавн жуков-паразитов у блоков плоти ----------

        private void spawnBeetles(World world, ModWorldData data) {
            beetleTimer++;
            if (beetleTimer < BEETLE_SPAWN_INTERVAL) {
                return;
            }
            beetleTimer = 0;

            if (world.rand.nextDouble() >= BEETLE_SPAWN_CHANCE) {
                return;
            }

            InfectionData inf = InfectionData.get(world);
            if (inf.recentFleshBlocks.isEmpty()) {
                return;
            }

            // Случайный недавний блок плоти
            long packed = inf.recentFleshBlocks.get(world.rand.nextInt(inf.recentFleshBlocks.size())).longValue();
            int[] coords = unpackCoords(packed);
            int x = coords[0];
            int y = coords[1] + 1;
            int z = coords[2];

            if (y < 1 || y > 255) {
                return;
            }
            if (world.getBlock(x, coords[1], z) != MainMod.blockFlesh) {
                return;
            }
            if (!world.isAirBlock(x, y, z) || !world.isAirBlock(x, y + 1, z)) {
                return;
            }

            // Лимит: не более 6 жуков в радиусе 64 от точки спавна
            if (countBeetlesNear(world, x, y, z) >= MAX_BEETLES_NEAR) {
                return;
            }

            EntityParasiteBeetle beetle = new EntityParasiteBeetle(world, x + 0.5D, y, z + 0.5D);
            world.spawnEntityInWorld(beetle);
        }

        private int countBeetlesNear(World world, int x, int y, int z) {
            int count = 0;
            for (int i = 0; i < world.loadedEntityList.size(); i++) {
                Object o = world.loadedEntityList.get(i);
                if (o instanceof EntityParasiteBeetle) {
                    EntityParasiteBeetle b = (EntityParasiteBeetle) o;
                    double dx = b.posX - x;
                    double dy = b.posY - y;
                    double dz = b.posZ - z;
                    if (dx * dx + dy * dy + dz * dz <= BEETLE_CHECK_RADIUS * BEETLE_CHECK_RADIUS) {
                        count++;
                    }
                }
            }
            return count;
        }
        // ---------- Урон кислоты, укусы Пасти, кислота плавит блоки ----------

        // Обновляет стоящих в кислоте и стоящих на Пастях: вызывается из onWorldTick
        private void damageEntitiesInAcid(World world) {
            for (int i = 0; i < world.loadedEntityList.size(); i++) {
                Object o = world.loadedEntityList.get(i);
                if (!(o instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase entity = (EntityLivingBase) o;

                // Существо в блоке кислоты получает урон каждые 20 тиков
                int bx = MathHelper.floor_double(entity.posX);
                int by = MathHelper.floor_double(entity.posY);
                int bz = MathHelper.floor_double(entity.posZ);
                if (world.getBlock(bx, by, bz) == MainMod.blockAcid
                        || world.getBlock(bx, by + 1, bz) == MainMod.blockAcid) {
                    if (world.getTotalWorldTime() % 20L == 0L) {
                        entity.attackEntityFrom(DamageSource.wither, ACID_DAMAGE);
                    }
                    // Игроку — ещё и отравление-эффект
                    if (entity instanceof EntityPlayer && world.getTotalWorldTime() % 40L == 0L) {
                        ((EntityPlayer) entity).addPotionEffect(new PotionEffect(Potion.poison.id, 100, 0));
                    }
                }

                // Существо стоит на Блоке-пасти — укус каждые 20 тиков
                int footY = MathHelper.floor_double(entity.posY - 0.1D);
                if (world.getBlock(bx, footY, bz) == MainMod.blockMouth) {
                    if (world.getTotalWorldTime() % 20L == 0L) {
                        entity.attackEntityFrom(DamageSource.cactus, MOUTH_BITE_DAMAGE);
                    }
                }
            }
        }

        // Кислота плавит блоки вокруг себя: раз в секунду на случайный соседний блок
        private void meltBlocksAroundAcid(World world, ModWorldData data) {
            if (world.getTotalWorldTime() % 20L != 0L) {
                return;
            }

            // Пробегаем по чанкам вокруг текущих Желудочков и мини-метеоритов: ищем кислоту в подгруженных чанках
            // Простая и надёжная схема: обходим список известного плотного окружения через очередь заражения.
            // Для плавления используем случайный блок плоти рядом с кислотой: ищем в recentFleshBlocks соседей кислоты.
            InfectionData inf = InfectionData.get(world);
            if (inf.recentFleshBlocks.isEmpty()) {
                return;
            }

            int checks = Math.min(16, inf.recentFleshBlocks.size());
            for (int i = 0; i < checks; i++) {
                long packed = inf.recentFleshBlocks.get(world.rand.nextInt(inf.recentFleshBlocks.size())).longValue();
                int[] coords = unpackCoords(packed);
                int x = coords[0];
                int y = coords[1];
                int z = coords[2];

                // Если рядом кислота — плавим этот блок плоти
                boolean nearAcid = world.getBlock(x - 1, y, z) == MainMod.blockAcid
                        || world.getBlock(x + 1, y, z) == MainMod.blockAcid
                        || world.getBlock(x, y - 1, z) == MainMod.blockAcid
                        || world.getBlock(x, y + 1, z) == MainMod.blockAcid
                        || world.getBlock(x, y, z - 1) == MainMod.blockAcid
                        || world.getBlock(x, y, z + 1) == MainMod.blockAcid;
                if (nearAcid && world.getBlock(x, y, z) == MainMod.blockFlesh) {
                    world.setBlockToAir(x, y, z);
                    inf.removeQueued(x, y, z);
                }
            }
        }

        // Обёртка: добавляем в конец существующего onWorldTick через новый метод-хук.
        // Чтобы не править старый код, выносим вызовы в отдельный слушатель ниже.
        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            // Не используется: страховка от случайной регистрации на клиентской шине
        }
    }

    // ================= ШАГ 4 (ЧАСТЬ 3): СЛУШАТЕЛЬ УРОНА КИСЛОТЫ =================

    public static class AcidDamageHandler {

        private Random rand = new Random();

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            new FleshLogicHandler().damageEntitiesInAcid(world);
            new FleshLogicHandler().meltBlocksAroundAcid(world, data);
        }
    }

    // Регистрация третьего обработчика — FML подхватит этот метод автоматически
    @EventHandler
    public void initPhaseThree(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new AcidDamageHandler());
    }
    // ================= ШАГ 5: ЗАРАЖЕНИЕ ИГРОКОВ (ПОРЦИОННЫЙ ОБРАБОТЧИК) =================

    public static class PlayerInfectionHandler {

        public static final int PROCESS_INTERVAL = 100;   // обрабатываем порцию раз в 5 секунд
        public static final int PORTION_SIZE = 8;         // до 8 игроков за порцию
        public static final double INFECT_CHANCE_ON_FLESH = 0.05D;  // в секунду стоя на плоти
        public static final double INFECT_CHANCE_IN_ACID = 0.20D;   // в секунду в кислоте
        public static final int STAGE_DURATION = 7200;    // тиков на одну стадию (6 минут)

        public static final String NBT_INFECTED = "fp_infected";
        public static final String NBT_STAGE = "fp_stage";
        public static final String NBT_TIMER = "fp_timer";

        private int processTimer = 0;
        private int cursor = 0;

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            processTimer++;
            if (processTimer < PROCESS_INTERVAL) {
                return;
            }
            processTimer = 0;

            List players = MinecraftServer.getServer().getConfigurationManager().playerEntityList;
            if (players == null || players.isEmpty()) {
                return;
            }

            // Порционная обработка: каждый раз берём следующие 8 игроков с конца прошлого захода
            int processed = 0;
            while (processed < PORTION_SIZE && players.size() > 0) {
                if (cursor >= players.size()) {
                    cursor = 0;
                }
                Object o = players.get(cursor);
                cursor++;
                processed++;

                if (o instanceof EntityPlayer) {
                    processPlayer(world, data, (EntityPlayer) o);
                }
            }
        }

        private void processPlayer(World world, ModWorldData data, EntityPlayer player) {
            NBTTagCompound nbt = player.getEntityData();

            boolean infected = nbt.getBoolean(NBT_INFECTED);

            // Контактное заражение: стоит на плоти или в кислоте
            int bx = MathHelper.floor_double(player.posX);
            int by = MathHelper.floor_double(player.posY);
            int bz = MathHelper.floor_double(player.posZ);
            boolean onFlesh = world.getBlock(bx, by - 1, bz) == MainMod.blockFlesh;
            boolean inAcid = world.getBlock(bx, by, bz) == MainMod.blockAcid
                    || world.getBlock(bx, by + 1, bz) == MainMod.blockAcid;

            if (!infected && (onFlesh || inAcid)) {
                double chance = inAcid ? INFECT_CHANCE_IN_ACID : INFECT_CHANCE_ON_FLESH;
                if (world.rand.nextDouble() < chance) {
                    infectPlayer(player);
                    world.playSoundAtEntity(player, "mob.wither.idle", 0.8F, 0.4F);
                }
            }

            if (!nbt.getBoolean(NBT_INFECTED)) {
                return;
            }

            // Прогресс болезни
            int stage = nbt.getInteger(NBT_STAGE);
            int timer = nbt.getInteger(NBT_TIMER) + PROCESS_INTERVAL;
            nbt.setInteger(NBT_TIMER, timer);

            applyStageEffects(world, player, stage);

            if (timer >= STAGE_DURATION) {
                timer = 0;
                stage++;
                nbt.setInteger(NBT_STAGE, stage);
                nbt.setInteger(NBT_TIMER, timer);

                if (stage > 3) {
                    // Конец 3-й стадии: игрок умирает от заражения
                    player.attackEntityFrom(DamageSource.magic, 1000.0F);
                }
            }
        }

        private void applyStageEffects(World world, EntityPlayer player, int stage) {
            if (stage <= 0) {
                stage = 1;
            }

            if (stage == 1) {
                player.addPotionEffect(new PotionEffect(Potion.hunger.id, PROCESS_INTERVAL + 20, 0));
                if (world.rand.nextDouble() < 0.10D) {
                    player.addPotionEffect(new PotionEffect(Potion.confusion.id, 100, 0));
                }
            } else if (stage == 2) {
                player.addPotionEffect(new PotionEffect(Potion.hunger.id, PROCESS_INTERVAL + 20, 1));
                player.addPotionEffect(new PotionEffect(Potion.weakness.id, PROCESS_INTERVAL + 20, 0));
                if (world.rand.nextDouble() < 0.15D) {
                    player.addPotionEffect(new PotionEffect(Potion.poison.id, 120, 0));
                }
            } else {
                player.addPotionEffect(new PotionEffect(Potion.hunger.id, PROCESS_INTERVAL + 20, 2));
                player.addPotionEffect(new PotionEffect(Potion.weakness.id, PROCESS_INTERVAL + 20, 1));
                if (world.getTotalWorldTime() % 200L == 0L) {
                    player.attackEntityFrom(DamageSource.wither, 2.0F);
                }
                if (world.rand.nextDouble() < 0.10D) {
                    player.addPotionEffect(new PotionEffect(Potion.blindness.id, 80, 0));
                }
            }

            // Кашель заражённого
            if (world.rand.nextDouble() < 0.05D) {
                world.playSoundAtEntity(player, "mob.villager.idle", 0.5F, 0.3F);
            }
        }

        // ---------- Публичные методы (Антидот в Шаге 13 зовёт curePlayer) ----------

        public static void infectPlayer(EntityPlayer player) {
            NBTTagCompound nbt = player.getEntityData();
            if (nbt.getBoolean(NBT_INFECTED)) {
                return;
            }
            nbt.setBoolean(NBT_INFECTED, true);
            nbt.setInteger(NBT_STAGE, 1);
            nbt.setInteger(NBT_TIMER, 0);
        }

        public static boolean isInfected(EntityPlayer player) {
            return player.getEntityData().getBoolean(NBT_INFECTED);
        }

        public static int getStage(EntityPlayer player) {
            return player.getEntityData().getInteger(NBT_STAGE);
        }

        public static void curePlayer(EntityPlayer player) {
            NBTTagCompound nbt = player.getEntityData();
            nbt.setBoolean(NBT_INFECTED, false);
            nbt.setInteger(NBT_STAGE, 0);
            nbt.setInteger(NBT_TIMER, 0);
            player.removePotionEffect(Potion.hunger.id);
            player.removePotionEffect(Potion.weakness.id);
            player.removePotionEffect(Potion.poison.id);
            player.removePotionEffect(Potion.confusion.id);
            player.removePotionEffect(Potion.blindness.id);
        }

        // Смерть от заражения: на месте смерти вылупляется Заражённый человек
        @SubscribeEvent
        public void onLivingDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            if (!(event.entityLiving instanceof EntityPlayer)) {
                return;
            }

            EntityPlayer player = (EntityPlayer) event.entityLiving;
            if (!player.getEntityData().getBoolean(NBT_INFECTED)) {
                return;
            }

            World world = player.worldObj;
            EntityInfectedHuman spawn = new EntityInfectedHuman(world, player.posX, player.posY, player.posZ);
            world.spawnEntityInWorld(spawn);
        }
    }

    // Регистрация обработчика заражения игроков
    @EventHandler
    public void initPhaseFive(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new PlayerInfectionHandler());
    }
    // ================= ШАГ 6: ИИ ЖУКОВ-ПАРАЗИТОВ =================

    public static class BeetleAIService {

        public static final double BEETLE_MAX_HEALTH = 8.0D;
        public static final double BEETLE_SPEED = 0.30D;
        public static final float BEETLE_BITE_DAMAGE = 2.0F;
        public static final int BEETLE_BITE_COOLDOWN = 20; // укус не чаще раза в секунду
        public static final String NBT_AI_READY = "fp_beetle_ai";
        public static final String NBT_NEXT_BITE = "fp_next_bite";

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityParasiteBeetle)) {
                    continue;
                }
                EntityParasiteBeetle beetle = (EntityParasiteBeetle) o;
                if (beetle.isDead) {
                    continue;
                }

                // Настройка ИИ один раз за жизнь жука (флаг хранится в его данных)
                if (!beetle.getEntityData().getBoolean(NBT_AI_READY)) {
                    initBeetleAI(beetle);
                    beetle.getEntityData().setBoolean(NBT_AI_READY, true);
                }

                // Укус вручную: у базового моба нет атрибута урона, поэтому бьём сами
                EntityLivingBase target = beetle.getAttackTarget();
                if (target != null && !target.isDead && beetle.getDistanceToEntity(target) < 1.6D) {
                    long now = world.getTotalWorldTime();
                    if (now >= beetle.getEntityData().getLong(NBT_NEXT_BITE)) {
                        target.attackEntityFrom(DamageSource.causeMobDamage(beetle), BEETLE_BITE_DAMAGE);
                        world.playSoundAtEntity(beetle, "mob.spider.say", 0.6F, 0.6F + world.rand.nextFloat() * 0.3F);
                        beetle.getEntityData().setLong(NBT_NEXT_BITE, now + BEETLE_BITE_COOLDOWN);
                    }
                }
            }
        }

        private void initBeetleAI(EntityParasiteBeetle beetle) {
            beetle.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(BEETLE_MAX_HEALTH);
            beetle.setHealth((float) BEETLE_MAX_HEALTH);
            beetle.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(BEETLE_SPEED);

            // Приоритет задач: плавать -> атаковать -> гулять
            beetle.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(beetle));
            beetle.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(beetle, EntityPlayer.class, 1.2D, false));
            beetle.tasks.addTask(4, new net.minecraft.entity.ai.EntityAIWander(beetle, 1.0D));

            // Цели: обидчика — всегда, ближайшего игрока — по жадности
            beetle.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(beetle, true));
            beetle.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(beetle, EntityPlayer.class, 0, true));
        }
    }

    // Регистрация сервиса ИИ жуков
    @EventHandler
    public void initPhaseSix(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new BeetleAIService());
    }
    // ================= ШАГ 7: ИИ ЗАРАЖЁННОГО ЧЕЛОВЕКА И УСИЛЕННОГО ЗАРАЖЁННОГО =================

    public static class InfectedHumanAIService {

        public static final double INFECTED_MAX_HEALTH = 40.0D;   // по ТЗ
        public static final double INFECTED_SPEED = 0.25D;
        public static final float INFECTED_HIT_DAMAGE = 8.0F;     // по ТЗ
        public static final double INFECTED_REACH = 1.6D;

        public static final double ENHANCED_MAX_HEALTH = 60.0D;   // по ТЗ
        public static final double ENHANCED_SPEED = 0.35D;        // быстрее обычного
        public static final float ENHANCED_HIT_DAMAGE = 6.0F;     // в ТЗ не задано, поменяю по команде
        public static final double ENHANCED_REACH = 2.2D;

        public static final String NBT_AI_READY = "fp_human_ai";
        public static final String NBT_NEXT_HIT = "fp_next_hit";
        public static final int HIT_COOLDOWN = 25;

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityInfectedHuman) && !(o instanceof EntityEnhancedInfected)) {
                    continue;
                }
                EntityMob mob = (EntityMob) o;
                if (mob.isDead) {
                    continue;
                }

                // Настройка ИИ один раз за жизнь моба
                if (!mob.getEntityData().getBoolean(NBT_AI_READY)) {
                    initMobAI(mob);
                    mob.getEntityData().setBoolean(NBT_AI_READY, true);
                }

                // Атакует ВСЕХ живых существ, кроме своих (IFleshMob): меняем цель, если она — свой
                EntityLivingBase target = mob.getAttackTarget();
                if (target instanceof IFleshMob) {
                    mob.setAttackTarget(null);
                    target = null;
                }

                // Удар вплотную: вручную, у заготовки моба нет атрибута атаки
                if (target != null && !target.isDead) {
                    double reach = (mob instanceof EntityEnhancedInfected) ? ENHANCED_REACH : INFECTED_REACH;
                    float damage = (mob instanceof EntityEnhancedInfected) ? ENHANCED_HIT_DAMAGE : INFECTED_HIT_DAMAGE;

                    if (mob.getDistanceToEntity(target) < reach) {
                        long now = world.getTotalWorldTime();
                        if (now >= mob.getEntityData().getLong(NBT_NEXT_HIT)) {
                            target.attackEntityFrom(DamageSource.causeMobDamage(mob), damage);
                            world.playSoundAtEntity(mob, "mob.zombie.attack", 0.7F, 0.8F + world.rand.nextFloat() * 0.2F);
                            mob.getEntityData().setLong(NBT_NEXT_HIT, now + HIT_COOLDOWN);
                        }
                    }

                    // Укус заражённого вплотную заражает игрока болезнью из Шага 5
                    if (target instanceof EntityPlayer && mob.getDistanceToEntity(target) < 1.4D) {
                        PlayerInfectionHandler.infectPlayer((EntityPlayer) target);
                    }
                }
            }
        }

        private void initMobAI(EntityMob mob) {
            double maxHealth;
            double speed;

            if (mob instanceof EntityEnhancedInfected) {
                maxHealth = ENHANCED_MAX_HEALTH;
                speed = ENHANCED_SPEED;
            } else {
                maxHealth = INFECTED_MAX_HEALTH;
                speed = INFECTED_SPEED;
            }

            mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(maxHealth);
            mob.setHealth((float) maxHealth);
            mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(speed);

            // Приоритет: плавать -> атаковать -> бродить
            mob.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(mob));
            mob.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(mob, EntityLivingBase.class, 1.0D, false));
            mob.tasks.addTask(5, new net.minecraft.entity.ai.EntityAIWander(mob, 0.8D));

            // Цели: обидчик — всегда (кроме своих), ближайшая живая цель — по жадности
            mob.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(mob, true));
            mob.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(mob, EntityLivingBase.class, 0, true));

            // Усиленный выше Эндермена (~3.3 блока) — stepHeight уже задан в Шаге 1 (1.5)
        }
    }

    // Регистрация сервиса ИИ заражённых людей
    @EventHandler
    public void initPhaseSeven(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new InfectedHumanAIService());
    }
    // ================= ШАГ 8: СТРОИТЕЛЬ УЛЬЕВ И МАТКА =================

    public static class HiveService {

        public static final double BUILDER_MAX_HEALTH = 60.0D;
        public static final double BUILDER_SPEED = 0.20D;
        public static final float BUILDER_HIT_DAMAGE = 6.0F;   // в ТЗ не задано, поменяю по команде
        public static final double BUILDER_REACH = 2.5D;

        public static final double QUEEN_MAX_HEALTH = 200.0D;
        public static final int BIRTH_INTERVAL = 24000;        // раз в игровой день
        public static final double QUEEN_REGEN_PER_SECOND = 1.0D;
        public static final double MIN_HIVE_SPACING = 60.0D;   // не строить Улей рядом с чужим Желудочком

        public static final String NBT_AI_READY = "fp_hive_ai";
        public static final String NBT_BUILT = "fp_hive_built";
        public static final String NBT_NEXT_HIT = "fp_next_hit";
        public static final String NBT_BIRTH_TIMER = "fp_birth_timer";
        public static final int HIT_COOLDOWN = 30;

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof EntityHiveBuilder) {
                    processBuilder(world, data, (EntityHiveBuilder) o);
                } else if (o instanceof EntityHiveQueen) {
                    processQueen(world, data, (EntityHiveQueen) o);
                }
            }
        }

        // ---------- Строитель ----------

        private void processBuilder(World world, ModWorldData data, EntityHiveBuilder builder) {
            if (builder.isDead) {
                return;
            }

            if (!builder.getEntityData().getBoolean(NBT_AI_READY)) {
                initBuilderAI(world, builder);
                builder.getEntityData().setBoolean(NBT_AI_READY, true);
            }

            // Строит Улей один раз за жизнь: на месте, где стоит, если рядом нет чужого Желудочка
            if (!builder.getEntityData().getBoolean(NBT_BUILT)) {
                int bx = MathHelper.floor_double(builder.posX);
                int bz = MathHelper.floor_double(builder.posZ);
                int by = MathHelper.floor_double(builder.posY) - 1;

                if (!data.hasGastricNear(bx, by, bz, MIN_HIVE_SPACING)) {
                    builder.getEntityData().setBoolean(NBT_BUILT, true);
                    world.playSoundAtEntity(builder, "mob.irongolem.walk", 3.0F, 0.6F);
                    StructureGenerator.buildHive(world, bx, by, bz);
                } else {
                    // Место занято: уходит бродить дальше, попытается позже на новом месте
                    builder.getEntityData().setLong(NBT_NEXT_HIT, world.getTotalWorldTime() + 6000L);
                }
            }

            // Укус жвалами вплотную
            EntityLivingBase target = builder.getAttackTarget();
            if (target != null && !target.isDead && builder.getDistanceToEntity(target) < BUILDER_REACH) {
                long now = world.getTotalWorldTime();
                if (now >= builder.getEntityData().getLong(NBT_NEXT_HIT)) {
                    target.attackEntityFrom(DamageSource.causeMobDamage(builder), BUILDER_HIT_DAMAGE);
                    world.playSoundAtEntity(builder, "mob.irongolem.throw", 0.8F, 0.7F);
                    builder.getEntityData().setLong(NBT_NEXT_HIT, now + HIT_COOLDOWN);
                }
            }
        }

        private void initBuilderAI(World world, EntityHiveBuilder builder) {
            builder.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(BUILDER_MAX_HEALTH);
            builder.setHealth((float) BUILDER_MAX_HEALTH);
            builder.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(BUILDER_SPEED);

            builder.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(builder));
            builder.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(builder, EntityLivingBase.class, 1.0D, false));
            builder.tasks.addTask(6, new net.minecraft.entity.ai.EntityAIWander(builder, 0.6D));
            builder.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(builder, true));
            builder.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(builder, EntityPlayer.class, 0, true));
        }

        // ---------- Матка ----------

        private void processQueen(World world, ModWorldData data, EntityHiveQueen queen) {
            if (queen.isDead) {
                return;
            }

            if (!queen.getEntityData().getBoolean(NBT_AI_READY)) {
                initQueenAI(queen);
                queen.getEntityData().setBoolean(NBT_AI_READY, true);
            }

            // Матка привязана к Блоку Улья, рядом с которым заспавнилась (Шаг 3 строил её у ядра)
            NBTTagCompound nbt = queen.getEntityData();
            int cx = nbt.getInteger("fp_core_x");
            int cy = nbt.getInteger("fp_core_y");
            int cz = nbt.getInteger("fp_core_z");

            // Если Блок Улья цел — регенерация и роды; если сломан — матка "осиротела"
            boolean coreIntact = world.getBlock(cx, cy, cz) == MainMod.blockHiveCore;

            if (coreIntact) {
                // Регенерация: 1 HP в секунду, не выше максимума
                if (world.getTotalWorldTime() % 20L == 0L && queen.getHealth() < (float) QUEEN_MAX_HEALTH) {
                    queen.setHealth(Math.min(queen.getHealth() + (float) QUEEN_REGEN_PER_SECOND, (float) QUEEN_MAX_HEALTH));
                }

                // Роды раз в игровой день: 2 случайных существа мода
                long timer = nbt.getLong(NBT_BIRTH_TIMER) + 1L;
                if (timer >= BIRTH_INTERVAL) {
                    timer = 0L;
                    giveBirth(world, cx, cy, cz);
                    world.playSoundAtEntity(queen, "mob.enderdragon.growl", 2.0F, 0.5F);
                }
                nbt.setLong(NBT_BIRTH_TIMER, timer);
            }
        }

        private void initQueenAI(EntityHiveQueen queen) {
            queen.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(QUEEN_MAX_HEALTH);
            queen.setHealth((float) QUEEN_MAX_HEALTH);
            // Матка почти не ходит: без задач атаки, по умолчанию стоит

            // Запоминаем координаты Блока Улья, рядом с которым её построил Шаг 3
            World world = queen.worldObj;
            int qx = MathHelper.floor_double(queen.posX);
            int qy = MathHelper.floor_double(queen.posY);
            int qz = MathHelper.floor_double(queen.posZ);
            for (int dx = -8; dx <= 8; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -8; dz <= 8; dz++) {
                        if (world.getBlock(qx + dx, qy + dy, qz + dz) == MainMod.blockHiveCore) {
                            queen.getEntityData().setInteger("fp_core_x", qx + dx);
                            queen.getEntityData().setInteger("fp_core_y", qy + dy);
                            queen.getEntityData().setInteger("fp_core_z", qz + dz);
                            return;
                        }
                    }
                }
            }
        }

        // ---------- Роды: 2 случайных существа мода ----------

        private void giveBirth(World world, int cx, int cy, int cz) {
            for (int birth = 0; birth < 2; birth++) {
                // Пул: 0 — жук, 1 — заражённый, 2 — усиленный, 3 — малый бомбардир,
                // 4 — строитель, 5 — большой бомбардир, 6 — пожиратель, 7 — колосс, 8 — исполин
                int roll = world.rand.nextInt(9);

                try {
                    Entity spawn = null;
                    double px = (double) cx + 0.5D + (world.rand.nextDouble() - 0.5D) * 8.0D;
                    double pz = (double) cz + 0.5D + (world.rand.nextDouble() - 0.5D) * 8.0D;

                    if (roll == 0) {
                        spawn = new EntityParasiteBeetle(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 1) {
                        spawn = new EntityInfectedHuman(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 2) {
                        spawn = new EntityEnhancedInfected(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 4) {
                        spawn = new EntityHiveBuilder(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 5) {
                        // Летающие бомбардиры: снаружи, на +35 блоков выше центрального блока
                        spawn = new EntityLargeBombardier(world, (double) cx + 0.5D, (double) cy + 35.0D, (double) cz + 0.5D);
                    } else if (roll == 6) {
                        spawn = new EntityDevourer(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 7) {
                        spawn = new EntityColossus(world, px, (double) cy + 1.0D, pz);
                    } else if (roll == 8) {
                        spawn = new EntityAncientTitan(world, px, (double) cy + 1.0D, pz);
                    } else {
                        spawn = new EntitySmallBombardier(world, (double) cx + 0.5D, (double) cy + 35.0D, (double) cz + 0.5D);
                    }

                    if (spawn != null) {
                        world.spawnEntityInWorld(spawn);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    // Регистрация сервиса Улья
    @EventHandler
    public void initPhaseEight(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new HiveService());
    }
    // ================= ШАГ 9: ПОЖИРАТЕЛЬ И КОЛОСС =================

    public static class GiantCombatService {

        // ---------- Пожиратель ----------
        public static final double DEVOURER_MAX_HEALTH = 100.0D;
        public static final double DEVOURER_SPEED = 0.15D;
        public static final float DEVOURER_BITE_DAMAGE = 20.0F;
        public static final double DEVOURER_COVER_RANGE = 5.0D;   // радиус накрытия пастью
        public static final int DEVOURER_WINDUP = 20;             // 1 сек замах: встаёт на 2 задние лапы
        public static final int DEVOURER_COOLDOWN = 60;

        // ---------- Колосс ----------
        public static final double COLOSSUS_MAX_HEALTH = 400.0D;
        public static final double COLOSSUS_SPEED = 0.20D;
        public static final float COLOSSUS_MELEE_DAMAGE = 225.0F; // ваншот игрока
        public static final double COLOSSUS_MELEE_RANGE = 7.0D;
        public static final double COLOSSUS_GRAB_RANGE = 15.0D;   // захват щупальцами
        public static final int COLOSSUS_BEAM_INTERVAL = 1200;    // раз в минуту
        public static final int COLOSSUS_BEAM_DURATION = 60;      // 3 секунды
        public static final int COLOSSUS_SIREN_LEAD = 120;        // сирена за 6 сек до лучей
        public static final double COLOSSUS_BEAM_RADIUS = 64.0D;
        public static final float COLOSSUS_BEAM_DAMAGE_PER_SECOND = 75.0F; // 75 x 3 = 225 за цикл
        public static final int COLOSSUS_TELEPORT_INTERVAL = 200;
        public static final double COLOSSUS_TELEPORT_CHANCE = 0.25D;

        // DataWatcher: 25 — тики лучей осталось, 26 — тики сирены осталось
        public static final int DW_BEAM = 25;
        public static final int DW_SIREN = 26;

        public static final String NBT_AI_READY = "fp_giant_ai";
        public static final String NBT_NEXT_HIT = "fp_next_hit";
        public static final String NBT_WINDUP = "fp_windup";
        public static final String NBT_WINDUP_TARGET = "fp_windup_target";
        public static final String NBT_BEAM_TIMER = "fp_beam_timer";
        public static final String NBT_TP_TIMER = "fp_tp_timer";
        public static final int HIT_COOLDOWN = 40;

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof EntityDevourer) {
                    processDevourer(world, (EntityDevourer) o);
                } else if (o instanceof EntityColossus) {
                    processColossus(world, (EntityColossus) o);
                }
            }
        }

        // ---------- Пожиратель ----------

        private void processDevourer(World world, EntityDevourer devourer) {
            if (devourer.isDead) {
                return;
            }

            if (!devourer.getEntityData().getBoolean(NBT_AI_READY)) {
                initGiantAI(devourer, DEVOURER_MAX_HEALTH, DEVOURER_SPEED);
                devourer.getEntityData().setBoolean(NBT_AI_READY, true);
            }

            EntityLivingBase target = devourer.getAttackTarget();
            if (target == null || target.isDead || target instanceof IFleshMob) {
                return;
            }

            // Замах: встаёт на 2 задние лапы (анимация — в модели Шага 14), через 20 тиков накрывает пастью
            int windup = devourer.getEntityData().getInteger(NBT_WINDUP);
            if (windup > 0) {
                windup--;
                devourer.getEntityData().setInteger(NBT_WINDUP, windup);
                if (windup == 0) {
                    EntityLivingBase locked = findStoredTarget(world, devourer.getEntityData().getInteger(NBT_WINDUP_TARGET));
                    if (locked != null && !locked.isDead
                            && devourer.getDistanceToEntity(locked) < DEVOURER_COVER_RANGE + 2.0D) {
                        locked.attackEntityFrom(DamageSource.causeMobDamage(devourer), DEVOURER_BITE_DAMAGE);
                        world.playSoundAtEntity(devourer, "mob.irongolem.attack", 2.0F, 0.5F);
                        devourer.getEntityData().setLong(NBT_NEXT_HIT, world.getTotalWorldTime() + DEVOURER_COOLDOWN);
                    }
                }
                return;
            }

            // Начало замаха, если жертва в радиусе накрытия и кулдаун прошёл
            if (devourer.getDistanceToEntity(target) < DEVOURER_COVER_RANGE) {
                long now = world.getTotalWorldTime();
                if (now >= devourer.getEntityData().getLong(NBT_NEXT_HIT)) {
                    devourer.getEntityData().setInteger(NBT_WINDUP, DEVOURER_WINDUP);
                    devourer.getEntityData().setInteger(NBT_WINDUP_TARGET, target.getEntityId());
                    world.playSoundAtEntity(devourer, "mob.irongolem.walk", 2.0F, 0.6F);
                }
            }
        }

        // ---------- Колосс ----------

        private void processColossus(World world, EntityColossus colossus) {
            if (colossus.isDead) {
                return;
            }

            if (!colossus.getEntityData().getBoolean(NBT_AI_READY)) {
                initGiantAI(colossus, COLOSSUS_MAX_HEALTH, COLOSSUS_SPEED);
                colossus.getEntityData().setBoolean(NBT_AI_READY, true);
            }

            // Watchable-поля лучей: клиент их прочитает в рендере Шага 14
            net.minecraft.entity.DataWatcher dw = colossus.getDataWatcher();
            if (!colossus.getEntityData().getBoolean("fp_dw_added")) {
                dw.addObject(DW_BEAM, Integer.valueOf(0));
                dw.addObject(DW_SIREN, Integer.valueOf(0));
                colossus.getEntityData().setBoolean("fp_dw_added", true);
            }

            EntityLivingBase target = colossus.getAttackTarget();

            // Захват щупальцами: раз в 10 тиков стягиваем цель в радиусе 15 (не-модовую)
            if (target != null && !target.isDead && !(target instanceof IFleshMob)) {
                if (world.getTotalWorldTime() % 10L == 0L
                        && colossus.getDistanceToEntity(target) < COLOSSUS_GRAB_RANGE
                        && colossus.getDistanceToEntity(target) > COLOSSUS_MELEE_RANGE) {
                    double dx = colossus.posX - target.posX;
                    double dy = colossus.posY - target.posY;
                    double dz = colossus.posZ - target.posZ;
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > 0.1D) {
                        double pull = 0.35D;
                        target.motionX += (dx / dist) * pull;
                        target.motionY += 0.15D;
                        target.motionZ += (dz / dist) * pull;
                        world.playSoundAtEntity(colossus, "mob.endermen.portal", 0.5F, 0.5F);
                    }
                }

                // Ближний бой: 225 урона вплотную
                if (colossus.getDistanceToEntity(target) < COLOSSUS_MELEE_RANGE) {
                    long now = world.getTotalWorldTime();
                    if (now >= colossus.getEntityData().getLong(NBT_NEXT_HIT)) {
                        target.attackEntityFrom(DamageSource.causeMobDamage(colossus), COLOSSUS_MELEE_DAMAGE);
                        world.playSoundAtEntity(colossus, "mob.enderdragon.growl", 3.0F, 0.4F);
                        colossus.getEntityData().setLong(NBT_NEXT_HIT, now + HIT_COOLDOWN);
                    }
                }

                // Телепортация: раз в 200 тиков с шансом 25% прыжок ближе к цели
                long tpTimer = colossus.getEntityData().getLong(NBT_TP_TIMER) + 1L;
                if (tpTimer >= COLOSSUS_TELEPORT_INTERVAL) {
                    tpTimer = 0L;
                    if (world.rand.nextDouble() < COLOSSUS_TELEPORT_CHANCE) {
                        double angle = world.rand.nextDouble() * Math.PI * 2.0D;
                        double dist = 6.0D + world.rand.nextDouble() * 4.0D;
                        double nx = target.posX + Math.cos(angle) * dist;
                        double nz = target.posZ + Math.sin(angle) * dist;
                        world.playSoundEffect(colossus.posX, colossus.posY, colossus.posZ, "mob.endermen.portal", 2.0F, 1.0F);
                        colossus.setPosition(nx, colossus.posY, nz);
                        world.playSoundEffect(nx, colossus.posY, nz, "mob.endermen.portal", 2.0F, 1.0F);
                    }
                }
                colossus.getEntityData().setLong(NBT_TP_TIMER, tpTimer);
            }

            // ---------- Лучи: сирена за 6 сек, затем 3 секунды обстрела ----------
            long beamTimer = colossus.getEntityData().getLong(NBT_BEAM_TIMER) + 1L;
            colossus.getEntityData().setLong(NBT_BEAM_TIMER, beamTimer);

            if (beamTimer == (long) (COLOSSUS_BEAM_INTERVAL - COLOSSUS_SIREN_LEAD)) {
                // Вой-сирена перед лучами
                dw.updateObject(DW_SIREN, Integer.valueOf(COLOSSUS_SIREN_LEAD));
                world.playSoundAtEntity(colossus, "mob.wither.spawn", 5.0F, 0.4F);
            }

            if (beamTimer >= (long) COLOSSUS_BEAM_INTERVAL) {
                beamTimer = 0L;
                colossus.getEntityData().setLong(NBT_BEAM_TIMER, beamTimer);
                dw.updateObject(DW_SIREN, Integer.valueOf(0));
                dw.updateObject(DW_BEAM, Integer.valueOf(COLOSSUS_BEAM_DURATION));
                world.playSoundAtEntity(colossus, "ambient.weather.thunder", 5.0F, 0.5F);
            }

            int beamLeft = dw.getWatchableObjectInt(DW_BEAM);
            if (beamLeft > 0) {
                dw.updateObject(DW_BEAM, Integer.valueOf(beamLeft - 1));

                // Урон порциями раз в секунду: 75 x 3 секунды = 225 за цикл
                if (beamLeft % 20 == 0) {
                    fireBeamDamage(world, colossus);
                }
            }

            int sirenLeft = dw.getWatchableObjectInt(DW_SIREN);
            if (sirenLeft > 0) {
                dw.updateObject(DW_SIREN, Integer.valueOf(sirenLeft - 1));
            }
        }

        // Лучи во ВСЕ существа вокруг, КРОМЕ IFleshMob
        private void fireBeamDamage(World world, EntityColossus colossus) {
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase entity = (EntityLivingBase) o;
                if (entity instanceof IFleshMob || entity.isDead) {
                    continue;
                }
                if (colossus.getDistanceToEntity(entity) > COLOSSUS_BEAM_RADIUS) {
                    continue;
                }
                entity.attackEntityFrom(DamageSource.wither, COLOSSUS_BEAM_DAMAGE_PER_SECOND);
                entity.addPotionEffect(new PotionEffect(Potion.wither.id, 100, 2)); // сильное Иссушение
            }
            world.playSoundAtEntity(colossus, "ambient.weather.thunder", 3.0F, 1.5F);
        }

        // ---------- Общий ИИ гигантов ----------

        private void initGiantAI(EntityMob mob, double maxHealth, double speed) {
            mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(maxHealth);
            mob.setHealth((float) maxHealth);
            mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(speed);

            mob.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(mob));
            mob.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(mob, EntityLivingBase.class, 1.0D, false));
            mob.tasks.addTask(6, new net.minecraft.entity.ai.EntityAIWander(mob, 0.5D));
            mob.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(mob, true));
            mob.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(mob, EntityLivingBase.class, 0, true));
        }

        private EntityLivingBase findStoredTarget(World world, int entityId) {
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof EntityLivingBase && ((EntityLivingBase) o).getEntityId() == entityId) {
                    return (EntityLivingBase) o;
                }
            }
            return null;
        }

        // ---------- Дропы Колосса: ДНК №2 (17,5%) + Ядро Колосса (гарантированно) ----------
        @SubscribeEvent
        public void onLivingDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            if (!(event.entityLiving instanceof EntityColossus)) {
                return;
            }

            EntityColossus colossus = (EntityColossus) event.entityLiving;
            colossus.entityDropItem(new ItemStack(MainMod.itemColossusCore), 0.0F);
            if (colossus.worldObj.rand.nextDouble() < 0.175D) {
                colossus.entityDropItem(new ItemStack(MainMod.itemDNAPiece2), 0.0F);
            }
        }
    }

    // Регистрация сервиса гигантов
    @EventHandler
    public void initPhaseNine(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new GiantCombatService());
    }
    // ================= ШАГ 10: ДРЕВНИЙ ИСПОЛИН + ПОРОГИ СПАВНА + ОЧКИ + ЗАСАДА РОЯ =================
    // ================= + КОРРЕКТИРУЮЩИЙ СЕРВИС (иммунитеты, кислотные очки, жук-превращатель) =================

    public static class SpawnManagerService {

        // ---------- Древний Исполин ----------
        public static final double TITAN_MAX_HEALTH = 500.0D;
        public static final double TITAN_SPEED = 0.12D;
        public static final float TITAN_MELEE_DAMAGE = 150.0F;
        public static final double TITAN_MELEE_RANGE = 6.0D;
        public static final double TITAN_PULL_RADIUS = 24.0D;      // притягивание наземных и летающих
        public static final double TITAN_PULL_STRENGTH = 0.25D;
        public static final int TITAN_SPIT_INTERVAL = 160;         // плевок кислотой каждые 8 сек
        public static final int TITAN_SPIT_BLOCKS = 3;

        // ---------- Пороги спавна ----------
        public static final int SPAWN_INTERVAL = 200;              // попытка спавна раз в 10 сек
        public static final int METEOR_ZONE_RADIUS = 64;           // при 0 очков — только у метеорита
        public static final int MAX_MOBS_PER_CHUNK = 5;
        public static final int CAP_TIER_1 = 10;                   // 0–299 очков
        public static final int CAP_TIER_2 = 25;                   // 300–699
        public static final int CAP_TIER_3 = 45;                   // 700+ (1000 обнуляет Босс)

        public static final int[] THRESHOLDS = {0, 50, 100, 200, 300, 450, 550, 800, 900};
        public static final int[] TYPE_WEIGHTS = {40, 25, 12, 8, 5, 4, 3, 2, 1};

        // ---------- Очки и дропы ----------
        public static final double DROP_LUNGS_CHANCE = 0.15D;      // Заражённые лёгкие
        public static final double DROP_DNA1_CHANCE = 0.15D;       // ДНК №1 с заражённых
        public static final double DROP_DNA3_CHANCE = 0.15D;       // ДНК №3 с Исполина

        // Свой источник урона кислоты: очки за кислотные убийства
        public static final DamageSource ACID_SOURCE = (new DamageSource("fleshPlagueAcid") {
        }).setDamageBypassesArmor();

        // ---------- Засада роя ----------
        public static final int AMBUSH_DURATION = 30;              // 1.5 сек под плотью
        public static final double AMBUSH_SEEK_RADIUS = 50.0D;
        public static final double AMBUSH_MIN_DIST = 5.0D;
        public static final double AMBUSH_MAX_DIST = 10.0D;

        public static final String NBT_AI_READY = "fp_titan_ai";
        public static final String NBT_NEXT_HIT = "fp_next_hit";
        public static final String NBT_AMBUSH = "fp_ambush";
        public static final String NBT_AMBUSH_KX = "fp_ambush_kx";
        public static final String NBT_AMBUSH_KY = "fp_ambush_ky";
        public static final String NBT_AMBUSH_KZ = "fp_ambush_kz";
        public static final String NBT_AMBUSH_KILLER = "fp_ambush_killer";
        public static final int HIT_COOLDOWN = 60;

        private int spawnTimer = 0;
        private Random rand = new Random();

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof EntityAncientTitan) {
                    processTitan(world, (EntityAncientTitan) o);
                } else if (o instanceof EntityInfectedHuman) {
                    EntityInfectedHuman h = (EntityInfectedHuman) o;
                    if (!h.isDead && h.getEntityData().getInteger(NBT_AMBUSH) > 0) {
                        processAmbush(world, h);
                    }
                }
            }

            spawnTimer++;
            if (spawnTimer >= SPAWN_INTERVAL) {
                spawnTimer = 0;
                trySpawn(world, data);
            }
        }

        // Вспомогательное: стоит ли существо в кислоте (для распознавания кислотных смертей)
        private boolean isInAcid(World world, EntityLivingBase e) {
            int bx = MathHelper.floor_double(e.posX);
            int by = MathHelper.floor_double(e.posY);
            int bz = MathHelper.floor_double(e.posZ);
            return world.getBlock(bx, by, bz) == MainMod.blockAcid
                    || world.getBlock(bx, by + 1, bz) == MainMod.blockAcid;
        }

        // ---------- Древний Исполин ----------

        private void processTitan(World world, EntityAncientTitan titan) {
            if (titan.isDead) {
                return;
            }

            if (!titan.getEntityData().getBoolean(NBT_AI_READY)) {
                initTitanAI(titan);
                titan.getEntityData().setBoolean(NBT_AI_READY, true);
            }

            EntityLivingBase target = titan.getAttackTarget();
            if (target == null || target.isDead || target instanceof IFleshMob) {
                return;
            }

            long now = world.getTotalWorldTime();

            // Притягивание: стягивает наземных и летающих щупальцами каждые 10 тиков
            if (now % 10L == 0L) {
                List entities = world.loadedEntityList;
                for (int i = 0; i < entities.size(); i++) {
                    Object o = entities.get(i);
                    if (!(o instanceof EntityLivingBase)) {
                        continue;
                    }
                    EntityLivingBase e = (EntityLivingBase) o;
                    if (e instanceof IFleshMob || e.isDead) {
                        continue;
                    }
                    double d = titan.getDistanceToEntity(e);
                    if (d > TITAN_PULL_RADIUS || d < TITAN_MELEE_RANGE) {
                        continue;
                    }
                    double dx = titan.posX - e.posX;
                    double dz = titan.posZ - e.posZ;
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist < 0.1D) {
                        continue;
                    }
                    e.motionX += (dx / dist) * TITAN_PULL_STRENGTH;
                    e.motionZ += (dz / dist) * TITAN_PULL_STRENGTH;
                    // Летающих подтягивает и вверх, к морде
                    if (e.posY < titan.posY + 6.0D) {
                        e.motionY += 0.15D;
                    }
                }
                if (world.rand.nextDouble() < 0.3D) {
                    world.playSoundAtEntity(titan, "mob.wither.shoot", 1.0F, 1.8F); // свист щупалец
                }
            }

            // Удар 150 урона вплотную
            if (titan.getDistanceToEntity(target) < TITAN_MELEE_RANGE
                    && now >= titan.getEntityData().getLong(NBT_NEXT_HIT)) {
                target.attackEntityFrom(DamageSource.causeMobDamage(titan), TITAN_MELEE_DAMAGE);
                world.playSoundAtEntity(titan, "mob.wither.breakblock", 3.0F, 0.5F);
                titan.getEntityData().setLong(NBT_NEXT_HIT, now + HIT_COOLDOWN);
            }

            // Плевок кислотой: 3 блока кислоты вокруг цели (настоящий снаряд — в Шаге 11)
            if (now % TITAN_SPIT_INTERVAL == 0L) {
                world.playSoundAtEntity(titan, "mob.blaze.breath", 2.0F, 0.5F);
                for (int i = 0; i < TITAN_SPIT_BLOCKS; i++) {
                    int bx = MathHelper.floor_double(target.posX) + rand.nextInt(5) - 2;
                    int bz = MathHelper.floor_double(target.posZ) + rand.nextInt(5) - 2;
                    int by = MathHelper.floor_double(target.posY) + rand.nextInt(3);
                    if (by > 0 && by < 255 && world.isAirBlock(bx, by, bz)) {
                        world.setBlock(bx, by, bz, MainMod.blockAcid, 0, 3);
                    }
                }
            }

            // Басовый рёв титана и грохот шагов
            if (now % 300L == 0L) {
                world.playSoundAtEntity(titan, "mob.wither.idle", 4.0F, 0.4F);
            }
        }

        private void initTitanAI(EntityAncientTitan titan) {
            titan.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(TITAN_MAX_HEALTH);
            titan.setHealth((float) TITAN_MAX_HEALTH);
            titan.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(TITAN_SPEED);
            titan.stepHeight = 2.0F; // зверь 10–15 блоков — не должен застревать в рельефе

            titan.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(titan));
            titan.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(titan, EntityLivingBase.class, 1.0D, false));
            titan.tasks.addTask(6, new net.minecraft.entity.ai.EntityAIWander(titan, 0.4D));
            titan.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(titan, true));
            titan.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(titan, EntityLivingBase.class, 0, true));
        }

        // Уязвимость к взрывам: получаемый взрывной урон удваивается
        @SubscribeEvent
        public void onLivingHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
            if (!(event.entityLiving instanceof EntityAncientTitan)) {
                return;
            }
            if (event.source != null && event.source.isExplosion()) {
                event.ammount *= 2.0F;
            }
        }

        // ---------- Пороги спавна: только на плоти ----------

        private void trySpawn(World world, ModWorldData data) {
            int points = data.killPoints;

            InfectionData inf = InfectionData.get(world);
            if (inf.recentFleshBlocks.isEmpty()) {
                return;
            }

            int cap = points < 300 ? CAP_TIER_1 : (points < 700 ? CAP_TIER_2 : CAP_TIER_3);
            if (countModMobs(world) >= cap) {
                return;
            }

            long packed = inf.recentFleshBlocks.get(world.rand.nextInt(inf.recentFleshBlocks.size())).longValue();
            int[] coords = FleshLogicHandler.unpackCoords(packed);
            int x = coords[0];
            int y = coords[1];
            int z = coords[2];

            if (world.getBlock(x, y, z) != MainMod.blockFlesh) {
                return;
            }

            // При 0 очков — только возле упавшего метеорита (у него свой Желудочек)
            if (points <= 0 && !data.hasGastricNear(x, y, z, METEOR_ZONE_RADIUS)) {
                return;
            }

            // Лимит 5 модовых мобов на чанк
            if (countModMobsInChunk(world, x >> 4, z >> 4) >= MAX_MOBS_PER_CHUNK) {
                return;
            }

            // Выбор типа: только типы с порогом <= текущих очков, взвешенный розыгрыш
            int maxType = 0;
            for (int i = 0; i < THRESHOLDS.length; i++) {
                if (points >= THRESHOLDS[i]) {
                    maxType = i;
                }
            }
            int total = 0;
            for (int i = 0; i <= maxType; i++) {
                total += TYPE_WEIGHTS[i];
            }
            int roll = world.rand.nextInt(total);
            int type = 0;
            for (int i = 0; i <= maxType; i++) {
                roll -= TYPE_WEIGHTS[i];
                if (roll < 0) {
                    type = i;
                    break;
                }
            }

            // Бомбардиры (типы 3 и 6) спавнятся в воздухе над плотью
            boolean flyer = (type == 3 || type == 6);
            double sx = (double) x + 0.5D;
            double sz = (double) z + 0.5D;
            int spawnY;

            if (flyer) {
                spawnY = y + 4;
                if (spawnY > 250) {
                    return;
                }
                if (!world.isAirBlock(x, spawnY, z) || !world.isAirBlock(x, spawnY + 1, z)) {
                    return;
                }
            } else {
                spawnY = y + 1;
                if (!world.isAirBlock(x, spawnY, z) || !world.isAirBlock(x, spawnY + 1, z)) {
                    return;
                }
            }

            try {
                Entity spawn = null;
                switch (type) {
                    case 0:
                        spawn = new EntityParasiteBeetle(world, sx, (double) spawnY, sz);
                        break;
                    case 1:
                        spawn = new EntityInfectedHuman(world, sx, (double) spawnY, sz);
                        break;
                    case 2:
                        spawn = new EntityEnhancedInfected(world, sx, (double) spawnY, sz);
                        break;
                    case 3:
                        spawn = new EntitySmallBombardier(world, sx, (double) spawnY, sz);
                        break;
                    case 4:
                        spawn = new EntityHiveBuilder(world, sx, (double) spawnY, sz);
                        break;
                    case 5:
                        spawn = new EntityDevourer(world, sx, (double) spawnY, sz);
                        break;
                    case 6:
                        spawn = new EntityLargeBombardier(world, sx, (double) spawnY, sz);
                        break;
                    case 7:
                        spawn = new EntityColossus(world, sx, (double) spawnY, sz);
                        break;
                    case 8:
                        spawn = new EntityAncientTitan(world, sx, (double) spawnY, sz);
                        break;
                }
                if (spawn != null) {
                    world.spawnEntityInWorld(spawn);
                }
            } catch (Exception ignored) {
            }
        }

        private int countModMobs(World world) {
            int count = 0;
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i) instanceof IFleshMob) {
                    count++;
                }
            }
            return count;
        }

        private int countModMobsInChunk(World world, int chunkX, int chunkZ) {
            int count = 0;
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof IFleshMob) {
                    Entity e = (Entity) o;
                    if ((MathHelper.floor_double(e.posX) >> 4) == chunkX
                            && (MathHelper.floor_double(e.posZ) >> 4) == chunkZ) {
                        count++;
                    }
                }
            }
            return count;
        }

        // ---------- Смерти: очки, дропы, засада роя ----------

        @SubscribeEvent
        public void onLivingDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            World world = event.entityLiving.worldObj;
            EntityLivingBase victim = event.entityLiving;

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            // Смерть заражённого: дроп ДНК №1 + засада роя; своих очков не даёт
            if (victim instanceof EntityInfectedHuman || victim instanceof EntityEnhancedInfected) {
                if (victim instanceof EntityInfectedHuman && world.rand.nextDouble() < DROP_DNA1_CHANCE) {
                    victim.entityDropItem(new ItemStack(MainMod.itemDNAPiece1), 0.0F);
                }
                triggerAmbush(world, event.source, victim);
                return;
            }

            // Исполин: дроп ДНК №3 (~15%)
            if (victim instanceof EntityAncientTitan) {
                if (world.rand.nextDouble() < DROP_DNA3_CHANCE) {
                    victim.entityDropItem(new ItemStack(MainMod.itemDNAPiece3), 0.0F);
                }
                return;
            }

            if (victim instanceof IFleshMob) {
                return;
            }

            // Очки начисляются только если убил моб мода или кислота.
            // Кислотная смерть: либо наш источник, либо ванильный увядание, пока жертва стоит в кислоте
            Entity killer = event.source.getEntity();
            boolean byFleshMob = killer instanceof IFleshMob;
            boolean byAcid = event.source == ACID_SOURCE
                    || (event.source == DamageSource.wither && isInAcid(world, victim));
            if (!byFleshMob && !byAcid) {
                return;
            }

            int pts;
            if (victim instanceof EntityPlayer
                    || victim instanceof net.minecraft.entity.passive.EntityVillager) {
                pts = 10;
            } else if (victim instanceof net.minecraft.entity.passive.EntityAnimal
                    || victim instanceof net.minecraft.entity.passive.EntityWaterMob) {
                pts = 1;
            } else {
                pts = 2;
            }
            data.killPoints += pts;
            data.markDirty();

            // Дроп Заражённых лёгких 15%
            if (world.rand.nextDouble() < DROP_LUNGS_CHANCE) {
                victim.entityDropItem(new ItemStack(MainMod.itemInfectedLungs), 0.0F);
            }
        }

        // ---------- Засада роя ----------

        private void triggerAmbush(World world, DamageSource source, EntityLivingBase deadInfected) {
            // В ТЗ «до 5»: разыгрываем 2–5 нападающих
            int count = 2 + world.rand.nextInt(4);
            Entity killerEntity = source.getEntity();

            List candidates = new ArrayList();
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityInfectedHuman)) {
                    continue;
                }
                EntityInfectedHuman e = (EntityInfectedHuman) o;
                if (e == deadInfected || e.isDead) {
                    continue;
                }
                if (e.getEntityData().getInteger(NBT_AMBUSH) > 0) {
                    continue;
                }
                if (e.getDistanceToEntity(deadInfected) > AMBUSH_SEEK_RADIUS) {
                    continue;
                }
                // Стоит на плоти
                int bx = MathHelper.floor_double(e.posX);
                int by = MathHelper.floor_double(e.posY) - 1;
                int bz = MathHelper.floor_double(e.posZ);
                if (world.getBlock(bx, by, bz) != MainMod.blockFlesh) {
                    continue;
                }
                candidates.add(e);
            }

            for (int i = 0; i < count && !candidates.isEmpty(); i++) {
                EntityInfectedHuman e = (EntityInfectedHuman) candidates.remove(world.rand.nextInt(candidates.size()));
                e.getEntityData().setInteger(NBT_AMBUSH, AMBUSH_DURATION);
                e.getEntityData().setDouble(NBT_AMBUSH_KX, deadInfected.posX);
                e.getEntityData().setDouble(NBT_AMBUSH_KY, deadInfected.posY);
                e.getEntityData().setDouble(NBT_AMBUSH_KZ, deadInfected.posZ);
                if (killerEntity != null) {
                    e.getEntityData().setInteger(NBT_AMBUSH_KILLER, killerEntity.getEntityId());
                }
                e.setAttackTarget(null);
                world.playAuxSFX(2001, MathHelper.floor_double(e.posX),
                        MathHelper.floor_double(e.posY), MathHelper.floor_double(e.posZ),
                        Block.getIdFromBlock(MainMod.blockFlesh));
            }
        }

        private void processAmbush(World world, EntityInfectedHuman infected) {
            int timer = infected.getEntityData().getInteger(NBT_AMBUSH);
            timer--;
            infected.getEntityData().setInteger(NBT_AMBUSH, timer);

            // Проваливание под плоть с частицами разрыва блока
            infected.noClip = true;
            infected.posY -= 0.12D;
            if (timer % 5 == 0) {
                world.playAuxSFX(2001, MathHelper.floor_double(infected.posX),
                        MathHelper.floor_double(infected.posY), MathHelper.floor_double(infected.posZ),
                        Block.getIdFromBlock(MainMod.blockFlesh));
            }

            if (timer > 0) {
                return;
            }

            // Выныривание в 5–10 блоках от убийцы
            double kx = infected.getEntityData().getDouble(NBT_AMBUSH_KX);
            double ky = infected.getEntityData().getDouble(NBT_AMBUSH_KY);
            double kz = infected.getEntityData().getDouble(NBT_AMBUSH_KZ);

            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double dist = AMBUSH_MIN_DIST + world.rand.nextDouble() * (AMBUSH_MAX_DIST - AMBUSH_MIN_DIST);
            int ex = MathHelper.floor_double(kx + Math.cos(angle) * dist);
            int ez = MathHelper.floor_double(kz + Math.sin(angle) * dist);
            int kyBase = MathHelper.floor_double(ky);

            int surfaceY = -1;
            for (int dy = 8; dy >= -8; dy--) {
                int yy = kyBase + dy;
                if (yy < 1 || yy > 254) {
                    continue;
                }
                if (world.getBlock(ex, yy, ez) == MainMod.blockFlesh
                        && world.isAirBlock(ex, yy + 1, ez) && world.isAirBlock(ex, yy + 2, ez)) {
                    surfaceY = yy;
                    break;
                }
            }

            if (surfaceY > 0) {
                infected.setPosition((double) ex + 0.5D, (double) surfaceY + 1.0D, (double) ez + 0.5D);
            } else {
                int top = world.getTopSolidOrLiquidBlock(ex, ez);
                infected.setPosition((double) ex + 0.5D, (double) top + 1.0D, (double) ez + 0.5D);
            }

            infected.noClip = false;
            infected.motionY = 0.6D;
            world.playSoundEffect(infected.posX, infected.posY, infected.posZ, "mob.spider.say", 1.5F, 0.5F);
            world.playAuxSFX(2001, MathHelper.floor_double(infected.posX),
                    MathHelper.floor_double(infected.posY), MathHelper.floor_double(infected.posZ),
                    Block.getIdFromBlock(MainMod.blockFlesh));

            // После выныривания целятся на убийцу, если он ещё жив
            int killerId = infected.getEntityData().getInteger(NBT_AMBUSH_KILLER);
            if (killerId > 0) {
                Entity k = findEntityById(world, killerId);
                if (k instanceof EntityLivingBase) {
                    infected.setAttackTarget((EntityLivingBase) k);
                }
            }
        }

        private Entity findEntityById(World world, int entityId) {
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof Entity && ((Entity) o).getEntityId() == entityId) {
                    return (Entity) o;
                }
            }
            return null;
        }
    }

    // ================= КОРРЕКТИРУЮЩИЙ СЕРВИС =================
    // 1) Иммунитет IFleshMob к кислоте (Шаг 4) и укусам Пасти
    // 2) Жук превращает обычных мобов в Заражённых людей (Шаг 6)

    public static class PatchService {

        public static final String NBT_CONVERT = "fp_beetle_convert";

        @SubscribeEvent
        public void onLivingHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            World world = event.entityLiving.worldObj;
            EntityLivingBase victim = event.entityLiving;
            if (event.source == null) {
                return;
            }

            // 1) Иммунитет модовых существ к кислоте и Пасти
            if (victim instanceof IFleshMob) {
                boolean acid = event.source == SpawnManagerService.ACID_SOURCE
                        || (event.source == DamageSource.wither && isInAcid(world, victim));
                boolean mouth = event.source == DamageSource.cactus && isOnMouth(world, victim);
                if (acid || mouth) {
                    event.setCanceled(true);
                    return;
                }
            }

            // 2) Жук превращает обычных мобов в Заражённых людей:
            // первый же укус помечает жертву — в следующем тике она умрёт и сменится Заражённым
            if (event.source.getEntity() instanceof EntityParasiteBeetle
                    && !(victim instanceof EntityPlayer)
                    && !(victim instanceof IFleshMob)) {
                victim.getEntityData().setBoolean(NBT_CONVERT, true);
                event.ammount = 10000.0F;
            }
        }

        private boolean isInAcid(World world, EntityLivingBase e) {
            int bx = MathHelper.floor_double(e.posX);
            int by = MathHelper.floor_double(e.posY);
            int bz = MathHelper.floor_double(e.posZ);
            return world.getBlock(bx, by, bz) == MainMod.blockAcid
                    || world.getBlock(bx, by + 1, bz) == MainMod.blockAcid;
        }

        private boolean isOnMouth(World world, EntityLivingBase e) {
            int bx = MathHelper.floor_double(e.posX);
            int by = MathHelper.floor_double(e.posY) - 1;
            int bz = MathHelper.floor_double(e.posZ);
            return world.getBlock(bx, by, bz) == MainMod.blockMouth;
        }

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase e = (EntityLivingBase) o;
                if (e.isDead || !e.getEntityData().getBoolean(NBT_CONVERT)) {
                    continue;
                }

                e.getEntityData().setBoolean(NBT_CONVERT, false);
                world.playSoundAtEntity(e, "mob.spider.say", 1.2F, 0.4F); // хруст, кастомный звук — в Шаге 15

                e.setDead();
                EntityInfectedHuman human = new EntityInfectedHuman(world, e.posX, e.posY, e.posZ);
                world.spawnEntityInWorld(human);
            }
        }
    }

    // Регистрация: тики — на тиковую шину, смерти/урон — на игровую.
    // Заодно активируем обработчики смертей прошлых шагов (они были только на тиковой шине).
    @EventHandler
    public void initPhaseTen(FMLInitializationEvent event) {
        SpawnManagerService spawnService = new SpawnManagerService();
        FMLCommonHandler.instance().bus().register(spawnService);
        MinecraftForge.EVENT_BUS.register(spawnService);

        PatchService patchService = new PatchService();
        FMLCommonHandler.instance().bus().register(patchService);
        MinecraftForge.EVENT_BUS.register(patchService);

        MinecraftForge.EVENT_BUS.register(new PlayerInfectionHandler());
        MinecraftForge.EVENT_BUS.register(new GiantCombatService());
    }
    // ================= ШАГ 11: ГЛАВНЫЙ БОСС + МАЛЫЙ И БОЛЬШОЙ БОМБАРДИРЫ =================

    public static class BossService {

        // ---------- Главный Босс ----------
        public static final double BOSS_MAX_HEALTH = 1000.0D;
        public static final float BOSS_MELEE_DAMAGE = 150.0F;
        public static final double BOSS_MELEE_RANGE = 10.0D;
        public static final double BOSS_DAMAGE_MAX_RANGE = 40.0D;  // урон дальше 40 блоков игнорируется
        public static final int BOSS_ATTACK1_INTERVAL = 300;       // кислотный снаряд 5x5x15
        public static final int BOSS_ATTACK2_INTERVAL = 500;       // мини-метеорит 7x7
        public static final int BOSS_ATTACK1_RADIUS = 8;           // 5x5 по горизонтали, 15 по вертикали (с запасом краёв)
        public static final int BOSS_ATTACK2_SIZE = 7;             // 7x7 метеорит
        public static final int BOSS_FALL_TICKS = 60;              // 3 сек падения снаряда
        public static final int BOSS_BREAK_INTERVAL = 20;
        public static final double BOSS_BREAK_RADIUS = 6.0D;       // сносит блоки вокруг при движении
        public static final double BOSS_ESCORT_OFFSET_Y = 28.0D;   // свита на уровне головы
        public static final int BOSS_ESCORT_COUNT = 10;
        public static final int BOSS_SPAWN_CHECK = 100;
        public static final double BOSS_MIN_SPAWN_DIST = 30.0D;

        public static final String NBT_BOSS_AI = "fp_boss_ai";
        public static final String NBT_NEXT_HIT = "fp_next_hit";
        public static final String NBT_ATK1_TIMER = "fp_boss_a1";
        public static final String NBT_ATK2_TIMER = "fp_boss_a2";
        public static final String NBT_FALL1 = "fp_boss_f1";
        public static final String NBT_FALL2 = "fp_boss_f2";

        // DataWatcher Босса: 27 — тип атаки (0/1/2), 28 — тики телеграфа
        public static final int DW_ATTACK = 27;
        public static final int DW_TELEGRAPH = 28;

        // ---------- Бомбардиры ----------
        public static final double SMALL_MAX_HEALTH = 12.0D;
        public static final double SMALL_SPEED = 0.35D;
        public static final int SMALL_SPIT_INTERVAL = 80;          // плевок кислотой каждые 4 сек

        public static final double LARGE_MAX_HEALTH = 30.0D;
        public static final double LARGE_SPEED = 0.30D;
        public static final float LARGE_SPIT_POWER = 3.0F;         // как Крипер
        public static final int LARGE_SPIT_INTERVAL = 120;         // каждые 6 сек
        public static final float LARGE_BOMB_POWER = 20.0F;        // 5x ТНТ
        public static final int LARGE_BOMB_INTERVAL = 160;         // каждые 8 сек
        public static final double LARGE_BOMB_RANGE = 3.0D;        // «строго под ним»

        public static final double HOVER_HEIGHT = 6.0D;            // высота полёта над плотью

        public static final String NBT_FLY_AI = "fp_fly_ai";
        public static final String NBT_SPIT_TIMER = "fp_spit_timer";
        public static final String NBT_BOMB_TIMER = "fp_bomb_timer";

        public static final String NBT_BOSS_FALL_X = "fp_bfall_x";
        public static final String NBT_BOSS_FALL_Z = "fp_bfall_z";

        private int spawnCheckTimer = 0;

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }

            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (!data.meteorFallen) {
                return;
            }

            List entities = world.loadedEntityList;
            boolean bossAlive = false;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (o instanceof EntityFleshBlob) {
                    if (!((EntityFleshBlob) o).isDead) {
                        bossAlive = true;
                        processBoss(world, data, (EntityFleshBlob) o);
                    }
                } else if (o instanceof EntitySmallBombardier) {
                    processSmallBombardier(world, (EntitySmallBombardier) o);
                } else if (o instanceof EntityLargeBombardier) {
                    processLargeBombardier(world, (EntityLargeBombardier) o);
                }
            }

            // Спавн Босса: 1000+ очков и живого Босса нет
            spawnCheckTimer++;
            if (!bossAlive && spawnCheckTimer >= BOSS_SPAWN_CHECK) {
                spawnCheckTimer = 0;
                if (data.killPoints >= 1000) {
                    trySpawnBoss(world, data);
                }
            }
        }

        // ---------- Главный Босс ----------

        private void processBoss(World world, ModWorldData data, EntityFleshBlob boss) {
            if (!boss.getEntityData().getBoolean(NBT_BOSS_AI)) {
                initBossAI(boss);
                boss.getEntityData().setBoolean(NBT_BOSS_AI, true);
            }

            // Watchable-поля для рендера Шага 15
            net.minecraft.entity.DataWatcher dw = boss.getDataWatcher();
            if (!boss.getEntityData().getBoolean("fp_boss_dw")) {
                dw.addObject(DW_ATTACK, Integer.valueOf(0));
                dw.addObject(DW_TELEGRAPH, Integer.valueOf(0));
                boss.getEntityData().setBoolean("fp_boss_dw", true);
            }

            long now = world.getTotalWorldTime();

            // Ломает блоки вокруг себя при движении (кроме bedrock и блоков мода — зафиксировано)
            if (now % BOSS_BREAK_INTERVAL == 0L) {
                int cx = MathHelper.floor_double(boss.posX);
                int cy = MathHelper.floor_double(boss.posY);
                int cz = MathHelper.floor_double(boss.posZ);
                int r = (int) BOSS_BREAK_RADIUS;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -2; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            Block id = world.getBlock(cx + dx, cy + dy, cz + dz);
                            if (id == Blocks.air
                                    || id == Blocks.bedrock
                                    || id == MainMod.blockFlesh
                                    || id == MainMod.blockGastricWall
                                    || id == MainMod.blockAcid
                                    || id == MainMod.blockMouth
                                    || id == MainMod.blockHiveCore) {
                                continue;
                            }
                            if (dx * dx + dy * dy + dz * dz <= BOSS_BREAK_RADIUS * BOSS_BREAK_RADIUS) {
                                world.setBlockToAir(cx + dx, cy + dy, cz + dz);
                            }
                        }
                    }
                }
            }

            EntityLivingBase target = boss.getAttackTarget();
            if (target == null || target.isDead || target instanceof IFleshMob) {
                return;
            }

            // Ближний бой 150
            if (boss.getDistanceToEntity(target) < BOSS_MELEE_RANGE
                    && now >= boss.getEntityData().getLong(NBT_NEXT_HIT)) {
                target.attackEntityFrom(DamageSource.causeMobDamage(boss), BOSS_MELEE_DAMAGE);
                world.playSoundAtEntity(boss, "mob.enderdragon.growl", 4.0F, 0.4F);
                boss.getEntityData().setLong(NBT_NEXT_HIT, now + 40L);
            }

            // Атака 1: телеграф, затем падение гигантского кислотного снаряда на цель
            long a1 = boss.getEntityData().getLong(NBT_ATK1_TIMER) + 1L;
            if (a1 >= BOSS_ATTACK1_INTERVAL) {
                a1 = 0L;
                boss.getEntityData().setInteger(NBT_FALL1, BOSS_FALL_TICKS);
                boss.getEntityData().setInteger(NBT_BOSS_FALL_X, MathHelper.floor_double(target.posX));
                boss.getEntityData().setInteger(NBT_BOSS_FALL_Z, MathHelper.floor_double(target.posZ));
                world.playSoundAtEntity(boss, "mob.enderdragon.growl", 6.0F, 0.3F); // глобальный рёв
                dw.updateObject(DW_ATTACK, Integer.valueOf(1));
                dw.updateObject(DW_TELEGRAPH, Integer.valueOf(BOSS_FALL_TICKS));
            }
            boss.getEntityData().setLong(NBT_ATK1_TIMER, a1);

            int f1 = boss.getEntityData().getInteger(NBT_FALL1);
            if (f1 > 0) {
                f1--;
                boss.getEntityData().setInteger(NBT_FALL1, f1);
                dw.updateObject(DW_TELEGRAPH, Integer.valueOf(f1));
                if (f1 == 0) {
                    landGiantAcid(world, boss.getEntityData().getInteger(NBT_BOSS_FALL_X),
                            boss.getEntityData().getInteger(NBT_BOSS_FALL_Z));
                    dw.updateObject(DW_ATTACK, Integer.valueOf(0));
                }
            }

            // Атака 2: телеграф, затем мясной мини-метеорит 7x7
            long a2 = boss.getEntityData().getLong(NBT_ATK2_TIMER) + 1L;
            if (a2 >= BOSS_ATTACK2_INTERVAL) {
                a2 = 0L;
                boss.getEntityData().setInteger(NBT_FALL2, BOSS_FALL_TICKS);
                boss.getEntityData().setInteger(NBT_BOSS_FALL_X, MathHelper.floor_double(target.posX));
                boss.getEntityData().setInteger(NBT_BOSS_FALL_Z, MathHelper.floor_double(target.posZ));
                world.playSoundAtEntity(boss, "mob.enderdragon.growl", 6.0F, 0.5F);
                dw.updateObject(DW_ATTACK, Integer.valueOf(2));
                dw.updateObject(DW_TELEGRAPH, Integer.valueOf(BOSS_FALL_TICKS));
            }
            boss.getEntityData().setLong(NBT_ATK2_TIMER, a2);

            int f2 = boss.getEntityData().getInteger(NBT_FALL2);
            if (f2 > 0) {
                f2--;
                boss.getEntityData().setInteger(NBT_FALL2, f2);
                if (f2 == 0) {
                    StructureGenerator.buildBossMiniMeteor(world,
                            boss.getEntityData().getInteger(NBT_BOSS_FALL_X),
                            boss.getEntityData().getInteger(NBT_BOSS_FALL_Z));
                    dw.updateObject(DW_ATTACK, Integer.valueOf(0));
                }
            }

            // Многоголосый гул
            if (now % 400L == 0L) {
                world.playSoundAtEntity(boss, "mob.enderdragon.growl", 5.0F, 0.6F);
            }
        }

        // Атака 1: ваншот в области + слой кислоты 16x16x1 (5x5 столб урона по вертикали до 15)
        private void landGiantAcid(World world, int cx, int cz) {
            int top = world.getTopSolidOrLiquidBlock(cx, cz);
            world.createExplosion(null, (double) cx + 0.5D, (double) top + 1.0D, (double) cz + 0.5D, 3.0F, true);

            // Слой кислоты 16x16x1
            for (int dx = -8; dx <= 7; dx++) {
                for (int dz = -8; dz <= 7; dz++) {
                    int yy = top + 1;
                    if (yy > 0 && yy < 255 && world.isAirBlock(cx + dx, yy, cz + dz)) {
                        world.setBlock(cx + dx, yy, cz + dz, MainMod.blockAcid, 0, 3);
                    }
                }
            }

            // Урон в столбе 5x5 высотой 15: ваншот
            List entities = world.loadedEntityList;
            for (int i = 0; i < entities.size(); i++) {
                Object o = entities.get(i);
                if (!(o instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase e = (EntityLivingBase) o;
                if (e instanceof IFleshMob || e.isDead) {
                    continue;
                }
                int ex = MathHelper.floor_double(e.posX);
                int ey = MathHelper.floor_double(e.posY);
                int ez = MathHelper.floor_double(e.posZ);
                if (Math.abs(ex - cx) <= 2 && Math.abs(ez - cz) <= 2
                        && ey >= top - 15 && ey <= top + 3) {
                    e.attackEntityFrom(SpawnManagerService.ACID_SOURCE, 1000.0F);
                }
            }
        }

        private void initBossAI(EntityFleshBlob boss) {
            boss.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(BOSS_MAX_HEALTH);
            boss.setHealth((float) BOSS_MAX_HEALTH);
            boss.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(0.10D);
            boss.stepHeight = 2.5F;

            boss.tasks.addTask(1, new net.minecraft.entity.ai.EntityAISwimming(boss));
            boss.tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackOnCollide(boss, EntityLivingBase.class, 1.0D, false));
            boss.targetTasks.addTask(1, new net.minecraft.entity.ai.EntityAIHurtByTarget(boss, true));
            boss.targetTasks.addTask(2, new net.minecraft.entity.ai.EntityAINearestAttackableTarget(boss, EntityPlayer.class, 0, true));
        }

        // Урон дальше 40 блоков игнорируется (компенсация мультисоставности до retrofit)
        @SubscribeEvent
        public void onLivingHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
            if (!(event.entityLiving instanceof EntityFleshBlob)) {
                return;
            }
            EntityFleshBlob boss = (EntityFleshBlob) event.entityLiving;
            Entity attacker = event.source == null ? null : event.source.getEntity();
            if (attacker != null && boss.getDistanceToEntity(attacker) > BOSS_DAMAGE_MAX_RANGE) {
                event.setCanceled(true);
            }
        }

        private void trySpawnBoss(World world, ModWorldData data) {
            // Цель: ближайший игрок
            List players = world.playerEntities;
            if (players.isEmpty()) {
                return;
            }
            EntityPlayer player = (EntityPlayer) players.get(world.rand.nextInt(players.size()));

            InfectionData inf = InfectionData.get(world);
            if (inf.recentFleshBlocks.isEmpty()) {
                return;
            }

            // Ищем ровную границу плоти, ближайшую к игроку
            double bestDist = Double.MAX_VALUE;
            int bx = 0, by = 0, bz = 0;
            boolean found = false;

            for (int i = 0; i < inf.recentFleshBlocks.size(); i++) {
                long packed = ((Long) inf.recentFleshBlocks.get(i)).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                int x = coords[0];
                int y = coords[1];
                int z = coords[2];

                if (world.getBlock(x, y, z) != MainMod.blockFlesh) {
                    continue;
                }
                // Граница плоти: хотя бы один сосед — не плоть
                boolean border = false;
                int[] nx = {x + 1, x - 1, z + 1, z - 1};
                if (world.getBlock(x + 1, y, z) != MainMod.blockFlesh
                        || world.getBlock(x - 1, y, z) != MainMod.blockFlesh
                        || world.getBlock(x, y, z + 1) != MainMod.blockFlesh
                        || world.getBlock(x, y, z - 1) != MainMod.blockFlesh) {
                    border = true;
                }
                if (!border) {
                    continue;
                }
                // Ровная суша: 5x5 воздуха над блоком
                boolean flat = true;
                for (int dx = -2; dx <= 2 && flat; dx++) {
                    for (int dz = -2; dz <= 2 && flat; dz++) {
                        if (!world.isAirBlock(x + dx, y + 1, z + dz)
                                || !world.isAirBlock(x + dx, y + 2, z + dz)) {
                            flat = false;
                        }
                    }
                }
                if (!flat) {
                    continue;
                }

                double dist = player.getDistanceSq((double) x + 0.5D, (double) y, (double) z + 0.5D);
                if (dist < bestDist && dist >= BOSS_MIN_SPAWN_DIST * BOSS_MIN_SPAWN_DIST) {
                    bestDist = dist;
                    bx = x;
                    by = y;
                    bz = z;
                    found = true;
                }
            }

            if (!found) {
                return;
            }

            // Спавн Босса
            EntityFleshBlob boss = new EntityFleshBlob(world,
                    (double) bx + 0.5D, (double) by + 1.0D, (double) bz + 0.5D);
            world.spawnEntityInWorld(boss);
            world.playSoundAtEntity(boss, "mob.enderdragon.growl", 10.0F, 0.3F);

            // Свита: 10 больших бомбардиров на уровне головы
            for (int i = 0; i < BOSS_ESCORT_COUNT; i++) {
                double angle = world.rand.nextDouble() * Math.PI * 2.0D;
                double dist = 10.0D + world.rand.nextDouble() * 10.0D;
                EntityLargeBombardier escort = new EntityLargeBombardier(world,
                        (double) bx + 0.5D + Math.cos(angle) * dist,
                        (double) by + 1.0D + BOSS_ESCORT_OFFSET_Y,
                        (double) bz + 0.5D + Math.sin(angle) * dist);
                world.spawnEntityInWorld(escort);
            }

            // Очки обнуляются, цикл запускается заново
            data.killPoints = 0;
            data.markDirty();
        }

        // ---------- Малый бомбардир: плевок кислотой (бомбы не сбрасывает) ----------

        private void processSmallBombardier(World world, EntitySmallBombardier fly) {
            if (fly.isDead) {
                return;
            }

            if (!fly.getEntityData().getBoolean(NBT_FLY_AI)) {
                initFlyerAI(fly, SMALL_MAX_HEALTH, SMALL_SPEED);
                fly.getEntityData().setBoolean(NBT_FLY_AI, true);
            }

            processFlyerMovement(world, fly);

            EntityLivingBase target = fly.getAttackTarget();
            if (target == null || target.isDead || target instanceof IFleshMob) {
                return;
            }

            long timer = fly.getEntityData().getLong(NBT_SPIT_TIMER) + 1L;
            if (timer >= SMALL_SPIT_INTERVAL) {
                timer = 0L;
                // Плевок: блок кислоты рядом с целью
                int tx = MathHelper.floor_double(target.posX) + world.rand.nextInt(3) - 1;
                int tz = MathHelper.floor_double(target.posZ) + world.rand.nextInt(3) - 1;
                int ty = MathHelper.floor_double(target.posY);
                if (world.isAirBlock(tx, ty, tz)) {
                    world.setBlock(tx, ty, tz, MainMod.blockAcid, 0, 3);
                }
                world.playSoundAtEntity(fly, "mob.blaze.breath", 1.0F, 1.5F); // шипящий плевок
            }
            fly.getEntityData().setLong(NBT_SPIT_TIMER, timer);
        }

        // ---------- Большой бомбардир: плевок 3.0F + бомбы 20.0F строго под ним ----------

        private void processLargeBombardier(World world, EntityLargeBombardier fly) {
            if (fly.isDead) {
                return;
            }

            if (!fly.getEntityData().getBoolean(NBT_FLY_AI)) {
                initFlyerAI(fly, LARGE_MAX_HEALTH, LARGE_SPEED);
                fly.getEntityData().setBoolean(NBT_FLY_AI, true);
            }

            processFlyerMovement(world, fly);

            EntityLivingBase target = fly.getAttackTarget();
            if (target == null || target.isDead || target instanceof IFleshMob) {
                return;
            }

            long now = world.getTotalWorldTime();

            // Плевок: взрыв 3.0F + 1 блок кислоты
            long spit = fly.getEntityData().getLong(NBT_SPIT_TIMER) + 1L;
            if (spit >= LARGE_SPIT_INTERVAL) {
                spit = 0L;
                world.createExplosion(null, target.posX, target.posY, target.posZ, LARGE_SPIT_POWER, false);
                int tx = MathHelper.floor_double(target.posX);
                int ty = MathHelper.floor_double(target.posY);
                int tz = MathHelper.floor_double(target.posZ);
                if (world.isAirBlock(tx, ty, tz)) {
                    world.setBlock(tx, ty, tz, MainMod.blockAcid, 0, 3);
                }
                world.playSoundAtEntity(fly, "mob.blaze.breath", 1.5F, 1.2F);
            }
            fly.getEntityData().setLong(NBT_SPIT_TIMER, spit);

            // Бомба: только если игрок строго под ним (в пределах 3 блоков по горизонтали)
            long bomb = fly.getEntityData().getLong(NBT_BOMB_TIMER) + 1L;
            if (bomb >= LARGE_BOMB_INTERVAL) {
                bomb = 0L;
                double dx = Math.abs(target.posX - fly.posX);
                double dz = Math.abs(target.posZ - fly.posZ);
                if (dx <= LARGE_BOMB_RANGE && dz <= LARGE_BOMB_RANGE && target.posY < fly.posY) {
                    world.createExplosion(null, target.posX, target.posY, target.posZ, LARGE_BOMB_POWER, true);
                    int tx = MathHelper.floor_double(target.posX);
                    int ty = MathHelper.floor_double(target.posY);
                    int tz = MathHelper.floor_double(target.posZ);
                    if (world.isAirBlock(tx, ty, tz)) {
                        world.setBlock(tx, ty, tz, MainMod.blockAcid, 0, 3);
                    }
                    world.playSoundEffect(fly.posX, fly.posY, fly.posZ, "random.fuse", 3.0F, 0.5F); // свист бомбы
                }
            }
            fly.getEntityData().setLong(NBT_BOMB_TIMER, bomb);
        }

        // Полёт: держим высоту над плотью, подлетаем к цели
        private void processFlyerMovement(World world, EntityFleshBaseFlying fly) {
            fly.motionY = 0.0D;
            double groundY = (double) world.getHeightValue(
                    MathHelper.floor_double(fly.posX), MathHelper.floor_double(fly.posZ));
            double want = groundY + HOVER_HEIGHT;
            if (fly.posY < want - 1.0D) {
                fly.motionY = 0.08D;
            } else if (fly.posY > want + 1.0D) {
                fly.motionY = -0.08D;
            }

            EntityLivingBase target = fly.getAttackTarget();
            if (target != null && !target.isDead) {
                double dx = target.posX - fly.posX;
                double dz = target.posZ - fly.posZ;
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 8.0D) {
                    fly.motionX = (dx / dist) * 0.3D;
                    fly.motionZ = (dz / dist) * 0.3D;
                } else {
                    // Кружим вокруг цели
                    fly.motionX = -dz / dist * 0.2D;
                    fly.motionZ = dx / dist * 0.2D;
                }
            }

            // Жужжание
            if (world.getTotalWorldTime() % 100L == 0L) {
                world.playSoundAtEntity(fly, "mob.bat.loop", 0.8F, 0.4F); // низкое жужжание
            }
        }

        private void initFlyerAI(EntityFleshBaseFlying fly, double maxHealth, double speed) {
            fly.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.maxHealth).setBaseValue(maxHealth);
            fly.setHealth((float) maxHealth);
            fly.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed).setBaseValue(speed);

            // Летающие не EntityCreature: ручной поиск цели добавим после зелёной сборки
        }

        // ---------- Смерти: гарантированный дроп снаряда с Большого, Мутировавшие лёгкие с Босса (15%) ----------
        @SubscribeEvent
        public void onLivingDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            World world = event.entityLiving.worldObj;

            if (event.entityLiving instanceof EntityLargeBombardier) {
                // Гарантированно 1 неуязвимый слизистый снаряд
                event.entityLiving.entityDropItem(new ItemStack(MainMod.itemAcidSlimeAmmo), 0.0F);
                return;
            }

            if (event.entityLiving instanceof EntityFleshBlob) {
                // Зафиксировано: шанс 15% на Мутировавшие лёгкие Босса
                if (world.rand.nextDouble() < 0.15D) {
                    event.entityLiving.entityDropItem(new ItemStack(MainMod.itemMutatedLungs), 0.0F);
                }
                world.playSoundAtEntity(event.entityLiving, "mob.enderdragon.end", 10.0F, 0.5F);
            }
        }
    }

    // Регистрация: тики Босса и бомбардиров — тиковая шина; урон и смерти — игровая
    @EventHandler
    public void initPhaseEleven(FMLInitializationEvent event) {
        BossService bossService = new BossService();
        FMLCommonHandler.instance().bus().register(bossService);
        MinecraftForge.EVENT_BUS.register(bossService);
    }
    // ================= ШАГ 12: ОРУЖИЕ И ЭКИПИРОВКА =================

    public static class WeaponService {

        public static final int JETPACK_MAX_DURABILITY = 100;      // 5 сек полёта
        public static final int MUTATED_MAX_DURABILITY = 400;      // 4x дольше
        public static final double JETPACK_THRUST = 0.09D;
        public static final double JETPACK_MAX_UP = 0.3D;
        public static final int REPAIR_INTERVAL = 5;               // восстановление на земле

        public static final int CANNON_COOLDOWN = 20;
        public static final float CANNON_EXPLOSION = 3.0F;
        public static final int ADVANCED_SHOTS = 3;

        public static final int EMITTER_COOLDOWN = 100;
        public static final double EMITTER_RANGE = 64.0D;
        public static final float EMITTER_DAMAGE = 10.0F;

        public static final String NBT_CANNON_CD = "fp_cannon_cd";
        public static final String NBT_EMITTER_CD = "fp_emitter_cd";

        // Отдельный сетевой канал джетпака (не конфликтует с каналом Шага 1)
        public static SimpleNetworkWrapper flyChannel;
        private static int flyPacketId = 0;

        // ---------- Прочность жетпака: счётчик в NBT вещи ----------

        private static int getMaxCharge(ItemStack chest) {
            return chest.getItem() == MainMod.itemMutatedLungs
                    ? MUTATED_MAX_DURABILITY : JETPACK_MAX_DURABILITY;
        }

        private static int getCharge(ItemStack chest) {
            if (chest.stackTagCompound == null) {
                return 0;
            }
            return chest.stackTagCompound.getInteger("fp_jet_charge");
        }

        private static void setCharge(ItemStack chest, int value) {
            if (chest.stackTagCompound == null) {
                chest.stackTagCompound = new NBTTagCompound();
            }
            chest.stackTagCompound.setInteger("fp_jet_charge", value);
        }


        // ---------- Снаряд слизистой пушки ----------

        public static class EntitySlimeBallProjectile extends net.minecraft.entity.projectile.EntityThrowable {

            public EntitySlimeBallProjectile(World world) {
                super(world);
            }

            public EntitySlimeBallProjectile(World world, EntityLivingBase thrower) {
                super(world, thrower);
            }

            protected float getGravityVelocity() {
                return 0.03F;
            }

            protected void onImpact(net.minecraft.util.MovingObjectPosition hit) {
                if (!worldObj.isRemote) {
                    worldObj.createExplosion(this, posX, posY, posZ, CANNON_EXPLOSION, true);
                    int bx = MathHelper.floor_double(posX);
                    int by = MathHelper.floor_double(posY);
                    int bz = MathHelper.floor_double(posZ);
                    if (by > 0 && by < 255 && worldObj.isAirBlock(bx, by, bz)) {
                        worldObj.setBlock(bx, by, bz, MainMod.blockAcid, 0, 3);
                    }
                    setDead();
                }
            }
        }

        // ---------- Неуязвимый выпавший слизистый снаряд ----------

        public static class EntityInvulnerableSlimeItem extends EntityItem {

            public EntityInvulnerableSlimeItem(World world) {
                super(world);
                this.isImmuneToFire = true;
            }

            public EntityInvulnerableSlimeItem(World world, double x, double y, double z, ItemStack stack) {
                super(world, x, y, z, stack);
                this.isImmuneToFire = true;
            }

            // Не горит, не взрывается, не сгорает в кислоте/лаве
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                return false;
            }

            public boolean isEntityInvulnerable() {
                return true;
            }
        }

        // ---------- Пакет: клиент -> сервер «пробел зажат» ----------

        public static class PacketJumpHeld implements IMessage {

            public PacketJumpHeld() {
            }

            public void fromBytes(io.netty.buffer.ByteBuf buf) {
            }

            public void toBytes(io.netty.buffer.ByteBuf buf) {
            }
        }

        public static class PacketJumpHeldHandler implements IMessageHandler<PacketJumpHeld, IMessage> {

            public IMessage onMessage(PacketJumpHeld message, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().playerEntity;
                if (player == null || player.isDead) {
                    return null;
                }

                ItemStack chest = player.getCurrentArmor(2);
                if (chest == null) {
                    return null;
                }

                boolean isInfected = chest.getItem() == MainMod.itemInfectedLungs;
                boolean isMutated = chest.getItem() == MainMod.itemMutatedLungs;
                if (!isInfected && !isMutated) {
                    return null;
                }

                // Без allowFlying! Только движение и обнуление дистанции падения
                if (!player.onGround) {
                    player.fallDistance = 0.0F;
                    // Расход прочности на сервере — единственный источник истины
                    if (getCharge(chest) < getMaxCharge(chest)) {
                        setCharge(chest, getCharge(chest) + 1);
                    }
                }
                return null;
            }
        }

        // ---------- Клиентский ввод джетпака (только клиент: регистрация под проверкой стороны) ----------

        public static class JetpackInputHandler {

            @SubscribeEvent
            public void onClientTick(TickEvent.ClientTickEvent event) {
                if (event.phase != TickEvent.Phase.END) {
                    return;
                }
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                if (mc.thePlayer == null || mc.theWorld == null) {
                    return;
                }
                EntityPlayer player = mc.thePlayer;
                if (player.onGround || player.capabilities.isCreativeMode && player.capabilities.isFlying) {
                    return;
                }

                ItemStack chest = player.getCurrentArmor(2);
                if (chest == null
                        || (chest.getItem() != MainMod.itemInfectedLungs && chest.getItem() != MainMod.itemMutatedLungs)) {
                    return;
                }
                if (getCharge(chest) >= getMaxCharge(chest)) {
                    return;
                }

                // Пробел зажат и мы в воздухе: тянемся вверх и гасим урон от падения
                if (org.lwjgl.input.Keyboard.isKeyDown(mc.gameSettings.keyBindJump.getKeyCode())) {
                    player.motionY = Math.min(player.motionY + JETPACK_THRUST, JETPACK_MAX_UP);
                    player.fallDistance = 0.0F;
                    flyChannel.sendToServer(new PacketJumpHeld());
                }
            }
        }

        // ---------- Тики: восстановление прочности, частицы облаков ----------

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0) {
                return;
            }

            List players = world.playerEntities;
            for (int i = 0; i < players.size(); i++) {
                EntityPlayer player = (EntityPlayer) players.get(i);

                ItemStack chest = player.getCurrentArmor(2);
                boolean isInfected = chest != null && chest.getItem() == MainMod.itemInfectedLungs;
                boolean isMutated = chest != null && chest.getItem() == MainMod.itemMutatedLungs;
                if (!isInfected && !isMutated) {
                    continue;
                }

                // Восстановление прочности на земле
                if (player.onGround && world.getTotalWorldTime() % REPAIR_INTERVAL == 0L
                        && getCharge(chest) > 0) {
                    setCharge(chest, getCharge(chest) - 1);
                }

                // Частицы облаков при полёте
                if (!player.onGround && world.getTotalWorldTime() % 5L == 0L
                        && getCharge(chest) < getMaxCharge(chest)) {
                    for (int p = 0; p < 2; p++) {
                        world.spawnParticle("cloud",
                                player.posX + (world.rand.nextDouble() - 0.5D) * 0.6D,
                                player.posY - 0.8D,
                                player.posZ + (world.rand.nextDouble() - 0.5D) * 0.6D,
                                0.0D, -0.05D, 0.0D);
                    }
                }
            }
        }

        // ---------- Подмена выпавших слизистых снарядов на неуязвимые ----------

        @SubscribeEvent
        public void onEntityJoinWorld(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
            if (event.world.isRemote) {
                return;
            }
            if (!(event.entity instanceof EntityItem)
                    || (event.entity instanceof EntityInvulnerableSlimeItem)) {
                return;
            }
            EntityItem itemEntity = (EntityItem) event.entity;
            ItemStack stack = itemEntity.getEntityItem();
            if (stack == null || stack.getItem() != MainMod.itemAcidSlimeAmmo) {
                return;
            }

            event.entity.setDead();
            EntityInvulnerableSlimeItem safe = new EntityInvulnerableSlimeItem(
                    event.world, itemEntity.posX, itemEntity.posY, itemEntity.posZ, stack.copy());
            safe.motionX = itemEntity.motionX;
            safe.motionY = itemEntity.motionY;
            safe.motionZ = itemEntity.motionZ;
            safe.delayBeforeCanPickup = itemEntity.delayBeforeCanPickup;
            event.world.spawnEntityInWorld(safe);
        }

        // ---------- Вспомогательное: кулдаун в данных игрока ----------

        private boolean checkCooldown(EntityPlayer player, String key, int cooldownTicks, World world) {
            long now = world.getTotalWorldTime();
            if (now < player.getEntityData().getLong(key)) {
                return false;
            }
            player.getEntityData().setLong(key, now + cooldownTicks);
            return true;
        }

        private int countAmmo(EntityPlayer player) {
            return player.inventory.clearInventory(MainMod.itemAcidSlimeAmmo, -1) >= 0
                    ? player.inventory.getSizeInventory() >= 0 ? countAmmoInternal(player) : 0
                    : 0;
        }

        private int countAmmoInternal(EntityPlayer player) {
            int count = 0;
            for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
                ItemStack s = player.inventory.getStackInSlot(i);
                if (s != null && s.getItem() == MainMod.itemAcidSlimeAmmo) {
                    count += s.stackSize;
                }
            }
            return count;
        }

        private void consumeAmmo(EntityPlayer player) {
            for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
                ItemStack s = player.inventory.getStackInSlot(i);
                if (s != null && s.getItem() == MainMod.itemAcidSlimeAmmo) {
                    s.stackSize--;
                    if (s.stackSize <= 0) {
                        player.inventory.setInventorySlotContents(i, null);
                    }
                    return;
                }
            }
        }

        // ---------- Слизистая пушка и Улучшенная пушка ----------

        public ItemStack onSlimeCannonRightClick(ItemStack stack, World world, EntityPlayer player, boolean advanced) {
            if (world.isRemote) {
                return stack;
            }
            if (!checkCooldown(player, NBT_CANNON_CD, CANNON_COOLDOWN, world)) {
                return stack;
            }
            if (countAmmoInternal(player) < 1) {
                return stack;
            }

            consumeAmmo(player);
            int shots = advanced ? ADVANCED_SHOTS : 1;
            for (int i = 0; i < shots; i++) {
                EntitySlimeBallProjectile ball = new EntitySlimeBallProjectile(world, player);
                // Разлёт при залпе: обычная — по прицелу, улучшенная — с веером
                ball.setThrowableHeading(player.getLookVec().xCoord,
                        player.getLookVec().yCoord + (advanced ? (i - 1) * 0.05D : 0.0D),
                        player.getLookVec().zCoord, 1.5F, advanced ? 4.0F : 1.0F);
                world.spawnEntityInWorld(ball);
            }
            world.playSoundAtEntity(player, "random.bow", 1.0F, 0.7F);
            return stack;
        }

        // ---------- Излучатель Колосса: фиолетовый луч маяка ----------

        public void fireColossusEmitter(World world, EntityPlayer player) {
            if (world.isRemote) {
                return;
            }
            if (!checkCooldown(player, NBT_EMITTER_CD, EMITTER_COOLDOWN, world)) {
                return;
            }

            net.minecraft.util.Vec3 origin = net.minecraft.util.Vec3.createVectorHelper(
                    player.posX, player.posY + player.getEyeHeight(), player.posZ);
            net.minecraft.util.Vec3 direction = player.getLookVec();

            // Доводим луч до первого твёрдого блока
            net.minecraft.util.MovingObjectPosition blockHit = world.rayTraceBlocks(origin, origin.addVector(
                    direction.xCoord * EMITTER_RANGE, direction.yCoord * EMITTER_RANGE, direction.zCoord * EMITTER_RANGE));
            double length = EMITTER_RANGE;
            if (blockHit != null) {
                length = origin.distanceTo(net.minecraft.util.Vec3.createVectorHelper(
                        blockHit.blockX, blockHit.blockY, blockHit.blockZ));
            }

            // Урон и частицы вдоль луча
            java.util.Set hitIds = new java.util.HashSet();
            for (double t = 1.0D; t < length; t += 0.5D) {
                double px = origin.xCoord + direction.xCoord * t;
                double py = origin.yCoord + direction.yCoord * t;
                double pz = origin.zCoord + direction.zCoord * t;

                if (t % 2.0D == 0.0D) {
                    world.spawnParticle("portal", px, py, pz,
                            (world.rand.nextDouble() - 0.5D) * 0.1D,
                            (world.rand.nextDouble() - 0.5D) * 0.1D,
                            (world.rand.nextDouble() - 0.5D) * 0.1D);
                }

                List entities = world.getEntitiesWithinAABB(EntityLivingBase.class,
                        net.minecraft.util.AxisAlignedBB.getBoundingBox(px - 1.2D, py - 1.2D, pz - 1.2D,
                                px + 1.2D, py + 1.2D, pz + 1.2D));
                for (int i = 0; i < entities.size(); i++) {
                    EntityLivingBase e = (EntityLivingBase) entities.get(i);
                    if (e instanceof IFleshMob || e.isDead || e == player || hitIds.contains(Integer.valueOf(e.getEntityId()))) {
                        continue;
                    }
                    hitIds.add(Integer.valueOf(e.getEntityId()));
                    e.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(player), EMITTER_DAMAGE);
                    e.addPotionEffect(new PotionEffect(Potion.wither.id, 100, 1)); // Иссушение II
                }
            }
            world.playSoundAtEntity(player, "mob.wither.shoot", 2.0F, 0.6F);
        }
    }

    // Регистрация: снаряд и неуязвимый предмет, пакет, шины, рецепты
    @EventHandler
    public void initPhaseTwelve(FMLInitializationEvent event) {
        WeaponService service = new WeaponService();

        EntityRegistry.registerModEntity(WeaponService.EntitySlimeBallProjectile.class, "slimeBallProj", 100, this, 64, 10, true);
        EntityRegistry.registerModEntity(WeaponService.EntityInvulnerableSlimeItem.class, "invSlimeItem", 101, this, 64, 20, true);

        WeaponService.flyChannel = cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.newSimpleChannel("fleshplague_fly");
        WeaponService.flyChannel.registerMessage(WeaponService.PacketJumpHeldHandler.class,
                WeaponService.PacketJumpHeld.class, 0, cpw.mods.fml.relauncher.Side.SERVER);

        FMLCommonHandler.instance().bus().register(service);
        MinecraftForge.EVENT_BUS.register(service);

        // Клиентский ввод перенесён в ClientProxy.init() (защита выделенного сервера)

        // ----- Рецепты -----

        // Слизистая пушка: железо, пасть, плоть, лёгкие, желудочная стенка, снаряд
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.itemSlimeCannon),
                "imi", "flw", "iai",
                'i', net.minecraft.init.Items.iron_ingot,
                'm', new ItemStack(MainMod.blockMouth),
                'f', new ItemStack(MainMod.blockFlesh),
                'l', MainMod.itemInfectedLungs,
                'w', new ItemStack(MainMod.blockGastricWall),
                'a', MainMod.itemAcidSlimeAmmo));

        // Улучшенная пушка: обсидиан + Мутировавшие лёгкие Босса
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.itemSlimeCannonUpgraded),
                "omo", "flw", "oao",
                'o', Blocks.obsidian,
                'm', new ItemStack(MainMod.blockMouth),
                'f', new ItemStack(MainMod.blockFlesh),
                'l', MainMod.itemMutatedLungs,
                'w', new ItemStack(MainMod.blockGastricWall),
                'a', MainMod.itemAcidSlimeAmmo));

        // Патроны (бесформенный): слизистый снаряд + сгусток магмы + блок плоти = 2 снаряда
        GameRegistry.addShapelessRecipe(new ItemStack(MainMod.itemAcidSlimeAmmo, 2),
                MainMod.itemAcidSlimeAmmo,
                net.minecraft.init.Items.magma_cream,
                new ItemStack(MainMod.blockFlesh));

        // Излучатель Колосса: ядро + прочие материалы (зафиксировано: обсидиан, железо, пасть, плоть, стенка)
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.itemColossusEmitter),
                "oco", "imi", "fwf",
                'o', Blocks.obsidian,
                'c', MainMod.itemColossusCore,
                'i', net.minecraft.init.Items.iron_ingot,
                'm', new ItemStack(MainMod.blockMouth),
                'f', new ItemStack(MainMod.blockFlesh),
                'w', new ItemStack(MainMod.blockGastricWall)));
    }
    // ================= ШАГ 13: АНТИДОТ — ОТКАТ КОЛЬЦОМ =================

    public static class AntidoteService {

        public static final double ROLLBACK_SPEED = 0.35D;     // 7 блоков/сек = 0.35 блока за тик
        public static final int ROLLBACK_LIMIT_PER_TICK = 256; // защита от фризов
        public static final double FINISH_MARGIN = 2.0D;       // финальный запас зоны

        // Публичный флаг: в финальном перевыпуске Шаг 4 проверяет его и приостанавливает
        // распространение плоти, пока идёт откат
        public static boolean rollbackActive = false;

        // Ключи болезни игрока из Шага 5: если хранилась под другим именем — заменим одной строкой
        private static final String[] CURE_KEYS = {
                "fp_infection_stage", "fp_infection_timer", "fp_infected", "fp_infection"
        };

        private double rollbackCx;
        private double rollbackCy;
        private double rollbackCz;
        private double currentRadius;
        private double maxRadius;
        private long soundTimer = 0L;

        // ---------- Применение: ПКМ по блоку плоти ----------

        @SubscribeEvent
        public void onPlayerInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
            if (event.world == null || event.world.isRemote) {
                return;
            }
            if (event.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                return;
            }
            ItemStack held = event.entityPlayer.getCurrentEquippedItem();
            if (held == null || held.getItem() != MainMod.itemAntidote) {
                return;
            }
            if (event.world.getBlock(event.x, event.y, event.z) != MainMod.blockFlesh) {
                return;
            }
            if (rollbackActive) {
                return; // откат уже идёт — шприцы не тратим
            }

            event.setCanceled(true);
            startRollback(event.world, event.entityPlayer, event.x, event.y, event.z);

            // Расходуется при одном применении
            held.stackSize--;
            if (held.stackSize <= 0) {
                event.entityPlayer.inventory.setInventorySlotContents(
                        event.entityPlayer.inventory.currentItem, null);
            }
        }

        private void startRollback(World world, EntityPlayer player, int x, int y, int z) {
            ModWorldData data = ModWorldData.get(world);
            InfectionData inf = InfectionData.get(world);

            // Центр кольца — точка клика
            rollbackCx = x + 0.5D;
            rollbackCy = y + 0.5D;
            rollbackCz = z + 0.5D;

            // Радиус зоны: максимум расстояний от центра до всех известных заражённых блоков
            double best = 0.0D;
            boolean any = false;

            java.util.Iterator mapEntries = data.originalBlocks.entrySet().iterator();
            while (mapEntries.hasNext()) {
                java.util.Map.Entry entry = (java.util.Map.Entry) mapEntries.next();
                long packed = ((Long) entry.getKey()).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                best = Math.max(best, distToCenter(coords[0], coords[1], coords[2]));
                any = true;
            }

            for (int i = 0; i < inf.recentFleshBlocks.size(); i++) {
                long packed = ((Long) inf.recentFleshBlocks.get(i)).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                best = Math.max(best, distToCenter(coords[0], coords[1], coords[2]));
                any = true;
            }

            // Антидот лечит и болезнь игрока (Шаг 5) в любом случае
            curePlayerInfection(player);

            if (!any) {
                world.playSoundAtEntity(player, "random.fizz", 1.0F, 1.4F);
                return;
            }

            rollbackActive = true;
            currentRadius = best + 1.0D;
            maxRadius = best + 1.0D;
            soundTimer = 0L;

            world.playSoundEffect(rollbackCx, rollbackCy, rollbackCz, "mob.endermen.portal", 2.0F, 0.7F);
            world.playSoundEffect(rollbackCx, rollbackCy, rollbackCz, "random.fizz", 2.0F, 0.6F);
        }

        private double distToCenter(int x, int y, int z) {
            double dx = (x + 0.5D) - rollbackCx;
            double dy = (y + 0.5D) - rollbackCy;
            double dz = (z + 0.5D) - rollbackCz;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        // ---------- Порционный откат по тикам ----------

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0 || !rollbackActive) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            InfectionData inf = InfectionData.get(world);

            int restored = 0;

            // Внешняя оболочка: восстанавливаем всё, что дальше текущего радиуса
            java.util.Iterator mapEntries = data.originalBlocks.entrySet().iterator();
            while (mapEntries.hasNext() && restored < ROLLBACK_LIMIT_PER_TICK) {
                java.util.Map.Entry entry = (java.util.Map.Entry) mapEntries.next();
                long packed = ((Long) entry.getKey()).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                if (distToCenter(coords[0], coords[1], coords[2]) >= currentRadius) {
                    restoreOrClear(world, entry.getValue(), coords[0], coords[1], coords[2]);
                    mapEntries.remove();
                    restored++;
                    if (restored % 24 == 0) {
                        world.spawnParticle("largesmoke", coords[0] + 0.5D, coords[1] + 1.2D, coords[2] + 0.5D,
                                0.0D, 0.05D, 0.0D);
                    }
                }
            }

            // Радиус уменьшается только когда оболочка кольца вычищена целиком
            if (restored < ROLLBACK_LIMIT_PER_TICK) {
                currentRadius -= ROLLBACK_SPEED;
            }

            soundTimer++;
            if (soundTimer % 20L == 0L) {
                world.playSoundEffect(rollbackCx, rollbackCy, rollbackCz, "random.fizz", 1.2F, 0.9F);
            }

            if (currentRadius <= 0.0D) {
                finishRollback(world, data, inf);
            }
        }

        // Восстановление исходного блока; запись с исходным «воздухом» — на воздух
        private void restoreOrClear(World world, Object originalValue, int x, int y, int z) {
            int id = 0;
            int meta = 0;
            if (originalValue instanceof int[]) {
                int[] orig = (int[]) originalValue;
                if (orig.length >= 2) {
                    id = orig[0];
                    meta = orig[1];
                }
            }
            if (id > 0) {
                world.setBlock(x, y, z, Block.getBlockById(id), meta, 3);
            } else {
                world.setBlockToAir(x, y, z);
            }
        }

        private void finishRollback(World world, ModWorldData data, InfectionData inf) {
            // Финальный проход: всё, что осталось внутри зоны (в т.ч. заразившееся во время отката)
            java.util.Iterator mapEntries = data.originalBlocks.entrySet().iterator();
            while (mapEntries.hasNext()) {
                java.util.Map.Entry entry = (java.util.Map.Entry) mapEntries.next();
                long packed = ((Long) entry.getKey()).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                if (distToCenter(coords[0], coords[1], coords[2]) <= maxRadius + FINISH_MARGIN) {
                    restoreOrClear(world, entry.getValue(), coords[0], coords[1], coords[2]);
                    mapEntries.remove();
                }
            }

            // Остатки плоти без записи в карте (построенные поверх воздуха — метеорит, Улей)
            java.util.Iterator recent = inf.recentFleshBlocks.iterator();
            while (recent.hasNext()) {
                long packed = ((Long) recent.next()).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                if (distToCenter(coords[0], coords[1], coords[2]) <= maxRadius + FINISH_MARGIN) {
                    Block id = world.getBlock(coords[0], coords[1], coords[2]);
                    if (id == MainMod.blockFlesh || id == MainMod.blockGastricWall) {
                        world.setBlockToAir(coords[0], coords[1], coords[2]);
                    }
                    recent.remove();
                }
            }

            // Желудочки внутри зоны больше не существуют
            removeGastricsWithin(world, data);

            // Зона излечена навсегда: заражение там больше не стартует (проверка — Шаги 2/4)
            data.markCuredZone((int) rollbackCx, (int) rollbackCy, (int) rollbackCz, (int) (maxRadius + FINISH_MARGIN));
            data.markDirty();

            rollbackActive = false;
            currentRadius = 0.0D;

            world.playSoundEffect(rollbackCx, rollbackCy, rollbackCz, "random.levelup", 1.5F, 0.5F);
        }

        private void removeGastricsWithin(World world, ModWorldData data) {
            java.util.Iterator it = data.gastricCenters.iterator();
            while (it.hasNext()) {
                net.minecraft.util.ChunkCoordinates c = (net.minecraft.util.ChunkCoordinates) it.next();
                double dx = (c.posX + 0.5D) - rollbackCx;
                double dy = (c.posY + 0.5D) - rollbackCy;
                double dz = (c.posZ + 0.5D) - rollbackCz;
                if (dx * dx + dy * dy + dz * dz
                        <= (maxRadius + FINISH_MARGIN) * (maxRadius + FINISH_MARGIN)) {
                    it.remove();
                }
            }
        }

        // ---------- Лечение болезни игрока из Шага 5 ----------

        public void curePlayerInfection(EntityPlayer player) {
            NBTTagCompound tags = player.getEntityData();
            for (int i = 0; i < CURE_KEYS.length; i++) {
                if (tags.hasKey(CURE_KEYS[i])) {
                    tags.removeTag(CURE_KEYS[i]);
                }
            }
            player.removePotionEffect(Potion.wither.id);
            player.removePotionEffect(Potion.confusion.id);
            player.removePotionEffect(Potion.poison.id);
            player.removePotionEffect(Potion.hunger.id);
        }
    }

    // Регистрация: тики — на тиковую шину, клики — на игровую; рецепт Антидота
    @EventHandler
    public void initPhaseThirteen(FMLInitializationEvent event) {
        AntidoteService service = new AntidoteService();
        FMLCommonHandler.instance().bus().register(service);
        MinecraftForge.EVENT_BUS.register(service);

        // Антидот: форменный крафт 3x3 — 3 ДНК (по одному каждого вида) + 1 железо + 4 стекла
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.itemAntidote),
                "gag",
                "bci",
                "g g",
                'g', net.minecraft.init.Blocks.glass,
                'a', MainMod.itemDNAPiece1,
                'b', MainMod.itemDNAPiece2,
                'c', MainMod.itemDNAPiece3,
                'i', net.minecraft.init.Items.iron_ingot));
    }
    // ================= ШАГ 14: СПАВНЕРЫ + ЗАЩИТНЫЙ БЛОК И ДВЕРЬ =================

    // Блок Заражённого спавнера (создаётся здесь, регистрируется ниже)
    public static Block blockInfectedSpawner = new SpawnerService.BlockInfectedSpawner();

    public static class SpawnerService {

        // ---------- Блок Заражённого спавнера ----------

        public static class BlockInfectedSpawner extends net.minecraft.block.BlockContainer {

            public BlockInfectedSpawner() {
                super(net.minecraft.block.material.Material.rock);
                this.setHardness(5.0F);
            }

            public net.minecraft.tileentity.TileEntity createNewTileEntity(World world, int meta) {
                return new TileEntityInfectedSpawner();
            }

            // Рендерим как обычный блок, а не через TESR (визуал доработаем в Шаге 15)
            public boolean isOpaqueCube() {
                return true;
            }

            public boolean renderAsNormalBlock() {
                return true;
            }

            public int getRenderType() {
                return 0;
            }
        }
    }

    // ---------- Рабочий TileEntity: наследник TileEntityMobSpawner, ядро — MobSpawnerBaseLogic ----------

    public static class TileEntityInfectedSpawner extends net.minecraft.tileentity.TileEntityMobSpawner {
        // Вся механика спавна (задержки, радиус, NBT моба) — в MobSpawnerBaseLogic из ванилы,
        // updateEntity() базового класса продолжает работать.
        // Имя моба задаётся через getSpawnerBaseLogic().setEntityName(mobId).
    }

    // ---------- Сервис: отключение ванильных спавнеров, превращение, дверь ----------

    public static class SpawnerEventHandler {

        // В Forge 1.7.10 у CheckSpawn/SpecialSpawn НЕТ поля spawner (оно появилось в новых версиях Forge),
// поэтому наш и ванильный спавнер ищем через тайлы вокруг координат спавна.
// Ванильный спавнер выбрасывает моба не дальше 4 блоков от себя — радиус 4 достаточен.
private static boolean isSpawnerNear(World world, int x, int y, int z, boolean needInfected) {
    for (int dx = -4; dx <= 4; dx++) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                TileEntity tile = world.getTileEntity(x + dx, y + dy, z + dz);
                if (tile == null) {
                    continue;
                }
                if (needInfected) {
                    if (tile instanceof TileEntityInfectedSpawner) {
                        return true;
                    }
                } else if (tile instanceof TileEntityMobSpawner) {
                    return true;
                }
            }
        }
    }
    return false;
}

// Отключение ванильных спавнеров: спавн рядом с ванильным спавнером запрещён,
// КРОМЕ нашего Заражённого (иначе он заглох бы вместе с ними)
@SubscribeEvent
public void onCheckSpawn(net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn event) {
    if (event.entityLiving instanceof IFleshMob) {
        return; // своих мобов никогда не блокируем
    }
    int sx = MathHelper.floor_double(event.x);
    int sy = MathHelper.floor_double(event.y);
    int sz = MathHelper.floor_double(event.z);
    if (isSpawnerNear(event.world, sx, sy, sz, true)) {
        return; // наш рабочий спавнер — разрешено
    }
    if (isSpawnerNear(event.world, sx, sy, sz, false)) {
        event.setResult(cpw.mods.fml.common.eventhandler.Event.Result.DENY); // ванильные спавнеры — DENY
    }
}

// Пометка мобов, заспавненных спавнером: очки за них НЕ начисляются («кроме заспавненных из спавнеров»).
@SubscribeEvent
public void onSpecialSpawn(net.minecraftforge.event.entity.living.LivingSpawnEvent.SpecialSpawn event) {
    if (event.entityLiving == null || event.entityLiving instanceof IFleshMob) {
        return;
    }
    int sx = MathHelper.floor_double(event.x);
    int sy = MathHelper.floor_double(event.y);
    int sz = MathHelper.floor_double(event.z);
    if (isSpawnerNear(event.world, sx, sy, sz, false)) {
        event.entityLiving.getEntityData().setBoolean("fp_spawner_spawn", true);
    }
}

        @SubscribeEvent
        public void onPlayerInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
            if (event.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                return;
            }

            Block id = event.world.getBlock(event.x, event.y, event.z);

            // ---------- Превращение ванильного спавнера в Заражённый ----------
            if (id == Blocks.mob_spawner) {
                ItemStack held = event.entityPlayer.getCurrentEquippedItem();
                if (held == null || held.getItem() != net.minecraft.item.Item.getItemFromBlock(MainMod.blockFlesh)) {
                    return;
                }

                event.setCanceled(true);
                if (event.world.isRemote) {
                    return; // отмена ставится и на клиенте, чтобы не «летал» призрачный блок
                }

                // Перенос NBT моба (EntityId) из ванильного спавнера
                String mobId = "";
                net.minecraft.tileentity.TileEntity oldTile =
                        event.world.getTileEntity(event.x, event.y, event.z);
                if (oldTile instanceof net.minecraft.tileentity.TileEntityMobSpawner) {
                    NBTTagCompound tag = new NBTTagCompound();
                    oldTile.writeToNBT(tag);
                    mobId = tag.getString("EntityId");
                }

                // Тратим 1 блок плоти
                held.stackSize--;
                if (held.stackSize <= 0) {
                    event.entityPlayer.inventory.setInventorySlotContents(
                            event.entityPlayer.inventory.currentItem, null);
                }

                // Заменяем блок; наш TileEntity сам подхватит имя моба
                event.world.setBlock(event.x, event.y, event.z, MainMod.blockInfectedSpawner, 0, 3);
                TileEntityInfectedSpawner tile = (TileEntityInfectedSpawner)
                        event.world.getTileEntity(event.x, event.y, event.z);
                if (tile != null && mobId.length() > 0) {
                    tile.getSpawnerBaseLogic().setEntityName(mobId);
                }

                event.world.playSoundEffect(event.x + 0.5D, event.y + 0.5D, event.z + 0.5D,
                        "mob.irongolem.throw", 1.0F, 0.6F);
                event.world.spawnParticle("largesmoke",
                        event.x + 0.5D, event.y + 1.0D, event.z + 0.5D, 0.0D, 0.1D, 0.0D);
                return;
            }

            // ---------- Открытие Защитной двери по ПКМ ----------
            if (id == MainMod.blockProtectiveDoor) {
                event.setCanceled(true); // чтобы не сработал ванильный обработчик двери дважды
                if (event.world.isRemote) {
                    return;
                }

                int meta = event.world.getBlockMetadata(event.x, event.y, event.z);
                int lowerY = event.y;
                if ((meta & 8) != 0) {
                    lowerY = event.y - 1; // клик по верхней половине — переключаем нижнюю
                }
                int lowerMeta = event.world.getBlockMetadata(event.x, lowerY, event.z);
                int newMeta = lowerMeta ^ 4; // флаг «открыто»

                event.world.setBlockMetadataWithNotify(event.x, lowerY, event.z, newMeta, 3);
                event.world.playSoundEffect(event.x + 0.5D, event.y + 0.5D, event.z + 0.5D,
                        (newMeta & 4) != 0 ? "random.door_open" : "random.door_close", 1.0F, 1.0F);
            }
        }
    }

    // Регистрация блока, TileEntity, сервиса и всех рецептов этого шага
    @EventHandler
    public void initPhaseFourteen(FMLInitializationEvent event) {
        GameRegistry.registerBlock(blockInfectedSpawner, "infectedSpawner");
        GameRegistry.registerTileEntity(TileEntityInfectedSpawner.class, "fleshplague_infected_spawner");

        SpawnerEventHandler service = new SpawnerEventHandler();
        FMLCommonHandler.instance().bus().register(service);
        MinecraftForge.EVENT_BUS.register(service);

        // Защитная дверь: форменный крафт 3x3 — 8 защитных блоков по периметру + железная дверь в центре
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.blockProtectiveDoor),
                "PPP",
                "PDP",
                "PPP",
                'P', new ItemStack(MainMod.blockProtective),
                'D', net.minecraft.init.Items.iron_door));

        // Защитный блок: рецепт в ТЗ НЕ ЗАДАН — зафиксировано: 8 обсидиана + железный слиток. Поменяю по команде.
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MainMod.blockProtective),
                "OOO",
                "OIO",
                "OOO",
                'O', Blocks.obsidian,
                'I', net.minecraft.init.Items.iron_ingot));

        // Заражённый спавнер: железные прутья, обсидиан, блок плоти (состав из ТЗ; количество зафиксировано по 1)
        GameRegistry.addShapelessRecipe(new ItemStack(blockInfectedSpawner),
                new ItemStack(Blocks.iron_bars),
                new ItemStack(Blocks.obsidian),
                new ItemStack(MainMod.blockFlesh));
    }
    // ================= ШАГ 15: КЛИЕНТ (МОДЕЛИ, РЕНДЕРЫ, ЛУЧИ) + ФИНАЛЬНЫЙ ПАТЧ =================

    public static class ClientRenderService {

        // ---------- Текстуры существ (файлы .png кладёшь по этим путям) ----------
        public static final net.minecraft.util.ResourceLocation TEX_BEETLE =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/beetle.png");
        public static final net.minecraft.util.ResourceLocation TEX_INFECTED =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/infected_human.png");
        public static final net.minecraft.util.ResourceLocation TEX_ENHANCED =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/enhanced_infected.png");
        public static final net.minecraft.util.ResourceLocation TEX_SMALL_BOMB =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/small_bombardier.png");
        public static final net.minecraft.util.ResourceLocation TEX_LARGE_BOMB =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/large_bombardier.png");
        public static final net.minecraft.util.ResourceLocation TEX_BUILDER =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/hive_builder.png");
        public static final net.minecraft.util.ResourceLocation TEX_QUEEN =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/hive_queen.png");
        public static final net.minecraft.util.ResourceLocation TEX_DEVOURER =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/devourer.png");
        public static final net.minecraft.util.ResourceLocation TEX_COLOSSUS =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/colossus.png");
        public static final net.minecraft.util.ResourceLocation TEX_TITAN =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/ancient_titan.png");
        public static final net.minecraft.util.ResourceLocation TEX_BLOB =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/flesh_blob.png");
        public static final net.minecraft.util.ResourceLocation TEX_SLIME_BALL =
                new net.minecraft.util.ResourceLocation("fleshplague", "textures/entity/slime_ball.png");

        // ---------- Универсальный рендер моба: модель + своя текстура ----------
        @SideOnly(Side.CLIENT)
        public static class RenderFleshMob extends net.minecraft.client.renderer.entity.RenderLiving {

            private final net.minecraft.util.ResourceLocation texture;

            public RenderFleshMob(net.minecraft.client.model.ModelBase model, float shadow,
                                  net.minecraft.util.ResourceLocation texture) {
                super(model, shadow);
                this.texture = texture;
            }

            protected net.minecraft.util.ResourceLocation getEntityTexture(net.minecraft.entity.Entity entity) {
                return texture;
            }
        }

        // ---------- Рендер слизистого снаряда: пульсирующий зелёный куб ----------

        @SideOnly(Side.CLIENT)
        public static class RenderSlimeBall extends net.minecraft.client.renderer.entity.Render {

            public void doRender(net.minecraft.entity.Entity entity, double x, double y, double z,
                                 float entityYaw, float partialTicks) {
                GL11.glPushMatrix();
                GL11.glTranslated(x, y, z);
                this.bindEntityTexture(entity);
                GL11.glRotatef(45.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                float s = 0.4F;
                net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
                t.startDrawingQuads();
                // задняя и передняя
                t.addVertexWithUV(-s, -s, -s, 0.0D, 0.0D); t.addVertexWithUV(s, -s, -s, 1.0D, 0.0D);
                t.addVertexWithUV(s, s, -s, 1.0D, 1.0D);   t.addVertexWithUV(-s, s, -s, 0.0D, 1.0D);
                t.addVertexWithUV(-s, -s, s, 0.0D, 0.0D);  t.addVertexWithUV(-s, s, s, 0.0D, 1.0D);
                t.addVertexWithUV(s, s, s, 1.0D, 1.0D);    t.addVertexWithUV(s, -s, s, 1.0D, 0.0D);
                // низ и верх
                t.addVertexWithUV(-s, -s, s, 0.0D, 0.0D);  t.addVertexWithUV(s, -s, s, 1.0D, 0.0D);
                t.addVertexWithUV(s, -s, -s, 1.0D, 1.0D);  t.addVertexWithUV(-s, -s, -s, 0.0D, 1.0D);
                t.addVertexWithUV(-s, s, -s, 0.0D, 0.0D);  t.addVertexWithUV(s, s, -s, 1.0D, 0.0D);
                t.addVertexWithUV(s, s, s, 1.0D, 1.0D);    t.addVertexWithUV(-s, s, s, 0.0D, 1.0D);
                // левая и правая
                t.addVertexWithUV(-s, -s, s, 0.0D, 0.0D);  t.addVertexWithUV(-s, s, s, 0.0D, 1.0D);
                t.addVertexWithUV(-s, s, -s, 1.0D, 1.0D);  t.addVertexWithUV(-s, -s, -s, 1.0D, 0.0D);
                t.addVertexWithUV(s, -s, -s, 0.0D, 0.0D);  t.addVertexWithUV(s, -s, s, 1.0D, 0.0D);
                t.addVertexWithUV(s, s, s, 1.0D, 1.0D);    t.addVertexWithUV(s, s, -s, 0.0D, 1.0D);
                t.draw();
                GL11.glPopMatrix();
            }

            protected net.minecraft.util.ResourceLocation getEntityTexture(net.minecraft.entity.Entity entity) {
                return TEX_SLIME_BALL;
            }
        }

        // ---------- Лучи Колосса: поверх блоков, частицы Эндермена вокруг корпуса ----------

        @SideOnly(Side.CLIENT)
        public static class ColossusBeamRenderer {

            @SubscribeEvent
            public void onRenderWorldLast(net.minecraftforge.client.event.RenderWorldLastEvent event) {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                if (mc.theWorld == null || mc.thePlayer == null) {
                    return;
                }
                net.minecraft.util.Timer timer = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
                        net.minecraft.client.Minecraft.class, mc, "timer", "field_71428_T");
                float partial = timer.renderPartialTicks;
                float ox = (float) (mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * partial);
                float oy = (float) (mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * partial);
                float oz = (float) (mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * partial);

                GL11.glPushMatrix();
                GL11.glTranslated(-ox, -oy, -oz);

                GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GL11.glDepthMask(false); // луч виден сквозь блоки

                java.util.List entities = mc.theWorld.loadedEntityList;
                for (int i = 0; i < entities.size(); i++) {
                    Object o = entities.get(i);
                    if (!(o instanceof EntityColossus)) {
                        continue;
                    }
                    EntityColossus colossus = (EntityColossus) o;

                    int beamLeft;
                    try {
                        beamLeft = colossus.getDataWatcher().getWatchableObjectInt(GiantCombatService.DW_BEAM);
                    } catch (Exception e) {
                        continue; // поля ещё не синхронизировались
                    }
                    if (beamLeft <= 0) {
                        continue;
                    }

                    float alpha = 0.35F + 0.35F * net.minecraft.util.MathHelper.sin(
                            (float) mc.theWorld.getTotalWorldTime() * 0.3F);

                    double hx = colossus.posX;
                    double hy = colossus.posY + colossus.height;
                    double hz = colossus.posZ;

                    for (int j = 0; j < entities.size(); j++) {
                        Object t = entities.get(j);
                        if (!(t instanceof net.minecraft.entity.EntityLivingBase)) {
                            continue;
                        }
                        net.minecraft.entity.EntityLivingBase target = (net.minecraft.entity.EntityLivingBase) t;
                        if (target instanceof IFleshMob || target.isDead) {
                            continue;
                        }
                        if (colossus.getDistanceToEntity(target) > GiantCombatService.COLOSSUS_BEAM_RADIUS) {
                            continue;
                        }

                        GL11.glLineWidth(8.0F);
                        GL11.glBegin(GL11.GL_LINES);
                        GL11.glColor4f(0.6F, 0.2F, 1.0F, alpha);
                        GL11.glVertex3d(hx, hy, hz);
                        GL11.glColor4f(0.85F, 0.5F, 1.0F, alpha * 0.7F);
                        GL11.glVertex3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
                        GL11.glEnd();
                    }
                }

                // Восстанавливаем состояние GL
                GL11.glDepthMask(true);
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glPopAttrib();
                GL11.glPopMatrix();
            }

            // Частицы Эндермена вокруг корпуса Колосса (без призрачной тени)
            @SubscribeEvent
            public void onClientTick(TickEvent.ClientTickEvent event) {
                if (event.phase != TickEvent.Phase.END) {
                    return;
                }
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                if (mc.theWorld == null) {
                    return;
                }
                java.util.List entities = mc.theWorld.loadedEntityList;
                for (int i = 0; i < entities.size(); i++) {
                    Object o = entities.get(i);
                    if (!(o instanceof EntityColossus)) {
                        continue;
                    }
                    EntityColossus colossus = (EntityColossus) o;
                    for (int p = 0; p < 2; p++) {
                        mc.theWorld.spawnParticle("portal",
                                colossus.posX + (mc.theWorld.rand.nextDouble() - 0.5D) * 12.0D,
                                colossus.posY + 6.0D + mc.theWorld.rand.nextDouble() * 8.0D,
                                colossus.posZ + (mc.theWorld.rand.nextDouble() - 0.5D) * 12.0D,
                                0.0D, 0.05D, 0.0D);
                    }
                }
            }
        }

        // ---------- МОДЕЛИ: все 11 существ ----------

        @SideOnly(Side.CLIENT)
        public static class ModelParasiteBeetle extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer body, head, antennaL, antennaR;
            net.minecraft.client.model.ModelRenderer[] legs = new net.minecraft.client.model.ModelRenderer[4];

            public ModelParasiteBeetle() {
                textureWidth = 64;
                textureHeight = 32;
                body = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                body.addBox(-3.0F, -3.0F, -4.0F, 6, 6, 8);
                body.setRotationPoint(0.0F, 20.0F, 0.0F);
                head = new net.minecraft.client.model.ModelRenderer(this, 28, 0);
                head.addBox(-2.0F, -2.0F, -3.0F, 4, 4, 3);
                head.setRotationPoint(0.0F, 20.0F, -4.0F);
                legs[0] = leg(-3.5F, 22.0F, -2.0F);
                legs[1] = leg(2.5F, 22.0F, -2.0F);
                legs[2] = leg(-3.5F, 22.0F, 2.0F);
                legs[3] = leg(2.5F, 22.0F, 2.0F);
                antennaL = new net.minecraft.client.model.ModelRenderer(this, 40, 0);
                antennaL.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4);
                antennaL.setRotationPoint(1.0F, 19.0F, -6.5F);
                antennaL.rotateAngleZ = 0.4F;
                antennaR = new net.minecraft.client.model.ModelRenderer(this, 40, 6);
                antennaR.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4);
                antennaR.setRotationPoint(-1.0F, 19.0F, -6.5F);
                antennaR.rotateAngleZ = -0.4F;
            }

            private net.minecraft.client.model.ModelRenderer leg(float x, float y, float z) {
                net.minecraft.client.model.ModelRenderer leg = new net.minecraft.client.model.ModelRenderer(this, 28, 8);
                leg.addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2);
                leg.setRotationPoint(x, y, z);
                return leg;
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 8.0F;
                legs[0].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.9F * amount;
                legs[1].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.9F * amount;
                legs[2].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.9F * amount;
                legs[3].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.9F * amount;
                // «Стружка»-усики завиваются, перед прыжком тело приседает
                antennaL.rotateAngleX = 0.4F + net.minecraft.util.MathHelper.sin(age * 0.3F) * 0.25F;
                antennaR.rotateAngleX = 0.4F + net.minecraft.util.MathHelper.sin(age * 0.3F + 1.0F) * 0.25F;
                body.rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.15F) * 0.12F;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                body.render(f5);
                head.render(f5);
                for (int i = 0; i < legs.length; i++) {
                    legs[i].render(f5);
                }
                antennaL.render(f5);
                antennaR.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelInfectedHuman extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer head, body, armL, armR, legL, legR;
            net.minecraft.client.model.ModelRenderer[] tentacles = new net.minecraft.client.model.ModelRenderer[3];

            public ModelInfectedHuman() {
                textureWidth = 64;
                textureHeight = 32;
                head = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                head.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8);
                head.setRotationPoint(0.0F, 0.0F, 0.0F);
                body = new net.minecraft.client.model.ModelRenderer(this, 16, 16);
                body.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4);
                body.setRotationPoint(0.0F, 0.0F, 0.0F);
                armL = new net.minecraft.client.model.ModelRenderer(this, 40, 16);
                armL.addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4);
                armL.setRotationPoint(5.0F, 2.0F, 0.0F);
                armR = new net.minecraft.client.model.ModelRenderer(this, 40, 16);
                armR.addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4);
                armR.setRotationPoint(-5.0F, 2.0F, 0.0F);
                legL = new net.minecraft.client.model.ModelRenderer(this, 0, 16);
                legL.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
                legL.setRotationPoint(2.0F, 12.0F, 0.0F);
                legR = new net.minecraft.client.model.ModelRenderer(this, 0, 16);
                legR.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
                legR.setRotationPoint(-2.0F, 12.0F, 0.0F);
                // Тёмно-чёрные щупальца торчат из разорванной груди
                for (int i = 0; i < 3; i++) {
                    tentacles[i] = new net.minecraft.client.model.ModelRenderer(this, 56, 0);
                    tentacles[i].addBox(-0.5F, 0.0F, -0.5F, 1, 7, 1);
                    tentacles[i].setRotationPoint(-2.0F + i * 2.0F, 3.0F, -3.0F);
                }
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 8.0F;
                // Голова и верх туловища откинуты назад
                head.rotateAngleX = -0.7F + headPitch * 0.01745329F * 0.3F;
                body.rotateAngleX = -0.15F;
                // Руки безвольно болтаются
                armL.rotateAngleX = 0.1F + net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.4F * amount;
                armR.rotateAngleX = 0.1F + net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.4F * amount;
                armL.rotateAngleZ = 0.15F;
                armR.rotateAngleZ = -0.15F;
                legL.rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.9F * amount;
                legR.rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.9F * amount;
                // Щупальца шевелятся
                for (int i = 0; i < 3; i++) {
                    tentacles[i].rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.2F + i * 1.3F) * 0.4F;
                }
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                head.render(f5);
                body.render(f5);
                armL.render(f5);
                armR.render(f5);
                legL.render(f5);
                legR.render(f5);
                for (int i = 0; i < 3; i++) {
                    tentacles[i].render(f5);
                }
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelEnhancedInfected extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer head, body, armL, armR, legL, legR;

            public ModelEnhancedInfected() {
                textureWidth = 64;
                textureHeight = 64;
                // Рост выше Эндермена: ноги 20, корпус 18, голова 9 — итог ~3.5 блока
                head = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                head.addBox(-4.5F, -9.0F, -4.5F, 9, 9, 9);
                head.setRotationPoint(0.0F, 18.0F, 0.0F);
                body = new net.minecraft.client.model.ModelRenderer(this, 0, 20);
                body.addBox(-6.0F, -2.0F, -3.0F, 12, 18, 6);
                body.setRotationPoint(0.0F, 22.0F, 0.0F);
                armL = new net.minecraft.client.model.ModelRenderer(this, 44, 0);
                armL.addBox(-2.5F, -2.0F, -2.5F, 5, 22, 5); // расширенные к ладоням
                armL.setRotationPoint(8.0F, 24.0F, 0.0F);
                armR = new net.minecraft.client.model.ModelRenderer(this, 44, 0);
                armR.addBox(-2.5F, -2.0F, -2.5F, 5, 22, 5);
                armR.setRotationPoint(-8.0F, 24.0F, 0.0F);
                legL = new net.minecraft.client.model.ModelRenderer(this, 40, 30);
                legL.addBox(-2.5F, 0.0F, -2.0F, 5, 20, 4); // расширенные к пяткам
                legL.setRotationPoint(3.0F, 36.0F, 0.0F);
                legR = new net.minecraft.client.model.ModelRenderer(this, 40, 30);
                legR.addBox(-2.5F, 0.0F, -2.0F, 5, 20, 4);
                legR.setRotationPoint(-3.0F, 36.0F, 0.0F);
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 10.0F;
                head.rotateAngleX = headPitch * 0.01745329F;
                body.rotateAngleX = 0.08F;
                armL.rotateAngleX = 0.2F + net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.7F * amount;
                armR.rotateAngleX = 0.2F + net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.7F * amount;
                legL.rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 1.1F * amount;
                legR.rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 1.1F * amount;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                head.render(f5);
                body.render(f5);
                armL.render(f5);
                armR.render(f5);
                legL.render(f5);
                legR.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelSmallBombardier extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer body, stinger, wingL, wingR;

            public ModelSmallBombardier() {
                textureWidth = 64;
                textureHeight = 32;
                body = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                body.addBox(-3.0F, -2.0F, -4.0F, 6, 4, 8);
                body.setRotationPoint(0.0F, 20.0F, 0.0F);
                stinger = new net.minecraft.client.model.ModelRenderer(this, 28, 0);
                stinger.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 4);
                stinger.setRotationPoint(0.0F, 20.0F, 4.0F);
                wingL = new net.minecraft.client.model.ModelRenderer(this, 40, 0);
                wingL.addBox(0.0F, -1.0F, -3.0F, 7, 1, 7);
                wingL.setRotationPoint(1.0F, 19.0F, -2.0F);
                wingR = new net.minecraft.client.model.ModelRenderer(this, 40, 9);
                wingR.addBox(-7.0F, -1.0F, -3.0F, 7, 1, 7);
                wingR.setRotationPoint(-1.0F, 19.0F, -2.0F);
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                // Без глаз, без полосок; полупрозрачные крылья дают частый трепет
                wingL.rotateAngleZ = 0.3F + net.minecraft.util.MathHelper.sin(age * 1.6F) * 0.6F;
                wingR.rotateAngleZ = -0.3F - net.minecraft.util.MathHelper.sin(age * 1.6F) * 0.6F;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                body.render(f5);
                stinger.render(f5);
                wingL.render(f5);
                wingR.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelLargeBombardier extends ModelSmallBombardier {

            net.minecraft.client.model.ModelRenderer bombSac;

            public ModelLargeBombardier() {
                super();
                // Длина 4 блока: тело крупнее, снизу — мешок с бомбами
                body.addBox(-5.0F, -4.0F, -9.0F, 10, 8, 18);
                body.setRotationPoint(0.0F, 18.0F, 0.0F);
                stinger.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 6);
                wingL.addBox(0.0F, -1.0F, -5.0F, 12, 1, 12);
                wingR.addBox(-12.0F, -1.0F, -5.0F, 12, 1, 12);
                bombSac = new net.minecraft.client.model.ModelRenderer(this, 0, 20);
                bombSac.addBox(-3.0F, 4.0F, -4.0F, 6, 4, 8);
                bombSac.setRotationPoint(0.0F, 18.0F, 2.0F);
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                super.render(entity, f0, f1, f2, f3, f4, f5);
                bombSac.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelHiveBuilder extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer segFront, segMid, segRear, jawL, jawR;
            net.minecraft.client.model.ModelRenderer[] legs = new net.minecraft.client.model.ModelRenderer[4];

            public ModelHiveBuilder() {
                textureWidth = 64;
                textureHeight = 64;
                // Длина ~3 блока: три сегмента, чёрные хитиновые пласты сверху (текстура)
                segFront = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                segFront.addBox(-4.0F, -3.0F, -7.0F, 8, 6, 8);
                segFront.setRotationPoint(0.0F, 20.0F, -8.0F);
                segMid = new net.minecraft.client.model.ModelRenderer(this, 0, 16);
                segMid.addBox(-5.0F, -4.0F, -6.0F, 10, 8, 12);
                segMid.setRotationPoint(0.0F, 19.0F, 0.0F);
                segRear = new net.minecraft.client.model.ModelRenderer(this, 0, 38);
                segRear.addBox(-6.0F, -5.0F, -7.0F, 12, 9, 14);
                segRear.setRotationPoint(0.0F, 18.0F, 10.0F);
                legs[0] = builderLeg(-4.5F, 22.0F, -6.0F);
                legs[1] = builderLeg(3.5F, 22.0F, -6.0F);
                legs[2] = builderLeg(-4.5F, 22.0F, 6.0F);
                legs[3] = builderLeg(3.5F, 22.0F, 6.0F);
                jawL = new net.minecraft.client.model.ModelRenderer(this, 44, 0);
                jawL.addBox(-1.0F, -1.0F, -4.0F, 1, 2, 5);
                jawL.setRotationPoint(1.5F, 20.0F, -13.0F);
                jawR = new net.minecraft.client.model.ModelRenderer(this, 44, 8);
                jawR.addBox(0.0F, -1.0F, -4.0F, 1, 2, 5);
                jawR.setRotationPoint(-1.5F, 20.0F, -13.0F);
            }

            private net.minecraft.client.model.ModelRenderer builderLeg(float x, float y, float z) {
                net.minecraft.client.model.ModelRenderer leg = new net.minecraft.client.model.ModelRenderer(this, 60, 0);
                leg.addBox(-1.0F, 0.0F, -1.0F, 2, 4, 2);
                leg.setRotationPoint(x, y, z);
                return leg;
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 10.0F;
                legs[0].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.8F * amount;
                legs[1].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.8F * amount;
                legs[2].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + 3.14159F) * 0.8F * amount;
                legs[3].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F) * 0.8F * amount;
                // Щёлканье жвал
                jawL.rotateAngleX = 0.3F + net.minecraft.util.MathHelper.sin(age * 0.12F) * 0.35F;
                jawR.rotateAngleX = 0.3F - net.minecraft.util.MathHelper.sin(age * 0.12F) * 0.35F;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                segFront.render(f5);
                segMid.render(f5);
                segRear.render(f5);
                for (int i = 0; i < legs.length; i++) {
                    legs[i].render(f5);
                }
                jawL.render(f5);
                jawR.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelHiveQueen extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer thorax, abdomen, ovipositor;
            net.minecraft.client.model.ModelRenderer[] legs = new net.minecraft.client.model.ModelRenderer[6];

            public ModelHiveQueen() {
                textureWidth = 64;
                textureHeight = 64;
                // Грузное «жирное» тело с раздутым брюхом
                thorax = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                thorax.addBox(-5.0F, -5.0F, -7.0F, 10, 10, 12);
                thorax.setRotationPoint(0.0F, 18.0F, -8.0F);
                abdomen = new net.minecraft.client.model.ModelRenderer(this, 0, 24);
                abdomen.addBox(-8.0F, 0.0F, -9.0F, 16, 14, 20);
                abdomen.setRotationPoint(0.0F, 16.0F, 4.0F);
                ovipositor = new net.minecraft.client.model.ModelRenderer(this, 44, 0);
                ovipositor.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 12);
                ovipositor.setRotationPoint(0.0F, 20.0F, 14.0F);
                ovipositor.rotateAngleX = 0.25F;
                for (int i = 0; i < 6; i++) {
                    legs[i] = new net.minecraft.client.model.ModelRenderer(this, 44, 16);
                    legs[i].addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2);
                    legs[i].setRotationPoint(-5.0F + (i % 2) * 10.0F, 24.0F, -8.0F + (i / 2) * 8.0F);
                }
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                // Почти не ходит: дышит брюхом и гудит
                abdomen.rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.06F) * 0.05F;
                ovipositor.rotateAngleX = 0.25F + net.minecraft.util.MathHelper.sin(age * 0.04F) * 0.08F;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                thorax.render(f5);
                abdomen.render(f5);
                ovipositor.render(f5);
                for (int i = 0; i < legs.length; i++) {
                    legs[i].render(f5);
                }
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelDevourer extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer root, plateFront, plateMid, plateRear, mouth;
            net.minecraft.client.model.ModelRenderer[] legs = new net.minecraft.client.model.ModelRenderer[6];

            public ModelDevourer() {
                textureWidth = 64;
                textureHeight = 64;
                root = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                root.setRotationPoint(0.0F, 12.0F, 0.0F);
                plateFront = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                plateFront.addBox(-8.0F, -4.0F, -10.0F, 16, 6, 12);
                plateFront.setRotationPoint(0.0F, 8.0F, -10.0F);
                plateMid = new net.minecraft.client.model.ModelRenderer(this, 0, 20);
                plateMid.addBox(-8.0F, -4.0F, -8.0F, 16, 5, 16);
                plateMid.setRotationPoint(0.0F, 8.0F, 0.0F);
                plateRear = new net.minecraft.client.model.ModelRenderer(this, 0, 42);
                plateRear.addBox(-7.0F, -4.0F, -8.0F, 14, 5, 14);
                plateRear.setRotationPoint(0.0F, 8.0F, 10.0F);
                // Пасть: тёмная снизу, зубы — на текстуре
                mouth = new net.minecraft.client.model.ModelRenderer(this, 44, 0);
                mouth.addBox(-5.0F, 0.0F, -5.0F, 10, 3, 10);
                mouth.setRotationPoint(0.0F, 10.0F, 0.0F);
                legs[0] = devourerLeg(-6.0F, 12.0F, -8.0F);
                legs[1] = devourerLeg(5.0F, 12.0F, -8.0F);
                legs[2] = devourerLeg(-6.0F, 12.0F, 0.0F);
                legs[3] = devourerLeg(5.0F, 12.0F, 0.0F);
                legs[4] = devourerLeg(-6.0F, 12.0F, 8.0F);
                legs[5] = devourerLeg(5.0F, 12.0F, 8.0F);
                root.addChild(plateFront);
                root.addChild(plateMid);
                root.addChild(plateRear);
                root.addChild(mouth);
                for (int i = 0; i < 6; i++) {
                    root.addChild(legs[i]);
                }
            }

            private net.minecraft.client.model.ModelRenderer devourerLeg(float x, float y, float z) {
                net.minecraft.client.model.ModelRenderer leg = new net.minecraft.client.model.ModelRenderer(this, 60, 0);
                leg.addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3);
                leg.setRotationPoint(x, y, z);
                return leg;
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 10.0F;
                for (int i = 0; i < 6; i++) {
                    legs[i].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + i * 1.04F) * 0.7F * amount;
                }
                // Приближение замаха: периодически привстаёт на задние лапы (точная анимация — по DataWatcher, можно доработать)
                root.rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.02F) * 0.5F - 0.25F;
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                root.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelColossus extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer torso, head, muzzle;
            net.minecraft.client.model.ModelRenderer[] upperLegs = new net.minecraft.client.model.ModelRenderer[4];
            net.minecraft.client.model.ModelRenderer[] lowerLegs = new net.minecraft.client.model.ModelRenderer[4];
            net.minecraft.client.model.ModelRenderer[] tentacles = new net.minecraft.client.model.ModelRenderer[4];

            public ModelColossus() {
                textureWidth = 128;
                textureHeight = 128;
                // Рост 15 блоков = 240 модельных юнитов
                torso = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                torso.addBox(-7.0F, -160.0F, -7.0F, 14, 160, 14); // горбатый корпус
                torso.setRotationPoint(0.0F, 0.0F, 0.0F);
                head = new net.minecraft.client.model.ModelRenderer(this, 56, 0);
                head.addBox(-6.0F, -20.0F, -6.0F, 12, 20, 12);
                head.setRotationPoint(0.0F, -158.0F, 0.0F);
                muzzle = new net.minecraft.client.model.ModelRenderer(this, 92, 0);
                muzzle.addBox(-4.0F, -6.0F, -14.0F, 8, 8, 14); // кроваво-красная морда
                muzzle.setRotationPoint(0.0F, -152.0F, -5.0F);
                for (int i = 0; i < 4; i++) {
                    upperLegs[i] = new net.minecraft.client.model.ModelRenderer(this, 92, 24);
                    upperLegs[i].addBox(-3.0F, 0.0F, -3.0F, 6, 110, 6);
                    upperLegs[i].setRotationPoint(i < 2 ? 6.0F : -6.0F, 0.0F, (i % 2 == 0) ? 6.0F : -6.0F);
                    lowerLegs[i] = new net.minecraft.client.model.ModelRenderer(this, 92, 144);
                    lowerLegs[i].addBox(-2.5F, 0.0F, -2.5F, 5, 122, 5); // квадратные ступни — на текстуре
                    lowerLegs[i].setRotationPoint(0.0F, 108.0F, 0.0F);
                    upperLegs[i].addChild(lowerLegs[i]);
                }
                for (int i = 0; i < 4; i++) {
                    tentacles[i] = new net.minecraft.client.model.ModelRenderer(this, 120, 0);
                    tentacles[i].addBox(-1.0F, 0.0F, -1.0F, 2, 30, 2);
                    tentacles[i].setRotationPoint(i < 2 ? 7.0F : -7.0F, -30.0F, (i % 2 == 0) ? 5.0F : -5.0F);
                }
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 6.0F;
                for (int i = 0; i < 4; i++) {
                    upperLegs[i].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + (i > 1 ? 3.14159F : 0.0F)) * 0.4F * amount;
                }
                for (int i = 0; i < 4; i++) {
                    tentacles[i].rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.1F + i * 1.7F) * 0.3F;
                }
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                torso.render(f5);
                head.render(f5);
                muzzle.render(f5);
                for (int i = 0; i < 4; i++) {
                    upperLegs[i].render(f5);
                }
                for (int i = 0; i < 4; i++) {
                    tentacles[i].render(f5);
                }
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelAncientTitan extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer body, belly, muzzle;
            net.minecraft.client.model.ModelRenderer[] legs = new net.minecraft.client.model.ModelRenderer[4];
            net.minecraft.client.model.ModelRenderer[] hooves = new net.minecraft.client.model.ModelRenderer[4];
            net.minecraft.client.model.ModelRenderer[] horns = new net.minecraft.client.model.ModelRenderer[6];
            net.minecraft.client.model.ModelRenderer shoulderL, shoulderR;

            public ModelAncientTitan() {
                textureWidth = 128;
                textureHeight = 128;
                // 12 блоков = 192 модельных юнита
                body = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                body.addBox(-9.0F, -50.0F, -14.0F, 18, 50, 30); // чёрный хитиновый панцирь (текстура)
                body.setRotationPoint(0.0F, 60.0F, 0.0F);
                belly = new net.minecraft.client.model.ModelRenderer(this, 76, 0);
                belly.addBox(-8.0F, 0.0F, 4.0F, 16, 22, 22); // ребристое мясное брюхо сзади
                belly.setRotationPoint(0.0F, 58.0F, 2.0F);
                muzzle = new net.minecraft.client.model.ModelRenderer(this, 76, 24);
                muzzle.addBox(-5.0F, -8.0F, -14.0F, 10, 8, 16); // красная морда без глаз
                muzzle.setRotationPoint(0.0F, 12.0F, -12.0F);
                for (int i = 0; i < 4; i++) {
                    legs[i] = new net.minecraft.client.model.ModelRenderer(this, 0, 56);
                    legs[i].addBox(-3.0F, 0.0F, -3.0F, 6, 130, 6);
                    legs[i].setRotationPoint(i < 2 ? 6.0F : -6.0F, 62.0F, (i % 2 == 0) ? 10.0F : -10.0F);
                    hooves[i] = new net.minecraft.client.model.ModelRenderer(this, 0, 192);
                    hooves[i].addBox(-3.5F, 0.0F, -3.5F, 7, 6, 7); // чёрные копыта
                    hooves[i].setRotationPoint(0.0F, 128.0F, 0.0F);
                    legs[i].addChild(hooves[i]);
                }
                // 6 рогов-щупалец: 4 дугой назад, 2 в стороны как бивни
                for (int i = 0; i < 6; i++) {
                    horns[i] = new net.minecraft.client.model.ModelRenderer(this, 28, 56);
                    horns[i].addBox(-1.0F, 0.0F, -1.0F, 2, 26, 2);
                    horns[i].setRotationPoint((i % 2 == 0) ? 5.0F : -5.0F, 8.0F, -10.0F);
                    if (i < 4) {
                        horns[i].rotateAngleX = -1.2F - (i / 2) * 0.15F; // дугой назад
                    } else {
                        horns[i].rotateAngleZ = (i == 4) ? 1.3F : -1.3F; // бивни в стороны
                    }
                }
                shoulderL = new net.minecraft.client.model.ModelRenderer(this, 28, 86);
                shoulderL.addBox(-2.0F, 0.0F, -2.0F, 4, 18, 4);
                shoulderL.setRotationPoint(9.0F, 12.0F, 0.0F);
                shoulderL.rotateAngleZ = 0.6F;
                shoulderR = new net.minecraft.client.model.ModelRenderer(this, 28, 86);
                shoulderR.addBox(-2.0F, 0.0F, -2.0F, 4, 18, 4);
                shoulderR.setRotationPoint(-9.0F, 12.0F, 0.0F);
                shoulderR.rotateAngleZ = -0.6F;
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                float f = swing * 6.0F;
                for (int i = 0; i < 4; i++) {
                    legs[i].rotateAngleX = net.minecraft.util.MathHelper.cos(f * 0.6662F + (i > 1 ? 3.14159F : 0.0F)) * 0.35F * amount;
                }
                // Свист щупалец: роги и плечевые отростки слегка колышутся
                for (int i = 0; i < 6; i++) {
                    horns[i].rotateAngleY = net.minecraft.util.MathHelper.sin(age * 0.07F + i) * 0.1F;
                }
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                body.render(f5);
                belly.render(f5);
                muzzle.render(f5);
                for (int i = 0; i < 4; i++) {
                    legs[i].render(f5);
                }
                for (int i = 0; i < 6; i++) {
                    horns[i].render(f5);
                }
                shoulderL.render(f5);
                shoulderR.render(f5);
            }
        }

        @SideOnly(Side.CLIENT)
        public static class ModelFleshBlob extends net.minecraft.client.model.ModelBase {

            net.minecraft.client.model.ModelRenderer base, mound1, mound2, mouth;
            net.minecraft.client.model.ModelRenderer[] teeth = new net.minecraft.client.model.ModelRenderer[4];
            net.minecraft.client.model.ModelRenderer[] cables = new net.minecraft.client.model.ModelRenderer[4];

            public ModelFleshBlob() {
                textureWidth = 128;
                textureHeight = 128;
                // Скала мяса: нагромождение глыб
                base = new net.minecraft.client.model.ModelRenderer(this, 0, 0);
                base.addBox(-14.0F, -6.0F, -14.0F, 28, 20, 28);
                base.setRotationPoint(0.0F, 18.0F, 0.0F);
                mound1 = new net.minecraft.client.model.ModelRenderer(this, 0, 52);
                mound1.addBox(-10.0F, -10.0F, -10.0F, 20, 16, 20);
                mound1.setRotationPoint(0.0F, 12.0F, 0.0F);
                mound2 = new net.minecraft.client.model.ModelRenderer(this, 0, 80);
                mound2.addBox(-6.0F, -8.0F, -6.0F, 12, 12, 12);
                mound2.setRotationPoint(0.0F, 6.0F, 0.0F);
                mouth = new net.minecraft.client.model.ModelRenderer(this, 60, 60);
                mouth.addBox(-5.0F, -2.0F, -2.0F, 10, 6, 4); // огромная пасть спереди
                mouth.setRotationPoint(0.0F, 14.0F, -15.0F);
                for (int i = 0; i < 4; i++) {
                    teeth[i] = new net.minecraft.client.model.ModelRenderer(this, 100, 60);
                    teeth[i].addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1);
                    teeth[i].setRotationPoint(-3.5F + i * 2.3F, 12.5F, -16.0F);
                }
                for (int i = 0; i < 4; i++) {
                    cables[i] = new net.minecraft.client.model.ModelRenderer(this, 100, 70);
                    cables[i].addBox(-0.5F, -8.0F, -0.5F, 1, 16, 1); // чёрные жилы-кабели
                    cables[i].setRotationPoint(-10.0F + i * 6.0F, 14.0F, 6.0F + (i % 2) * 6.0F);
                    cables[i].rotateAngleZ = (i % 2 == 0) ? 0.2F : -0.2F;
                }
            }

            public void setRotationAngles(float swing, float amount, float age, float headYaw,
                                          float headPitch, float scale, net.minecraft.entity.Entity entity) {
                // Хлюпанье биомассы: глыбыпульсируют вразнобой
                mound1.rotateAngleY = net.minecraft.util.MathHelper.sin(age * 0.05F) * 0.08F;
                mound2.rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.07F) * 0.06F;
                for (int i = 0; i < 4; i++) {
                    cables[i].rotateAngleX = net.minecraft.util.MathHelper.sin(age * 0.09F + i * 1.9F) * 0.25F;
                }
            }

            public void render(net.minecraft.entity.Entity entity, float f0, float f1, float f2,
                               float f3, float f4, float f5) {
                setRotationAngles(f0, f1, f2, f3, f4, f5, entity);
                base.render(f5);
                mound1.render(f5);
                mound2.render(f5);
                mouth.render(f5);
                for (int i = 0; i < 4; i++) {
                    teeth[i].render(f5);
                }
                for (int i = 0; i < 4; i++) {
                    cables[i].render(f5);
                }
            }
        }

        // ---------- Регистрация всех рендеров (вызывается только на клиенте) ----------

        @SideOnly(Side.CLIENT)
        private static void registerAllRenders() {
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityParasiteBeetle.class, new RenderFleshMob(new ModelParasiteBeetle(), 0.3F, TEX_BEETLE));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityInfectedHuman.class, new RenderFleshMob(new ModelInfectedHuman(), 0.5F, TEX_INFECTED));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityEnhancedInfected.class, new RenderFleshMob(new ModelEnhancedInfected(), 0.6F, TEX_ENHANCED));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntitySmallBombardier.class, new RenderFleshMob(new ModelSmallBombardier(), 0.3F, TEX_SMALL_BOMB));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityLargeBombardier.class, new RenderFleshMob(new ModelLargeBombardier(), 0.5F, TEX_LARGE_BOMB));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityHiveBuilder.class, new RenderFleshMob(new ModelHiveBuilder(), 0.7F, TEX_BUILDER));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityHiveQueen.class, new RenderFleshMob(new ModelHiveQueen(), 1.0F, TEX_QUEEN));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityDevourer.class, new RenderFleshMob(new ModelDevourer(), 1.2F, TEX_DEVOURER));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityColossus.class, new RenderFleshMob(new ModelColossus(), 2.5F, TEX_COLOSSUS));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityAncientTitan.class, new RenderFleshMob(new ModelAncientTitan(), 2.0F, TEX_TITAN));
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    EntityFleshBlob.class, new RenderFleshMob(new ModelFleshBlob(), 3.0F, TEX_BLOB));

            // Снаряды
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    WeaponService.EntitySlimeBallProjectile.class, new RenderSlimeBall());
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                    WeaponService.EntityInvulnerableSlimeItem.class, new net.minecraft.client.renderer.entity.RenderItem());

            // Лучи Колосса: событие рендера мира — на игровую шину, только клиент
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ColossusBeamRenderer());
        }
    }

    // ================= ФИНАЛЬНЫЙ ПАТЧ: защиты, которые нельзя вшить событием в старые шаги =================

    public static class FinalPatchService {

        private int scanCursor = 0;

        // Самозалечивание: если плоть всё же затронула Защитный блок или дверь —
        // по карте исходных блоков возвращаем их на место
        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            World world = event.world;
            if (world.isRemote || world.provider.dimensionId != 0
                    || world.getTotalWorldTime() % 40L != 0L) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            if (data.originalBlocks.isEmpty()) {
                return;
            }

            int checked = 0;
            java.util.Iterator it = data.originalBlocks.entrySet().iterator();
            while (it.hasNext() && checked < 2048) {
                java.util.Map.Entry entry = (java.util.Map.Entry) it.next();
                long packed = ((Long) entry.getKey()).longValue();
                int[] coords = FleshLogicHandler.unpackCoords(packed);
                Object value = entry.getValue();

                int origId = 0;
                int origMeta = 0;
                if (value instanceof int[]) {
                    int[] orig = (int[]) value;
                    if (orig.length >= 2) {
                        origId = orig[0];
                        origMeta = orig[1];
                    }
                }

                boolean isProtective = origId == Block.getIdFromBlock(MainMod.blockProtective)
                        || origId == Block.getIdFromBlock(MainMod.blockProtectiveDoor);
                if (isProtective) {
                    Block nowId = world.getBlock(coords[0], coords[1], coords[2]);
                    if (nowId == MainMod.blockFlesh
                            || nowId == MainMod.blockGastricWall
                            || nowId == Blocks.air) {
                        world.setBlock(coords[0], coords[1], coords[2], Block.getBlockById(origId), origMeta, 3);
                    }
                }
                checked++;
            }
        }

        // Метка спавнерных мобов: очки за них НЕ начисляются — снимаем то, что начислил Шаг 10
        @SubscribeEvent
        public void onLivingDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
            if (event.entityLiving.worldObj == null || event.entityLiving.worldObj.isRemote) {
                return;
            }
            World world = event.entityLiving.worldObj;
            EntityLivingBase victim = event.entityLiving;

            if (victim.getEntityData() == null
                    || !victim.getEntityData().getBoolean("fp_spawner_spawn")) {
                return;
            }

            Entity killer = event.source == null ? null : event.source.getEntity();
            if (!(killer instanceof IFleshMob)) {
                return;
            }

            ModWorldData data = ModWorldData.get(world);
            int pts;
            if (victim instanceof EntityPlayer
                    || victim instanceof net.minecraft.entity.passive.EntityVillager) {
                pts = 10;
            } else if (victim instanceof net.minecraft.entity.passive.EntityAnimal
                    || victim instanceof net.minecraft.entity.passive.EntityWaterMob) {
                pts = 1;
            } else {
                pts = 2;
            }
            data.killPoints -= pts;
            if (data.killPoints < 0) {
                data.killPoints = 0;
            }
            data.markDirty();
        }
    }

    // Регистрация: патч — на обе шины (как Шаг 10), рендеры — только на клиенте
    @EventHandler
    public void initPhaseFifteen(FMLInitializationEvent event) {
        FinalPatchService patchService = new FinalPatchService();
        FMLCommonHandler.instance().bus().register(patchService);
        MinecraftForge.EVENT_BUS.register(patchService);

        // Рендеры регистрируются в ClientProxy.init() (защита выделенного сервера)
    }
    
}