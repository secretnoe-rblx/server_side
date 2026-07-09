package oe.serverside;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

public class DiscordBotManager {
    public record AuthData(long createdAt, net.minecraft.server.level.ServerPlayer player, net.minecraft.server.MinecraftServer server) {}

    private static final Cache<UUID, AuthData> AUTH_CODES = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();
    public static ConcurrentMap<UUID, AuthData> getAuthCodes() {
        return AUTH_CODES.asMap();
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static JDA jda;



    public static void startBot() {
        // Сюда вставьте токен вашего бота с Discord Developer Portal
        String token = Config.BOT_TOKEN.get();

        try {
            // Инициализируем бота с минимальными правами для чтения сообщений
            jda = JDABuilder.createDefault(token).addEventListeners(
                new ListenerAdapter() {
                    @Override
                    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
                        if (!event.getName().equals("mc_auth")) return;

                        OptionMapping codeOption = event.getOption("code");

                        if (codeOption == null) {
                            event.reply("Пожалуйста, укажите код!").setEphemeral(true).queue();
                            return;
                        }

                        String authCodeStr = codeOption.getAsString();

                        try {
                            UUID inputUuid = UUID.fromString(authCodeStr);

                            LOGGER.info(inputUuid.toString());

                            AuthData removedData = DiscordBotManager.getAuthCodes().remove(inputUuid);

                            if (removedData == null) {
                                throw new Exception();
                            }

                            ResourceKey<Level> minecraftWorldKey = ResourceKey.create(
                                    Registries.DIMENSION,
                                    ResourceLocation.fromNamespaceAndPath("minecraft", "overworld")
                            );
                            ServerLevel minecraftWorld = removedData.server.getLevel(minecraftWorldKey);

                            removedData.player.teleportTo(
                                    minecraftWorld,
                                    72,
                                    64.0,
                                    144,
                                    Set.of(),
                                    0,
                                    0
                            );

                            removedData.player.setGameMode(GameType.SURVIVAL);

                            event.reply("Добро пожаловать на сервер!").setEphemeral(true).queue();
                        } catch (Throwable t) {
                            event.reply("Неверный ключ!").setEphemeral(true).queue();
                        }
                    }
                }
            ).build();

            jda.awaitReady();

            jda.updateCommands().addCommands(
                    net.dv8tion.jda.api.interactions.commands.build.Commands.slash("mc_auth", "Авторизация игрового аккаунта")
                            .addOption(net.dv8tion.jda.api.interactions.commands.OptionType.STRING, "code", "Код, полученный на сервере Майнкрафт", true)
            ).queue();

            LOGGER.info("discord_bot_manager launched");
        } catch (Exception e) {
            LOGGER.error("unable to launch discord_bot_manager", e);
        }
    }

    public static void stopBot() {
        if (jda != null) {
            jda.shutdown();
            LOGGER.info("[DiscordБот] Бот успешно выключен.");
        }
    }

    public static JDA getJda() {
        return jda;
    }
}