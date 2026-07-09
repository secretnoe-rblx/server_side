package oe.serverside

import com.google.common.cache.CacheBuilder
import com.mojang.logging.LogUtils
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.JDABuilder
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent
import net.dv8tion.jda.api.hooks.ListenerAdapter
import net.dv8tion.jda.api.interactions.commands.OptionType
import net.dv8tion.jda.api.interactions.commands.build.Commands
import net.minecraft.server.MinecraftServer
import net.minecraft.world.entity.RelativeMovement
import net.minecraft.world.level.GameType
import net.minecraft.world.level.Level
import java.util.UUID
import java.util.concurrent.ConcurrentMap
import java.util.concurrent.TimeUnit

object DiscordBotManager {

    /** Игрока держим по UUID: ссылка на ServerPlayer протухает при перезаходе. */
    data class AuthData(val createdAt: Long, val playerId: UUID, val server: MinecraftServer)

    private val LOGGER = LogUtils.getLogger()

    // Неиспользованный код живёт 5 минут, дальше Guava выкидывает его сама.
    private val AUTH_CODES = CacheBuilder.newBuilder()
        .expireAfterWrite(5, TimeUnit.MINUTES)
        .build<UUID, AuthData>()

    val authCodes: ConcurrentMap<UUID, AuthData> get() = AUTH_CODES.asMap()

    private var jda: JDA? = null

    fun startBot() {
        try {
            jda = JDABuilder.createDefault(Config.BOT_TOKEN.get())
                .addEventListeners(AuthListener)
                .build()
                .also { it.awaitReady() }

            jda?.updateCommands()?.addCommands(
                Commands.slash("mc_auth", "Авторизация игрового аккаунта")
                    .addOption(OptionType.STRING, "code", "Код, полученный на сервере Майнкрафт", true),
            )?.queue()

            LOGGER.info("discord_bot_manager launched")
        } catch (e: Exception) {
            LOGGER.error("unable to launch discord_bot_manager", e)
        }
    }

    fun stopBot() {
        jda?.let {
            it.shutdown()
            LOGGER.info("discord_bot_manager stopped")
        }
    }

    private object AuthListener : ListenerAdapter() {
        override fun onSlashCommandInteraction(event: SlashCommandInteractionEvent) {
            if (event.name != "mc_auth") return

            // Отвечаем сразу: у интеракции ~3 секунды, а работа с миром уедет в тик сервера.
            event.deferReply(true).queue()

            val code = event.getOption("code")?.asString
                ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            val data = code?.let { authCodes.remove(it) }
            if (data == null) {
                event.hook.sendMessage("Неверный ключ!").queue()
                return
            }

            // Колбэк идёт из потока JDA; мир можно трогать только в главном потоке сервера.
            data.server.execute {
                val player = data.server.playerList.getPlayer(data.playerId)
                val overworld = data.server.getLevel(Level.OVERWORLD)
                if (player == null || overworld == null) {
                    event.hook.sendMessage("Игрок не в сети — зайдите на сервер и повторите.").queue()
                    return@execute
                }
                player.teleportTo(overworld, 72.0, 64.0, 144.0, emptySet<RelativeMovement>(), 0f, 0f)
                player.setGameMode(GameType.SURVIVAL)
                event.hook.sendMessage("Добро пожаловать на сервер!").queue()
            }
        }
    }
}
