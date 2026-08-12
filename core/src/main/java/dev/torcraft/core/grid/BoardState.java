package dev.torcraft.core.grid;

import dev.torcraft.core.token.Token;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O tabuleiro de uma mesa: dimensoes e as pecas em cima dele.
 *
 * <p>Toda alteracao passa por aqui e devolve um {@link Result}. O servidor e quem
 * chama; o cliente so pede. Um pedido invalido vira uma recusa em vez de um
 * estado quebrado, e e por isso que a validacao mora no core e nao na tela.
 *
 * <p>Nao e thread-safe. E manipulado na thread do servidor.
 */
public final class BoardState {

    public static final int MIN_SIZE = 5;
    public static final int MAX_SIZE = 48;

    /** Teto de pecas por mesa, para uma mesa esquecida nao virar peso no save. */
    public static final int MAX_TOKENS = 256;

    /**
     * 12x12 sobre uma mesa fisica de 3 blocos da cerca de 25cm por celula — apertado,
     * mas ainda clicavel. Mais fino que isso e a diferenca de mira de um mouse tremido
     * ja pega a celula vizinha (foi exatamente o que aconteceu com 24x24).
     */
    public static final int DEFAULT_WIDTH = 12;
    public static final int DEFAULT_HEIGHT = 12;

    private int width;
    private int height;
    private final Map<UUID, Token> tokens = new LinkedHashMap<>();

    public BoardState() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    public BoardState(int width, int height) {
        this.width = Math.clamp(width, MIN_SIZE, MAX_SIZE);
        this.height = Math.clamp(height, MIN_SIZE, MAX_SIZE);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /**
     * Muda as dimensoes do tabuleiro.
     *
     * <p>Pecas que deixam de caber sao removidas e devolvidas, para quem chamou
     * conseguir avisar a mesa em vez de sumir com elas em silencio.
     */
    public List<Token> resize(int newWidth, int newHeight) {
        this.width = Math.clamp(newWidth, MIN_SIZE, MAX_SIZE);
        this.height = Math.clamp(newHeight, MIN_SIZE, MAX_SIZE);

        List<Token> dropped = new ArrayList<>();
        tokens.values().removeIf(token -> {
            if (fits(token)) {
                return false;
            }
            dropped.add(token);
            return true;
        });
        return dropped;
    }

    public boolean inBounds(GridCoord cell) {
        return cell.x() >= 0 && cell.x() < width && cell.y() >= 0 && cell.y() < height;
    }

    /** Se a peca inteira cabe no tabuleiro, e nao so o canto dela. */
    public boolean fits(Token token) {
        int span = token.size().cells();
        GridCoord origin = token.position();
        return inBounds(origin) && inBounds(origin.offset(span - 1, span - 1));
    }

    public Collection<Token> tokens() {
        return Collections.unmodifiableCollection(tokens.values());
    }

    public int tokenCount() {
        return tokens.size();
    }

    public Optional<Token> token(UUID id) {
        return Optional.ofNullable(tokens.get(id));
    }

    /** A peca que cobre a celula, se houver. */
    public Optional<Token> tokenAt(GridCoord cell) {
        return tokens.values().stream().filter(token -> token.occupies(cell)).findFirst();
    }

    /** Coloca uma peca nova. Falha se o espaco ja estiver tomado. */
    public Result place(Token token) {
        if (tokens.size() >= MAX_TOKENS) {
            return Result.BOARD_FULL;
        }
        if (!fits(token)) {
            return Result.OUT_OF_BOUNDS;
        }
        if (isBlocked(token, token.id())) {
            return Result.OCCUPIED;
        }
        tokens.put(token.id(), token);
        return Result.OK;
    }

    /**
     * Move uma peca ja existente.
     *
     * <p>Mover para a propria casa e sucesso: o cliente pode reenviar o mesmo
     * destino ao soltar a peca, e recusar isso pareceria um bug para o jogador.
     */
    public Result move(UUID id, GridCoord destination) {
        Token current = tokens.get(id);
        if (current == null) {
            return Result.UNKNOWN_TOKEN;
        }

        Token moved = current.movedTo(destination);
        if (!fits(moved)) {
            return Result.OUT_OF_BOUNDS;
        }
        // A propria peca nao conta como obstaculo do proprio movimento.
        if (isBlocked(moved, id)) {
            return Result.OCCUPIED;
        }

        tokens.put(id, moved);
        return Result.OK;
    }

    /** Substitui uma peca mantendo o id, para renomear ou trocar cor. */
    public Result replace(Token token) {
        if (!tokens.containsKey(token.id())) {
            return Result.UNKNOWN_TOKEN;
        }
        if (!fits(token)) {
            return Result.OUT_OF_BOUNDS;
        }
        if (isBlocked(token, token.id())) {
            return Result.OCCUPIED;
        }
        tokens.put(token.id(), token);
        return Result.OK;
    }

    public boolean remove(UUID id) {
        return tokens.remove(id) != null;
    }

    public void clear() {
        tokens.clear();
    }

    /** Recarrega o tabuleiro inteiro, usado ao ler do disco ou receber sync. */
    public void loadTokens(Collection<Token> incoming) {
        tokens.clear();
        for (Token token : incoming) {
            if (tokens.size() >= MAX_TOKENS) {
                break;
            }
            if (fits(token)) {
                tokens.put(token.id(), token);
            }
        }
    }

    /** Se alguma outra peca cobre qualquer celula do espaco pretendido. */
    private boolean isBlocked(Token candidate, UUID ignoring) {
        int span = candidate.size().cells();
        GridCoord origin = candidate.position();
        for (int dy = 0; dy < span; dy++) {
            for (int dx = 0; dx < span; dx++) {
                GridCoord cell = origin.offset(dx, dy);
                for (Token other : tokens.values()) {
                    if (!other.id().equals(ignoring) && other.occupies(cell)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Resultado de uma tentativa de alterar o tabuleiro. */
    public enum Result {
        OK,
        OUT_OF_BOUNDS,
        OCCUPIED,
        UNKNOWN_TOKEN,
        BOARD_FULL;

        public boolean ok() {
            return this == OK;
        }

        /** Chave de traducao correspondente, resolvida na camada de plataforma. */
        public String translationKey() {
            return "message.torcraft.board." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
