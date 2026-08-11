package dev.torcraft.core.grid;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaShapeTest {

    private static final GridCoord ORIGIN = new GridCoord(5, 5);

    @Test
    @DisplayName("quadrado cobre o bloco inteiro em volta da origem")
    void squareCoversFullBlock() {
        Set<GridCoord> cells = AreaShape.SQUARE.cells(ORIGIN, Facing.NORTH, 1);

        assertAll(
                () -> assertEquals(9, cells.size()),
                () -> assertTrue(cells.contains(ORIGIN)),
                () -> assertTrue(cells.contains(new GridCoord(4, 4))),
                () -> assertTrue(cells.contains(new GridCoord(6, 6)))
        );
    }

    @Test
    @DisplayName("explosao e redonda, entao a diagonal fica de fora no raio 1")
    void burstIsRound() {
        Set<GridCoord> cells = AreaShape.BURST.cells(ORIGIN, Facing.NORTH, 1);

        assertAll(
                () -> assertEquals(5, cells.size()),
                () -> assertTrue(cells.contains(ORIGIN)),
                () -> assertTrue(cells.contains(new GridCoord(5, 4))),
                // Diagonal esta a 1.41 celulas, fora de um raio 1.
                () -> assertFalse(cells.contains(new GridCoord(4, 4)))
        );
    }

    @Test
    @DisplayName("explosao de raio 2 pega a diagonal mas nao o joelho")
    void burstRadiusTwo() {
        Set<GridCoord> cells = AreaShape.BURST.cells(ORIGIN, Facing.NORTH, 2);

        assertAll(
                () -> assertEquals(13, cells.size()),
                () -> assertTrue(cells.contains(new GridCoord(4, 4))),
                () -> assertTrue(cells.contains(new GridCoord(5, 3))),
                // (2,1) esta a 2.24 celulas.
                () -> assertFalse(cells.contains(new GridCoord(7, 4)))
        );
    }

    @Test
    @DisplayName("reta anda uma celula por passo, inclusive na diagonal")
    void lineWalksOneCellPerStep() {
        Set<GridCoord> east = AreaShape.LINE.cells(ORIGIN, Facing.EAST, 3);
        Set<GridCoord> diagonal = AreaShape.LINE.cells(ORIGIN, Facing.NORTH_EAST, 2);

        assertAll(
                () -> assertEquals(Set.of(new GridCoord(6, 5), new GridCoord(7, 5), new GridCoord(8, 5)), east),
                () -> assertEquals(Set.of(new GridCoord(6, 4), new GridCoord(7, 3)), diagonal),
                // Quem conjura nao fica dentro da propria reta.
                () -> assertFalse(east.contains(ORIGIN))
        );
    }

    @Test
    @DisplayName("cone abre 45 graus para cada lado e nao inclui quem conjura")
    void coneOpensSymmetrically() {
        Set<GridCoord> cells = AreaShape.CONE.cells(ORIGIN, Facing.EAST, 2);

        assertAll(
                () -> assertFalse(cells.contains(ORIGIN)),
                () -> assertTrue(cells.contains(new GridCoord(6, 5))),
                () -> assertTrue(cells.contains(new GridCoord(7, 5))),
                // As duas bordas a 45 graus exatos precisam entrar, e simetricamente.
                () -> assertTrue(cells.contains(new GridCoord(6, 4))),
                () -> assertTrue(cells.contains(new GridCoord(6, 6))),
                () -> assertEquals(4, cells.size())
        );
    }

    @Test
    @DisplayName("cone nao vaza para tras")
    void coneNeverPointsBackwards() {
        Set<GridCoord> cells = AreaShape.CONE.cells(ORIGIN, Facing.EAST, 3);

        assertTrue(cells.stream().allMatch(cell -> cell.x() > ORIGIN.x()));
    }

    @Test
    @DisplayName("cones sao simetricos por rotacao dentro da mesma classe de direcao")
    void coneIsConsistentAcrossFacings() {
        // Cardeal e diagonal nao cobrem a mesma quantidade de celulas, e isso e
        // inerente ao grid: um cone de 90 graus a 45 pega mais quadradinhos.
        // O que precisa valer e a simetria entre rotacoes equivalentes.
        int cardinal = AreaShape.CONE.cells(ORIGIN, Facing.EAST, 3).size();
        int diagonal = AreaShape.CONE.cells(ORIGIN, Facing.NORTH_EAST, 3).size();

        for (Facing facing : Facing.values()) {
            int size = AreaShape.CONE.cells(ORIGIN, facing, 3).size();
            boolean isDiagonal = facing.dx() != 0 && facing.dy() != 0;
            assertEquals(isDiagonal ? diagonal : cardinal, size,
                    "cone para " + facing + " quebrou a simetria de rotacao");
        }

        assertAll(
                () -> assertTrue(cardinal > 0),
                () -> assertTrue(diagonal > 0)
        );
    }

    @Test
    @DisplayName("area e recortada na borda do tabuleiro")
    void clipsToBoard() {
        BoardState board = new BoardState(10, 10);
        GridCoord corner = new GridCoord(0, 0);

        Set<GridCoord> clipped = AreaShape.SQUARE.cellsWithin(corner, Facing.NORTH, 1, board);

        assertAll(
                () -> assertEquals(4, clipped.size()),
                () -> assertTrue(clipped.stream().allMatch(board::inBounds))
        );
    }

    @Test
    @DisplayName("tamanho absurdo e cortado no teto em vez de explodir a memoria")
    void clampsHugeSizes() {
        BoardState board = new BoardState(10, 10);

        Set<GridCoord> cells = AreaShape.SQUARE.cellsWithin(ORIGIN, Facing.NORTH, 10_000, board);

        assertTrue(cells.size() <= 100);
    }

    @Test
    @DisplayName("direcao mais proxima de um vetor arbitrario")
    void findsNearestFacing() {
        assertAll(
                () -> assertEquals(Facing.EAST, Facing.nearest(1, 0)),
                () -> assertEquals(Facing.EAST, Facing.nearest(10, 1)),
                () -> assertEquals(Facing.NORTH_EAST, Facing.nearest(1, -1)),
                () -> assertEquals(Facing.SOUTH, Facing.nearest(0, 5)),
                // Sem direcao nao ha o que apontar; o norte e o unico chute possivel.
                () -> assertEquals(Facing.NORTH, Facing.nearest(0, 0))
        );
    }

    @Test
    @DisplayName("distancias do grid")
    void measuresDistance() {
        GridCoord a = new GridCoord(0, 0);
        GridCoord b = new GridCoord(3, 4);

        assertAll(
                () -> assertEquals(4, a.chebyshev(b)),
                () -> assertEquals(5.0, a.euclidean(b), 1e-9),
                () -> assertEquals(1, a.chebyshev(new GridCoord(1, 1)))
        );
    }
}
