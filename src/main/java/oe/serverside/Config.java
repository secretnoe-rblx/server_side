package oe.serverside;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // Переменная, в которой будет храниться считанный токен
    public static final ModConfigSpec.ConfigValue<String> BOT_TOKEN;

    static {
        BUILDER.comment("Настройки интеграции с Discord Discord").push("discord_bot");

        BOT_TOKEN = BUILDER
                .comment("Вставьте токен вашего бота с Discord Developer Portal сюда")
                .define("token", "YOUR_DEFAULT_TOKEN_HERE");

        BUILDER.pop();
    }

    // Спецификация, которую мы зарегистрируем в главном классе мода
    public static final ModConfigSpec SPEC = BUILDER.build();
}