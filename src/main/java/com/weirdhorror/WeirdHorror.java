package com.weirdhorror;

import com.weirdhorror.block.*;
import com.weirdhorror.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(WeirdHorror.ID)
public class WeirdHorror {
    public static final String ID = "weirdhorror";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<EntityType<MrRabbit>> MR_RABBIT = ENTITIES.register("mr_rabbit",
            () -> EntityType.Builder.of(MrRabbit::new, MobCategory.MISC).sized(0.8F, 2.0F).clientTrackingRange(10).build("mr_rabbit"));
    public static final RegistryObject<EntityType<KillerMushroom>> KILLER_MUSHROOM = ENTITIES.register("killer_mushroom",
            () -> EntityType.Builder.of(KillerMushroom::new, MobCategory.MONSTER).sized(1.2F, 2.0F).clientTrackingRange(8).build("killer_mushroom"));
    public static final RegistryObject<EntityType<SnowWorm>> SNOW_WORM = ENTITIES.register("snow_worm",
            () -> EntityType.Builder.of(SnowWorm::new, MobCategory.MONSTER).sized(1.8F, 2.7F).clientTrackingRange(10).build("snow_worm"));

    public static final RegistryObject<Block> HEART = BLOCKS.register("heart_of_mr_rabbit",
            () -> new HeartBlock(BlockBehaviour.Properties.of().strength(3.0F, 1200.0F).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 7)));
    public static final RegistryObject<Block> RABBIT_FOOTPRINT = BLOCKS.register("rabbit_footprint", () -> new FootprintBlock(footprint()));
    public static final RegistryObject<Block> WORM_TRACK = BLOCKS.register("worm_track", () -> new FootprintBlock(footprint()));

    public static final RegistryObject<Item> HEART_ITEM = ITEMS.register("heart_of_mr_rabbit",
            () -> new BlockItem(HEART.get(), new Item.Properties()));
    public static final RegistryObject<Item> NOTE = ITEMS.register("weird_note", () -> new NoteItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RABBIT_EGG = ITEMS.register("mr_rabbit_spawn_egg",
            () -> new ForgeSpawnEggItem(MR_RABBIT, 0x8B3A1E, 0xE08866, new Item.Properties()));
    public static final RegistryObject<Item> MUSHROOM_EGG = ITEMS.register("killer_mushroom_spawn_egg",
            () -> new ForgeSpawnEggItem(KILLER_MUSHROOM, 0xD9301C, 0xF5E6C0, new Item.Properties()));
    public static final RegistryObject<Item> WORM_EGG = ITEMS.register("snow_worm_spawn_egg",
            () -> new ForgeSpawnEggItem(SNOW_WORM, 0xC2AE8A, 0x3E4350, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.weirdhorror"))
            .icon(() -> new ItemStack(RABBIT_EGG.get()))
            .displayItems((params, out) -> {
                out.accept(RABBIT_EGG.get());
                out.accept(MUSHROOM_EGG.get());
                out.accept(WORM_EGG.get());
                out.accept(HEART_ITEM.get());
                for (int i = 1; i <= NoteItem.COUNT; i++) out.accept(NoteItem.create(i));
            }).build());

    private static BlockBehaviour.Properties footprint() {
        return BlockBehaviour.Properties.of().noCollission().instabreak().noLootTable().replaceable().sound(SoundType.SNOW);
    }

    public WeirdHorror() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::spawnPlacements);
        Network.register();
        MinecraftForge.EVENT_BUS.register(new StoryEvents());
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(MR_RABBIT.get(), MrRabbit.attributes().build());
        e.put(KILLER_MUSHROOM.get(), KillerMushroom.attributes().build());
        e.put(SNOW_WORM.get(), SnowWorm.attributes().build());
    }

    private void spawnPlacements(SpawnPlacementRegisterEvent e) {
        e.register(KILLER_MUSHROOM.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WeirdMob::canSpawnHere, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(SNOW_WORM.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WeirdMob::canSpawnHere, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
