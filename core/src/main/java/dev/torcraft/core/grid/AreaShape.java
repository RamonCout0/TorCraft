package dev.torcraft.core.grid;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * As formas de area que uma magia pode cobrir.
 *
 * <p>Cada forma resolve para um conjunto de celulas. Esse conjunto e a unica coisa
 * que o resto do mod precisa saber: o realce no grid, o alvo dos efeitos e o VFX
 * consomem todos a mesma lista.
 */
public enum AreaShape {

    /** Circulo com raio em celulas, centrado na origem. Inclui a origem. */
    BURST {
        @Override
        public Set<GridCoord> cells(GridCoord origin, Facing facing, int size) {
            Set<GridCoord> result = new LinkedHashSet<>();
            for (int dy = -size; dy <= size; dy++) {
                for (int dx = -size; dx <= size; dx++) {
                    GridCoord cell = origin.offset(dx, dy);
                    if (origin.euclidean(cell) <= size + EDGE_TOLERANCE) {
                        result.add(cell);
                    }
                }
            }
            return result;
        }
    },

    /** Quadrado de lado {@code 2 * size + 1}, centrado na origem. Inclui a origem. */
    SQUARE {
        @Override
        public Set<GridCoord> cells(GridCoord origin, Facing facing, int size) {
            Set<GridCoord> result = new LinkedHashSet<>();
            for (int dy = -size; dy <= size; dy++) {
                for (int dx = -size; dx <= size; dx++) {
                    result.add(origin.offset(dx, dy));
                }
            }
            return result;
        }
    },

    /**
     * Cone de 90 graus abrindo a partir da origem, com alcance {@code size}.
     *
     * <p>Nao inclui a celula de origem: quem conjura fica fora do proprio cone.
     */
    CONE {
        @Override
        public Set<GridCoord> cells(GridCoord origin, Facing facing, int size) {
            Set<GridCoord> result = new LinkedHashSet<>();
            double facingLength = facing.length();
            for (int dy = -size; dy <= size; dy++) {
                for (int dx = -size; dx <= size; dx++) {
                    if (dx == 0 && dy == 0) {
                        continue;
                    }
                    GridCoord cell = origin.offset(dx, dy);
                    if (origin.euclidean(cell) > size + EDGE_TOLERANCE) {
                        continue;
                    }
                    // Cosseno do angulo entre a celula e a mira; 45 graus para cada lado.
                    double cos = (dx * facing.dx() + dy * facing.dy())
                            / (Math.sqrt((double) dx * dx + (double) dy * dy) * facingLength);
                    if (cos >= COS_45 - EDGE_TOLERANCE) {
                        result.add(cell);
                    }
                }
            }
            return result;
        }
    },

    /**
     * Reta de {@code size} celulas saindo da origem na direcao da mira.
     *
     * <p>Nao inclui a celula de origem. Na diagonal, anda uma celula por passo —
     * mesma contagem que o jogador faz com o dedo no tabuleiro.
     */
    LINE {
        @Override
        public Set<GridCoord> cells(GridCoord origin, Facing facing, int size) {
            Set<GridCoord> result = new LinkedHashSet<>();
            for (int step = 1; step <= size; step++) {
                result.add(origin.offset(facing.dx() * step, facing.dy() * step));
            }
            return result;
        }
    };

    private static final double COS_45 = Math.sqrt(2) / 2;

    /** Margem para o ponto exatamente na borda nao cair fora por erro de ponto flutuante. */
    private static final double EDGE_TOLERANCE = 1e-9;

    /** Teto de tamanho, para uma magia de datapack malfeita nao gerar milhoes de celulas. */
    public static final int MAX_SIZE = 32;

    /**
     * As celulas cobertas por esta forma.
     *
     * @param origin de onde a area parte
     * @param facing direcao da mira; ignorado por {@link #BURST} e {@link #SQUARE}
     * @param size   raio ou alcance em celulas, limitado a {@link #MAX_SIZE}
     */
    public abstract Set<GridCoord> cells(GridCoord origin, Facing facing, int size);

    /** Resolve a area ja recortada ao tabuleiro, que e o que o jogo de fato usa. */
    public Set<GridCoord> cellsWithin(GridCoord origin, Facing facing, int size, BoardState board) {
        Set<GridCoord> result = new LinkedHashSet<>();
        for (GridCoord cell : cells(origin, facing, Math.clamp(size, 0, MAX_SIZE))) {
            if (board.inBounds(cell)) {
                result.add(cell);
            }
        }
        return result;
    }
}
