package dev.torcraft.core.dice;

/** Expressao de dados malformada. A mensagem e voltada ao jogador, nao ao log. */
public class DiceParseException extends RuntimeException {

    private final String expression;
    private final int position;

    public DiceParseException(String expression, int position, String message) {
        super(message);
        this.expression = expression;
        this.position = position;
    }

    /** A expressao original, como o jogador digitou. */
    public String expression() {
        return expression;
    }

    /** Indice do caractere onde a leitura parou, ou -1 quando nao se aplica. */
    public int position() {
        return position;
    }
}
