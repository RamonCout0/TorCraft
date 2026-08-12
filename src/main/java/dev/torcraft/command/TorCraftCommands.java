package dev.torcraft.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.torcraft.TorCraft;
import dev.torcraft.block.AdventureTableBlockEntity;
import dev.torcraft.block.TableRegistry;
import dev.torcraft.core.dice.DiceExpression;
import dev.torcraft.core.dice.DiceParseException;
import dev.torcraft.core.dice.RollResult;
import dev.torcraft.core.token.TokenSize;
import dev.torcraft.util.Broadcast;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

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

    private static final SimpleCommandExceptionType ERROR_NO_TABLE =
            new SimpleCommandExceptionType(Component.translatable("message.torcraft.board.not_holding"));

    private TorCraftCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var pecaSizes = Commands.literal("tamanho");
        for (TokenSize size : TokenSize.values()) {
            pecaSizes.then(Commands.literal(sizeName(size)).executes(context -> resizeToken(context, size)));
        }

        event.getDispatcher().register(Commands.literal("torcraft")
                .then(Commands.literal("rolar")
                        .then(Commands.argument("expressao", StringArgumentType.greedyString())
                                .executes(TorCraftCommands::roll)))
                .then(Commands.literal("peca")
                        .then(pecaSizes)
                        .then(Commands.literal("cor")
                                .then(Commands.argument("hex", StringArgumentType.word())
                                        .executes(TorCraftCommands::recolorToken)))));
    }

    /** Nome pt-br usado no literal do comando; separado do nome do enum de proposito. */
    private static String sizeName(TokenSize size) {
        return switch (size) {
            case TINY -> "minusculo";
            case SMALL -> "pequeno";
            case MEDIUM -> "medio";
            case LARGE -> "grande";
            case HUGE -> "enorme";
            case GARGANTUAN -> "colossal";
        };
    }

    private static int resizeToken(CommandContext<CommandSourceStack> context, TokenSize size) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        AdventureTableBlockEntity table = activeTable(context.getSource());
        table.resizeHeld(player, size);
        return 1;
    }

    private static int recolorToken(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String hex = StringArgumentType.getString(context, "hex").replace("#", "");

        int color;
        try {
            color = Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            context.getSource().sendFailure(Component.translatable("message.torcraft.board.invalid_color", hex));
            return 0;
        }

        AdventureTableBlockEntity table = activeTable(context.getSource());
        table.recolorHeld(player, color);
        return 1;
    }

    /** A mesa onde o jogador esta com uma peca na mao agora, se houver. */
    private static AdventureTableBlockEntity activeTable(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<BlockPos> pos = TableRegistry.activeTable(player.getUUID());
        if (pos.isEmpty() || !(source.getLevel().getBlockEntity(pos.get()) instanceof AdventureTableBlockEntity table)) {
            throw ERROR_NO_TABLE.create();
        }
        return table;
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
        Broadcast.nearby(source.getLevel(), source.getPosition(), BROADCAST_RADIUS, message);

        // Console e bloco de comando nao estao no raio; ainda assim precisam do retorno.
        if (!(source.getEntity() instanceof ServerPlayer)) {
            source.sendSuccess(() -> message, false);
        }
    }
}
