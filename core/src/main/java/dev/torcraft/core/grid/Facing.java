package dev.torcraft.core.grid;

/**
 * As oito direcoes de mira no tabuleiro.
 *
 * <p>Oito e o suficiente: no grid, um cone apontado para 23 graus cobre as mesmas
 * celulas que um apontado para 45, entao mais precisao nao mudaria nada na mesa.
 */
public enum Facing {

    NORTH(0, -1),
    NORTH_EAST(1, -1),
    EAST(1, 0),
    SOUTH_EAST(1, 1),
    SOUTH(0, 1),
    SOUTH_WEST(-1, 1),
    WEST(-1, 0),
    NORTH_WEST(-1, -1);

    private final int dx;
    private final int dy;

    Facing(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    /** Comprimento do vetor: 1 nas cardeais, raiz de 2 nas diagonais. */
    public double length() {
        return Math.sqrt((double) dx * dx + (double) dy * dy);
    }

    /** A direcao oposta. */
    public Facing opposite() {
        Facing[] all = values();
        return all[(ordinal() + 4) % all.length];
    }

    /**
     * A direcao mais proxima de um vetor arbitrario, para converter o angulo da
     * cabeca do jogador em mira de magia.
     *
     * <p>Vetor nulo cai em {@link #NORTH}, que e o unico chute possivel sem direcao.
     */
    public static Facing nearest(double dx, double dy) {
        Facing best = NORTH;
        double bestDot = Double.NEGATIVE_INFINITY;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length == 0) {
            return NORTH;
        }
        for (Facing facing : values()) {
            double dot = (dx * facing.dx + dy * facing.dy) / (length * facing.length());
            if (dot > bestDot) {
                bestDot = dot;
                best = facing;
            }
        }
        return best;
    }
}
