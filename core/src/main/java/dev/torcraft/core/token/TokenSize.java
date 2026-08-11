package dev.torcraft.core.token;

/**
 * Categoria de tamanho de um token, no espirito das categorias de sistemas d20.
 *
 * <p>Duas coisas diferentes saem daqui: quantas celulas a peca ocupa no tabuleiro
 * e quao grande ela e desenhada. Um Minusculo e um Medio ocupam uma celula cada,
 * mas nao tem o mesmo tamanho na mesa.
 */
public enum TokenSize {

    TINY(1, 0.5f),
    SMALL(1, 0.75f),
    MEDIUM(1, 1.0f),
    LARGE(2, 1.8f),
    HUGE(3, 2.7f),
    GARGANTUAN(4, 3.6f);

    private final int cells;
    private final float renderScale;

    TokenSize(int cells, float renderScale) {
        this.cells = cells;
        this.renderScale = renderScale;
    }

    /** Lado do quadrado que a peca ocupa, em celulas. */
    public int cells() {
        return cells;
    }

    /**
     * Multiplicador de escala do modelo.
     *
     * <p>Fica um pouco abaixo da contagem de celulas de proposito: um Grande
     * desenhado em 2.0 exatos encosta nas bordas e a peca vizinha parece colada.
     */
    public float renderScale() {
        return renderScale;
    }

    /** Tamanho padrao para um token novo. */
    public static TokenSize defaultSize() {
        return MEDIUM;
    }
}
