package dev.torcraft.core.dice;

/**
 * Fonte de aleatoriedade para rolagens.
 *
 * <p>O core nao conhece {@code RandomSource} do Minecraft nem {@code java.util.Random}.
 * Quem roda no servidor adapta a fonte autoritativa; os testes passam uma sequencia fixa.
 */
@FunctionalInterface
public interface DiceRandom {

    /**
     * Sorteia um valor entre 1 e {@code sides}, inclusivo nas duas pontas.
     *
     * @param sides numero de faces, sempre >= 1
     */
    int roll(int sides);
}
