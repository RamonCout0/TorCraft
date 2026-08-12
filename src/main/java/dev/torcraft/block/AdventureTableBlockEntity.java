package dev.torcraft.block;

import dev.torcraft.core.grid.BoardState;
import dev.torcraft.core.grid.GridCoord;
import dev.torcraft.core.token.Token;
import dev.torcraft.core.token.TokenSize;
import dev.torcraft.registry.TCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * O estado de uma mesa: o tabuleiro, quem e o Mestre e quem esta com qual peca na mao.
 *
 * <p>Toda decisao roda no servidor. O cliente recebe o resultado e desenha; ele
 * nunca move uma peca por conta propria. Um pedido invalido volta como recusa,
 * e o tabuleiro do cliente continua igual ao do servidor.
 */
public class AdventureTableBlockEntity extends BlockEntity {

    /** Largura do holograma em blocos. Cobre quase toda a pegada 3x3, com uma margem para dar para ver a borda da mesa. */
    public static final double HOLOGRAM_SIZE = AdventureTableStructure.SIZE - 0.4;

    /** Altura do plano do holograma acima da base do bloco ancora. */
    public static final double HOLOGRAM_Y = 1.15;

    private static final String KEY_WIDTH = "Width";
    private static final String KEY_HEIGHT = "Height";
    private static final String KEY_TOKENS = "Tokens";
    private static final String KEY_MASTER = "Master";
    private static final String KEY_HELD = "Held";
    private static final String KEY_HELD_PLAYER = "Player";
    private static final String KEY_HELD_TOKEN = "Token";

    private final BoardState board = new BoardState();

    /** Quem colocou a mesa. Nulo quando a mesa apareceu por comando ou estrutura. */
    private UUID master;

    /**
     * Peca que cada jogador esta segurando.
     *
     * <p>Vai para o cliente (o jogador precisa ver o que pegou) mas nao vai para o
     * disco: ninguem deve voltar ao mundo com uma peca presa na mao de ontem.
     */
    private final Map<UUID, UUID> held = new HashMap<>();

    public AdventureTableBlockEntity(BlockPos pos, BlockState state) {
        super(TCBlockEntities.ADVENTURE_TABLE.get(), pos, state);
    }

    public BoardState board() {
        return board;
    }

    public void setMaster(UUID master) {
        this.master = master;
        setChanged();
    }

    public boolean isMaster(Player player) {
        // Sem Mestre registrado, a mesa e de todo mundo — melhor do que travar.
        return master == null || player.getUUID().equals(master) || player.hasPermissions(2);
    }

    /** A peca que o jogador esta segurando, se houver. */
    public Optional<UUID> heldBy(UUID player) {
        return Optional.ofNullable(held.get(player));
    }

    // ------------------------------------------------------------- interacao

    /**
     * Converte um ponto da face de cima de qualquer uma das 9 celulas fisicas na
     * celula correspondente do tabuleiro.
     *
     * <p>A pegada inteira (3x3 blocos, ancora no centro) tem N x N celulas de
     * tabuleiro: cada celula ocupa 1/N da pegada. Fica pequeno para mirar, e por
     * isso o holograma acima existe.
     */
    public GridCoord cellAt(Vec3 hit) {
        BlockPos pos = getBlockPos();
        double span = AdventureTableStructure.SIZE;
        double localX = hit.x - (pos.getX() - AdventureTableStructure.RADIUS);
        double localZ = hit.z - (pos.getZ() - AdventureTableStructure.RADIUS);
        int cx = Math.clamp((int) (localX / span * board.width()), 0, board.width() - 1);
        int cy = Math.clamp((int) (localZ / span * board.height()), 0, board.height() - 1);
        return new GridCoord(cx, cy);
    }

    /** Clique simples: pega a peca da celula, ou solta na celula a que ja estava na mao. */
    public void grabOrDrop(Player player, GridCoord cell) {
        UUID playerId = player.getUUID();
        UUID heldToken = held.get(playerId);

        if (heldToken != null) {
            BoardState.Result result = board.move(heldToken, cell);
            if (result.ok()) {
                held.remove(playerId);
                TableRegistry.clearActive(playerId);
                sync();
            } else {
                // A peca continua na mao: o jogador tenta outra casa sem perder o movimento.
                feedback(player, result.translationKey());
            }
            return;
        }

        Optional<Token> target = board.tokenAt(cell);
        if (target.isEmpty()) {
            feedback(player, "message.torcraft.board.empty_cell");
            return;
        }

        Token token = target.get();
        if (!token.isControlledBy(playerId, isMaster(player))) {
            player.displayClientMessage(
                    Component.translatable("message.torcraft.board.not_yours", token.name()), true);
            return;
        }

        held.put(playerId, token.id());
        TableRegistry.setActive(playerId, getBlockPos());
        player.displayClientMessage(
                Component.translatable("message.torcraft.board.grabbed", token.name()), true);
        sync();
    }

    /** Troca o tamanho da peca que o jogador esta segurando. */
    public void resizeHeld(Player player, TokenSize size) {
        withHeldToken(player, token -> board.replace(token.resized(size)));
    }

