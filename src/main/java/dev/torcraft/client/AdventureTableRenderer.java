package dev.torcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.torcraft.block.AdventureTableBlockEntity;
import dev.torcraft.core.grid.BoardState;
import dev.torcraft.core.token.Token;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.UUID;

/**
 * Desenha o tabuleiro flutuando acima da mesa.
 *
 * <p>Tudo aqui e geometria pura: linhas para a grade e quadrados para as pecas.
 * Nenhuma textura envolvida, o que significa zero arquivo de arte para o mod
 * funcionar e nenhum atlas para conflitar com resource pack de modpack.
 */
public class AdventureTableRenderer implements BlockEntityRenderer<AdventureTableBlockEntity> {

    private static final float GRID_R = 0.45F;
    private static final float GRID_G = 0.80F;
    private static final float GRID_B = 1.00F;

    private static final float LINE_ALPHA = 0.30F;
    private static final float EDGE_ALPHA = 0.85F;

    /** As pecas ficam um fio acima do plano da grade para nao brigar com as linhas. */
    private static final float TOKEN_LIFT = 0.002F;

    /** A peca na mao sobe o suficiente para o jogador ver que a pegou. */
    private static final float HELD_LIFT = 0.08F;

    public AdventureTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AdventureTableBlockEntity table, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BoardState board = table.board();
        float size = (float) AdventureTableBlockEntity.HOLOGRAM_SIZE;
        float cellW = size / board.width();
        float cellH = size / board.height();

        poseStack.pushPose();
        // Origem no canto noroeste do tabuleiro, com o conjunto centrado sobre o bloco.
        poseStack.translate(0.5F - size / 2F, (float) AdventureTableBlockEntity.HOLOGRAM_Y, 0.5F - size / 2F);

        PoseStack.Pose pose = poseStack.last();
        drawGrid(pose, buffers.getBuffer(RenderType.lines()), board, size, cellW, cellH);
        drawTokens(pose, buffers.getBuffer(RenderType.debugQuads()), board, table, cellW, cellH);

        poseStack.popPose();
    }

    private static void drawGrid(PoseStack.Pose pose, VertexConsumer lines, BoardState board,
                                 float size, float cellW, float cellH) {
        Matrix4f matrix = pose.pose();

        for (int x = 0; x <= board.width(); x++) {
            float px = x * cellW;
            float alpha = (x == 0 || x == board.width()) ? EDGE_ALPHA : LINE_ALPHA;
            lines.addVertex(matrix, px, 0F, 0F).setColor(GRID_R, GRID_G, GRID_B, alpha).setNormal(pose, 0F, 0F, 1F);
            lines.addVertex(matrix, px, 0F, size).setColor(GRID_R, GRID_G, GRID_B, alpha).setNormal(pose, 0F, 0F, 1F);
        }

        for (int y = 0; y <= board.height(); y++) {
            float pz = y * cellH;
            float alpha = (y == 0 || y == board.height()) ? EDGE_ALPHA : LINE_ALPHA;
            lines.addVertex(matrix, 0F, 0F, pz).setColor(GRID_R, GRID_G, GRID_B, alpha).setNormal(pose, 1F, 0F, 0F);
            lines.addVertex(matrix, size, 0F, pz).setColor(GRID_R, GRID_G, GRID_B, alpha).setNormal(pose, 1F, 0F, 0F);
        }
    }

    private static void drawTokens(PoseStack.Pose pose, VertexConsumer quads, BoardState board,
                                   AdventureTableBlockEntity table, float cellW, float cellH) {
        Matrix4f matrix = pose.pose();
        UUID heldToken = heldByLocalPlayer(table);

        for (Token token : board.tokens()) {
            float span = token.size().cells();
            float centerX = (token.position().x() + span / 2F) * cellW;
            float centerZ = (token.position().y() + span / 2F) * cellH;

            float scale = token.size().renderScale();
            float halfX = cellW * scale / 2F;
            float halfZ = cellH * scale / 2F;

            int color = token.color();
            float r = ((color >> 16) & 0xFF) / 255F;
            float g = ((color >> 8) & 0xFF) / 255F;
            float b = (color & 0xFF) / 255F;

            boolean held = heldToken != null && heldToken.equals(token.id());
            float y = held ? HELD_LIFT : TOKEN_LIFT;
            float alpha = held ? 1.0F : 0.75F;

            quad(quads, matrix, centerX, y, centerZ, halfX, halfZ, r, g, b, alpha);
        }
    }

    /** A peca que o jogador desta tela pegou; as dos outros nao interessam aqui. */
    private static UUID heldByLocalPlayer(AdventureTableBlockEntity table) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? null : table.heldBy(player.getUUID()).orElse(null);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, float cx, float y, float cz,
                             float halfX, float halfZ, float r, float g, float b, float a) {
        consumer.addVertex(matrix, cx - halfX, y, cz - halfZ).setColor(r, g, b, a);
        consumer.addVertex(matrix, cx - halfX, y, cz + halfZ).setColor(r, g, b, a);
        consumer.addVertex(matrix, cx + halfX, y, cz + halfZ).setColor(r, g, b, a);
        consumer.addVertex(matrix, cx + halfX, y, cz - halfZ).setColor(r, g, b, a);
    }

    /** Um holograma de 2 blocos nao precisa aparecer de longe; 32 economiza quadro em pack pesado. */
    @Override
    public int getViewDistance() {
        return 32;
    }

    /** O holograma sobe acima do bloco de 1x1; sem isso a mesa some da tela cedo demais. */
    @Override
    public AABB getRenderBoundingBox(AdventureTableBlockEntity table) {
        return table.renderBoundingBox();
    }
}
