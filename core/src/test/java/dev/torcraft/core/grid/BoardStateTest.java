package dev.torcraft.core.grid;

import dev.torcraft.core.token.Token;
import dev.torcraft.core.token.TokenSize;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardStateTest {

    private static Token tokenAt(int x, int y) {
        return tokenAt(x, y, TokenSize.MEDIUM);
    }

    private static Token tokenAt(int x, int y, TokenSize size) {
        return Token.create("Peca", new GridCoord(x, y), 0xFF0000, size, UUID.randomUUID());
    }

    @Test
    @DisplayName("colocar e mover uma peca")
    void placesAndMoves() {
        BoardState board = new BoardState(10, 10);
        Token token = tokenAt(2, 2);

        assertAll(
                () -> assertSame(BoardState.Result.OK, board.place(token)),
                () -> assertSame(BoardState.Result.OK, board.move(token.id(), new GridCoord(5, 7))),
                () -> assertEquals(new GridCoord(5, 7), board.token(token.id()).orElseThrow().position()),
                () -> assertEquals(1, board.tokenCount())
        );
    }

    @Test
    @DisplayName("mover para fora do tabuleiro e recusado e a peca nao sai do lugar")
    void rejectsOutOfBounds() {
        BoardState board = new BoardState(10, 10);
        Token token = tokenAt(2, 2);
        board.place(token);

        BoardState.Result result = board.move(token.id(), new GridCoord(10, 2));

        assertAll(
                () -> assertSame(BoardState.Result.OUT_OF_BOUNDS, result),
                () -> assertFalse(result.ok()),
                // O ponto de recusar em vez de corrigir: a peca continua onde estava.
                () -> assertEquals(new GridCoord(2, 2), board.token(token.id()).orElseThrow().position())
        );
    }

    @Test
    @DisplayName("duas pecas nao ocupam a mesma celula")
    void rejectsOccupiedCell() {
        BoardState board = new BoardState(10, 10);
        Token first = tokenAt(3, 3);
        Token second = tokenAt(4, 4);
        board.place(first);
        board.place(second);

        assertSame(BoardState.Result.OCCUPIED, board.move(second.id(), new GridCoord(3, 3)));
    }

    @Test
    @DisplayName("soltar a peca na propria casa nao e erro")
    void movingInPlaceSucceeds() {
        BoardState board = new BoardState(10, 10);
        Token token = tokenAt(3, 3);
        board.place(token);

        assertSame(BoardState.Result.OK, board.move(token.id(), new GridCoord(3, 3)));
    }

    @Test
    @DisplayName("peca grande ocupa o quadrado inteiro dela")
    void largeTokenSpansMultipleCells() {
        BoardState board = new BoardState(10, 10);
        Token big = tokenAt(4, 4, TokenSize.LARGE);
        board.place(big);

        assertAll(
                () -> assertTrue(board.tokenAt(new GridCoord(4, 4)).isPresent()),
                () -> assertTrue(board.tokenAt(new GridCoord(5, 5)).isPresent()),
                () -> assertTrue(board.tokenAt(new GridCoord(4, 5)).isPresent()),
                () -> assertFalse(board.tokenAt(new GridCoord(6, 6)).isPresent()),
                // Uma peca media nao encosta no corpo da grande.
                () -> assertSame(BoardState.Result.OCCUPIED, board.place(tokenAt(5, 4)))
        );
    }

    @Test
    @DisplayName("peca grande precisa caber inteira, nao so o canto")
    void largeTokenNeedsRoomForItsWholeFootprint() {
        BoardState board = new BoardState(10, 10);

        assertAll(
                () -> assertSame(BoardState.Result.OUT_OF_BOUNDS, board.place(tokenAt(9, 9, TokenSize.LARGE))),
                () -> assertSame(BoardState.Result.OK, board.place(tokenAt(8, 8, TokenSize.LARGE)))
        );
    }

    @Test
    @DisplayName("mover peca inexistente e recusado")
    void rejectsUnknownToken() {
        BoardState board = new BoardState(10, 10);

        assertSame(BoardState.Result.UNKNOWN_TOKEN, board.move(UUID.randomUUID(), new GridCoord(1, 1)));
    }

    @Test
    @DisplayName("encolher o tabuleiro devolve as pecas que nao cabem mais")
    void resizeReportsDroppedTokens() {
        BoardState board = new BoardState(20, 20);
        Token inside = tokenAt(1, 1);
        Token outside = tokenAt(15, 15);
        board.place(inside);
        board.place(outside);

        List<Token> dropped = board.resize(10, 10);

        assertAll(
                () -> assertEquals(1, dropped.size()),
                () -> assertEquals(outside.id(), dropped.getFirst().id()),
                () -> assertEquals(1, board.tokenCount()),
                () -> assertTrue(board.token(inside.id()).isPresent())
        );
    }

    @Test
    @DisplayName("dimensoes absurdas sao presas nos limites")
    void clampsDimensions() {
        assertAll(
                () -> assertEquals(BoardState.MIN_SIZE, new BoardState(1, 1).width()),
                () -> assertEquals(BoardState.MAX_SIZE, new BoardState(999, 999).height())
        );
    }

    @Test
    @DisplayName("carregar do disco descarta peca que nao cabe mais")
    void loadIgnoresUnfittingTokens() {
        BoardState board = new BoardState(10, 10);

        board.loadTokens(List.of(tokenAt(1, 1), tokenAt(50, 50)));

        assertEquals(1, board.tokenCount());
    }

    @Test
    @DisplayName("dono do token define quem pode arrastar")
    void ownershipControlsWhoCanDrag() {
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        Token owned = Token.create("Heroi", new GridCoord(1, 1), 0x00FF00, TokenSize.MEDIUM, owner);
        Token npc = Token.create("Goblin", new GridCoord(2, 2), 0x00FF00, TokenSize.MEDIUM, null);

        assertAll(
                () -> assertTrue(owned.isControlledBy(owner, false)),
                () -> assertFalse(owned.isControlledBy(stranger, false)),
                // O Mestre mexe em tudo.
                () -> assertTrue(owned.isControlledBy(stranger, true)),
                () -> assertTrue(npc.isMasterControlled()),
                () -> assertFalse(npc.isControlledBy(stranger, false))
        );
    }

    @Test
    @DisplayName("nome vindo do cliente e cortado no limite")
    void sanitizesTokenName() {
        Token token = Token.create("  " + "x".repeat(200) + "  ", new GridCoord(0, 0), 0x123456, TokenSize.MEDIUM, null);

        assertEquals(Token.MAX_NAME_LENGTH, token.name().length());
    }
}
