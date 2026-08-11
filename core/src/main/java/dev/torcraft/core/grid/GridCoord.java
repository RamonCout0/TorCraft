package dev.torcraft.core.grid;

/**
 * Uma celula do tabuleiro.
 *
 * <p>{@code x} cresce para leste e {@code y} cresce para o sul, igual a leitura
 * de um mapa impresso. A conversao para coordenadas do mundo fica na camada de
 * plataforma — aqui nao existe bloco nem direcao do Minecraft.
 */
public record GridCoord(int x, int y) {

    public GridCoord offset(int dx, int dy) {
        return new GridCoord(x + dx, y + dy);
    }

    /**
     * Distancia em celulas contando diagonal como 1.
     *
     * <p>E a regra da maioria dos sistemas d20 e a que o jogador enxerga quando
     * conta quadradinhos no tabuleiro.
     */
    public int chebyshev(GridCoord other) {
        return Math.max(Math.abs(x - other.x), Math.abs(y - other.y));
    }

    /** Distancia real, usada por areas circulares. */
    public double euclidean(GridCoord other) {
        double dx = x - other.x;
        double dy = y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
