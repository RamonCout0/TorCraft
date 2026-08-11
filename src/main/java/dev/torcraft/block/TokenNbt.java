package dev.torcraft.block;

import dev.torcraft.core.grid.GridCoord;
import dev.torcraft.core.token.Token;
import dev.torcraft.core.token.TokenSize;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Traducao entre {@link Token} e NBT.
 *
 * <p>Fica na camada de plataforma de proposito: o core nao conhece NBT, e e isso
 * que permite portar o motor para outra versao sem reescrever regra nenhuma.
 */
public final class TokenNbt {

    private static final String ID = "Id";
    private static final String NAME = "Name";
    private static final String X = "X";
    private static final String Y = "Y";
    private static final String COLOR = "Color";
    private static final String SIZE = "Size";
    private static final String OWNER = "Owner";

    private TokenNbt() {
    }

    public static CompoundTag save(Token token) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(ID, token.id());
        tag.putString(NAME, token.name());
        tag.putInt(X, token.position().x());
        tag.putInt(Y, token.position().y());
        tag.putInt(COLOR, token.color());
        tag.putString(SIZE, token.size().name().toLowerCase(Locale.ROOT));
        token.ownerId().ifPresent(owner -> tag.putUUID(OWNER, owner));
        return tag;
    }

    /**
     * Le um token.
     *
     * <p>Devolve vazio em vez de estourar: um save editado na mao ou vindo de uma
     * versao antiga nao pode derrubar o carregamento do mundo inteiro.
     */
    public static Optional<Token> load(CompoundTag tag) {
        if (!tag.hasUUID(ID)) {
            return Optional.empty();
        }
        TokenSize size = parseSize(tag.getString(SIZE));
        UUID owner = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        return Optional.of(new Token(
                tag.getUUID(ID),
                tag.getString(NAME),
                new GridCoord(tag.getInt(X), tag.getInt(Y)),
                tag.getInt(COLOR),
                size,
                owner));
    }

    public static ListTag saveAll(Collection<Token> tokens) {
        ListTag list = new ListTag();
        for (Token token : tokens) {
            list.add(save(token));
        }
        return list;
    }

    public static List<Token> loadAll(ListTag list) {
        List<Token> tokens = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            load(list.getCompound(i)).ifPresent(tokens::add);
        }
        return tokens;
    }

    /** Aceita a lista de tokens vinda de um tag ja lido, sem supor o tipo. */
    public static List<Token> loadAll(CompoundTag tag, String key) {
        return loadAll(tag.getList(key, Tag.TAG_COMPOUND));
    }

    private static TokenSize parseSize(String raw) {
        for (TokenSize size : TokenSize.values()) {
            if (size.name().equalsIgnoreCase(raw)) {
                return size;
            }
        }
        return TokenSize.defaultSize();
    }
}
