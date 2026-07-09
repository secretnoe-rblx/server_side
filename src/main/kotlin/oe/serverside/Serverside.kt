package oe.serverside

import com.mojang.logging.LogUtils
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.RelativeMovement
import net.minecraft.world.level.GameType
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.ModLoadingContext
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.server.ServerStartingEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import java.util.UUID

@Mod(Serverside.MODID)
object Serverside {
    const val MODID = "serverside"

    private val LOGGER = LogUtils.getLogger()

    private val AUTH_WORLD: ResourceKey<Level> = ResourceKey.create(
        Registries.DIMENSION,
        ResourceLocation.fromNamespaceAndPath(MODID, "auth_world"),
    )

    init {
        ModLoadingContext.get().activeContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC)
        NeoForge.EVENT_BUS.register(this)
    }

    @SubscribeEvent
    fun onServerStarting(event: ServerStartingEvent) {
        DiscordBotManager.startBot()
        Database.launch()
        LOGGER.info("mod configured")
    }

    @SubscribeEvent
    fun onServerStopping(event: ServerStoppingEvent) {
        DiscordBotManager.stopBot()
        LOGGER.info("shutdown success")
    }

    @SubscribeEvent
    fun onPlayerJoin(event: PlayerEvent.PlayerLoggedInEvent) {
        val player = event.entity as? ServerPlayer ?: return
        val server = player.server ?: return

        // Измерение может отсутствовать (датапак не загрузился) — телепортить некуда.
        val authWorld = server.getLevel(AUTH_WORLD)
        if (authWorld == null) {
            LOGGER.error("dimension {} is missing, player stays where they are", AUTH_WORLD.location())
            return
        }

        player.teleportTo(authWorld, 0.5, 128.0, 0.5, emptySet<RelativeMovement>(), 0f, 0f)
        player.setGameMode(GameType.ADVENTURE)   // до авторизации игрок не должен ничего ломать

        player.sendSystemMessage(
            Component.literal("Привет! Вы зашли на сервер ___").withStyle(ChatFormatting.GREEN),
        )
        player.sendSystemMessage(
            Component.literal("В целях вашей безопасности, чтобы начать играть, зайдите на наш официальный сервер ___ и авторизуйтесь с помощью команды ниже")
                .withStyle(ChatFormatting.GREEN),
        )

        val code = UUID.randomUUID()
        val clickableCode = Component.literal(code.toString())
            .withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE)
            .withStyle { style ->
                style.withClickEvent(ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, code.toString()))
                    .withHoverEvent(
                        HoverEvent(
                            HoverEvent.Action.SHOW_TEXT,
                            Component.literal("нажмите чтобы скопировать ключ")
                        )
                    )
            }
        player.sendSystemMessage(
            Component.literal("команда: /mc_auth ").withStyle(ChatFormatting.GRAY).append(clickableCode),
        )

        DiscordBotManager.authCodes[code] = DiscordBotManager.AuthData(System.currentTimeMillis(), player.uuid, server)
    }
}
