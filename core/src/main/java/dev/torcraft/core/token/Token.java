package dev.torcraft.core.token;

import dev.torcraft.core.grid.GridCoord;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Uma peca no tabuleiro.
 *
 * <p>Imutavel: mover gera um token novo. Isso torna o estado do tabuleiro trivial
 * de comparar entre servidor e cliente, que e o que evita peca fantasma quando um
 * pacote chega fora de ordem.
 *
 * @param position canto noroeste da peca; tokens maiores crescem para leste e sul
 * @param color    cor no formato {@code 0xRRGGBB}
 * @param owner    quem controla a peca, ou {@code null} quando e do Mestre
 */
public record Token(UUID id, String name, GridCoord position, int color, TokenSize size, UUID owner) {

    /** Nomes vem do cliente; sem teto, um cliente modificado manda um megabyte. */
    public static final int MAX_NAME_LENGTH = 32;

    public Token {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(size, "size");
        name = sanitizeName(name);
        color &= 0xFFFFFF;
    }

    /** Cria um token novo na posicao dada, com id sorteado. */
    public static Token create(String name, GridCoord position, int color, TokenSize size, UUID owner) {
        return new Token(UUID.randomUUID(), name, position, color, size, owner);
    }

    public Token movedTo(GridCoord destination) {
        return new Token(id, name, destination, color, size, owner);
    }

    public Token renamed(String newName) {
        return new Token(id, newName, position, color, size, owner);
    }

    public Token resized(TokenSize newSize) {
        return new Token(id, name, position, color, newSize, owner);
    }

    public Token recolored(int newColor) {
        return new Token(id, name, position, newColor, size, owner);
    }

    /** Sem dono definido, a peca responde ao Mestre. */
    public boolean isMasterControlled() {
        return owner == null;
    }

    public Optional<UUID> ownerId() {
        return Optional.ofNullable(owner);
    }

    /** Se o jogador informado pode arrastar esta peca. */
    public boolean isControlledBy(UUID player, boolean isMaster) {
        return isMaster || player.equals(owner);
    }

    /** Se a peca cobre a celula, levando o tamanho em conta. */
    public boolean occupies(GridCoord cell) {
        int span = size.cells();
        return cell.x() >= position.x() && cell.x() < position.x() + span
                && cell.y() >= position.y() && cell.y() < position.y() + span;
    }

    private static String sanitizeName(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.strip();
        return trimmed.length() <= MAX_NAME_LENGTH ? trimmed : trimmed.substring(0, MAX_NAME_LENGTH);
    }
}
