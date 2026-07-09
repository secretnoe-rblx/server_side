package oe.serverside

import net.neoforged.neoforge.common.ModConfigSpec

object Config {
    private val BUILDER = ModConfigSpec.Builder()

    val BOT_TOKEN: ModConfigSpec.ConfigValue<String>
    val SPEC: ModConfigSpec

    init {
        BUILDER.comment("Настройки интеграции с Discord").push("discord_bot")
        BOT_TOKEN = BUILDER
            .comment("Вставьте токен вашего бота с Discord Developer Portal сюда")
            .define("token", "YOUR_DEFAULT_TOKEN_HERE")
        BUILDER.pop()
        SPEC = BUILDER.build()
    }
}
