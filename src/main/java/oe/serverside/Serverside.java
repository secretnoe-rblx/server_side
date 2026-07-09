package oe.serverside;

import com.mojang.logging.LogUtils;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.GameType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;

@Mod(Serverside.MODID)
public class Serverside {
    public static final String MODID = "serverside";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Serverside(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // Базовая инициализация мода
        modEventBus.addListener(this::commonSetup);

        // Регистрация серверных событий (необходима для работы @SubscribeEvent ниже)
        NeoForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {

    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("configuring mod");
        // Запускаем бота

        LOGGER.info("launching discord_bot_manager");
        DiscordBotManager.startBot();

        LOGGER.info("launching database(sqlite)");
        Database.launch();


        LOGGER.info("mod configured");
    }

    @SubscribeEvent
    public void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        LOGGER.info("shutdown");

        DiscordBotManager.stopBot();
        LOGGER.info("discord_bot_manager stopped");

        LOGGER.info("shutdown success");
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var server = player.getServer();

            ResourceKey<Level> AUTH_WORLD = ResourceKey.create(
                    Registries.DIMENSION,
                    ResourceLocation.fromNamespaceAndPath("serverside", "auth_world")
            );

            ServerLevel authWorld = server.getLevel(AUTH_WORLD);

            player.teleportTo(
                    authWorld,
                    0.5,
                    128.0,
                    0.5,
                    Set.of(),
                    0,
                    0
            );

            player.setGameMode(GameType.ADVENTURE);

            player.sendSystemMessage(Component.literal("Привет! Вы зашли на сервер ___").withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("В целях вашей безопасности, чтобы начать играть, зайдите на наш официальный сервер ___ и авторизуйтесь с помощью команды ниже").withStyle(ChatFormatting.GREEN));

            UUID randomUuid = UUID.randomUUID();

            Component interactiveCommand = Component.literal(randomUuid.toString())
                    .withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE)
                    .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, randomUuid.toString())))
                    .withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("нажмите чтобы скопировать ключ"))));

            Component finalUUIDCommandMessage = Component.literal("команда: /mc_auth ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(interactiveCommand);

            player.sendSystemMessage(finalUUIDCommandMessage);

            // сменяем на приключения чтобы игрок ничего не ломал
            player.setGameMode(GameType.ADVENTURE);

            // discord
            DiscordBotManager.getAuthCodes().put(randomUuid, new DiscordBotManager.AuthData(System.currentTimeMillis(), player, server));
        }
    }
}