package dev.torcraft.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.torcraft.TorCraft;
import dev.torcraft.core.dice.DiceExpression;
import dev.torcraft.core.dice.DiceParseException;
import dev.torcraft.core.dice.RollResult;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Comandos do mod.
 *
 * <p>{@code /torcraft rolar 2d6+3}
 *
 * <p>A rolagem acontece no servidor, com a fonte de aleatoriedade do servidor.
 * Isso nao e detalhe de implementacao: se o cliente rolasse, alguem estaria
 * tirando 20 natural o dia inteiro antes do fim da primeira sessao.
 */
@EventBusSubscriber(modid = TorCraft.MOD_ID)
public final class TorCraftCommands {

    /** Quem esta em volta da mesa ve a rolagem; o servidor inteiro nao precisa ver. */
    private static final double BROADCAST_RADIUS = 24.0;

    private TorCraftCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("torcraft")
                .then(Commands.literal("rolar")
                        .then(Commands.argument("expressao", StringArgumentType.greedyString())
                                .executes(TorCraftCommands::roll))));
    }

    private static int roll(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String raw = StringArgumentType.getString(context, "expressao");

        DiceExpression expression;
        try {
            expression = DiceExpression.parse(raw);
        } catch (DiceParseException e) {
            source.sendFailure(Component.translatable("command.torcraft.roll.invalid", e.getMessage()));
            return 0;
        }

        RandomSource random = source.getLevel().getRandom();
        RollResult result = expression.roll(sides -> random.nextInt(sides) + 1);

        Component message = format(source, result);
        broadcast(source, message);

        // O total volta como resultado do comando, para dar para encadear em bloco de comando.
        return Math.max(0, result.total());
    }

    private static Component format(CommandSourceStack source, RollResult result) {
        ChatFormatting totalColor = ChatFormatting.GOLD;
        if (result.isNatural20()) {
            totalColor = ChatFormatting.GREEN;
        } else if (result.isNatural1()) {
            totalColor = ChatFormatting.RED;
        }

        Component line = Component.translatable("command.torcraft.roll.result",
                source.getDisplayName(),
                Component.literal(result.expression()).withStyle(ChatFormatting.GRAY),
                Component.literal(result.breakdown()).withStyle(ChatFormatting.GRAY),
                Component.literal(Integer.toString(result.total())).withStyle(totalColor, ChatFormatting.BOLD));

        if (result.isNatural20()) {
            return line.copy().append(Component.translatable("command.torcraft.roll.critical")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (result.isNatural1()) {
            return line.copy().append(Component.translatable("command.torcraft.roll.fumble")
                    .withStyle(ChatFormatting.RED));
        }
        return line;
    }

    private static void broadcast(CommandSourceStack source, Component message) {
        Vec3 origin = source.getPosition();
        double radiusSqr = BROADCAST_RADIUS * BROADCAST_RADIUS;

        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (player.level() == source.getLevel()
                    && player.position().distanceToSqr(origin) <= radiusSqr) {
                player.sendSystemMessage(message);
            }
        }

        // Console e bloco de comando nao estao no raio; ainda assim precisam do retorno.
        if (!(source.getEntity() instanceof ServerPlayer)) {
            source.sendSuccess(() -> message, false);
        }
    }
}
