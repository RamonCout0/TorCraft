package dev.torcraft.block;

import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Qual mesa cada jogador esta com uma peca na mao.
 *
 * <p>Existe para o comando {@code /torcraft peca} saber em qual {@link AdventureTableBlockEntity}
 * mexer sem precisar de argumento de posicao: o jogador so digita o comando com a peca
 * pega, igual a interacao de clique. Atualizado pelo proprio block entity ao pegar e
 * soltar uma peca.
 */
public final class TableRegistry {

    private static final Map<UUID, BlockPos> ACTIVE_TABLE = new ConcurrentHashMap<>();

    private TableRegistry() {
    }

    static void setActive(UUID player, BlockPos core) {
        ACTIVE_TABLE.put(player, core);
    }

    static void clearActive(UUID player) {
        ACTIVE_TABLE.remove(player);
    }

    public static Optional<BlockPos> activeTable(UUID player) {
        return Optional.ofNullable(ACTIVE_TABLE.get(player));
    }
}