    /** Troca a cor da peca que o jogador esta segurando. */
    public void recolorHeld(Player player, int color) {
        withHeldToken(player, token -> board.replace(token.recolored(color)));
    }

    private void withHeldToken(Player player, Function<Token, BoardState.Result> mutation) {
        UUID tokenId = held.get(player.getUUID());
        if (tokenId == null) {
            feedback(player, "message.torcraft.board.not_holding");
            return;
        }
        Optional<Token> token = board.token(tokenId);
        if (token.isEmpty()) {
            feedback(player, "message.torcraft.board.unknown_token");
            return;
        }
        BoardState.Result result = mutation.apply(token.get());
        if (result.ok()) {
            sync();
        } else {
            feedback(player, result.translationKey());
        }
    }

    /** Clique agachado: cria uma peca na celula vazia, ou remove a que estiver la. */
    public void toggleToken(Player player, GridCoord cell) {
        Optional<Token> existing = board.tokenAt(cell);

        if (existing.isPresent()) {
            Token token = existing.get();
            if (!token.isControlledBy(player.getUUID(), isMaster(player))) {
                player.displayClientMessage(
                        Component.translatable("message.torcraft.board.not_yours", token.name()), true);
                return;
            }
            board.remove(token.id());
            // Ninguem pode ficar segurando uma peca que deixou de existir.
            held.entrySet().removeIf(entry -> {
                boolean holdingRemoved = entry.getValue().equals(token.id());
                if (holdingRemoved) {
                    TableRegistry.clearActive(entry.getKey());
                }
                return holdingRemoved;
            });
            sync();
            player.displayClientMessage(
                    Component.translatable("message.torcraft.board.removed", token.name()), true);
            return;
        }

        Token token = Token.create(
                player.getGameProfile().getName(),
                cell,
                colorFor(player),
                TokenSize.defaultSize(),
                player.getUUID());

        BoardState.Result result = board.place(token);
        if (result.ok()) {
            sync();
        } else {
            feedback(player, result.translationKey());
        }
    }

    private void feedback(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    /** Cor estavel por jogador, para as pecas de cada um serem reconheciveis. */
    private static int colorFor(Player player) {
        int hash = player.getUUID().hashCode();
        float hue = (hash & 0xFFFF) / 65535.0F;
        // Saturacao e brilho fixos: nenhuma peca sai preta nem lavada.
        return Mth.hsvToRgb(hue, 0.65F, 0.95F) & 0xFFFFFF;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---------------------------------------------------------- serializacao

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeBoard(tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        if (tag.contains(KEY_WIDTH)) {
            board.resize(tag.getInt(KEY_WIDTH), tag.getInt(KEY_HEIGHT));
        }
        board.loadTokens(TokenNbt.loadAll(tag, KEY_TOKENS));
        master = tag.hasUUID(KEY_MASTER) ? tag.getUUID(KEY_MASTER) : null;

        // "Held" so aparece no pacote de sync; ao ler do disco ele nao existe.
        held.clear();
        ListTag heldList = tag.getList(KEY_HELD, Tag.TAG_COMPOUND);
        for (int i = 0; i < heldList.size(); i++) {
            CompoundTag entry = heldList.getCompound(i);
            if (entry.hasUUID(KEY_HELD_PLAYER) && entry.hasUUID(KEY_HELD_TOKEN)) {
                held.put(entry.getUUID(KEY_HELD_PLAYER), entry.getUUID(KEY_HELD_TOKEN));
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeBoard(tag);

        ListTag heldList = new ListTag();
        held.forEach((playerId, tokenId) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID(KEY_HELD_PLAYER, playerId);
            entry.putUUID(KEY_HELD_TOKEN, tokenId);
            heldList.add(entry);
        });
        tag.put(KEY_HELD, heldList);

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void writeBoard(CompoundTag tag) {
        tag.putInt(KEY_WIDTH, board.width());
        tag.putInt(KEY_HEIGHT, board.height());
        tag.put(KEY_TOKENS, TokenNbt.saveAll(board.tokens()));
        if (master != null) {
            tag.putUUID(KEY_MASTER, master);
        }
    }

    /**
     * O holograma sobe acima do bloco, entao a caixa de render precisa acompanhar.
     *
     * <p>Sem isso a mesa some da tela assim que o bloco de 1x1 sai do campo de visao,
     * mesmo com o tabuleiro ainda aparecendo. Usada pelo {@link dev.torcraft.client.AdventureTableRenderer},
     * que e quem de fato declara a caixa de render pro NeoForge.
     */
    public AABB renderBoundingBox() {
        BlockPos pos = getBlockPos();
        double half = HOLOGRAM_SIZE / 2.0 + 0.5;
        return new AABB(
                pos.getX() + 0.5 - half, pos.getY(), pos.getZ() + 0.5 - half,
                pos.getX() + 0.5 + half, pos.getY() + HOLOGRAM_Y + 1.0, pos.getZ() + 0.5 + half);
    }
}
