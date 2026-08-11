package dev.torcraft.core.dice;

/**
 * Um dado individual ja rolado.
 *
 * @param sides faces do dado
 * @param value resultado sorteado, entre 1 e {@code sides}
 * @param kept  se entrou na soma; um {@code kh} descarta dados sem escondê-los do jogador
 */
public record Die(int sides, int value, boolean kept) {

    /** Rolou o valor maximo da face. */
    public boolean isMax() {
        return value == sides;
    }

    /** Rolou 1. */
    public boolean isMin() {
        return value == 1;
    }
}
