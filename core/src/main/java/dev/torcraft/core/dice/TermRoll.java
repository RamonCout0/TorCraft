package dev.torcraft.core.dice;

import java.util.List;
import java.util.StringJoiner;

/**
 * Resultado de um termo isolado da expressao.
 *
 * @param dice     dados rolados; vazio num termo constante
 * @param subtotal contribuicao ao total, ja com o sinal aplicado
 * @param negative se o termo entrou subtraindo
 */
public record TermRoll(List<Die> dice, int subtotal, boolean negative) {

    public TermRoll {
        dice = List.copyOf(dice);
    }

    /** Termo constante, sem dados. */
    public boolean isFlat() {
        return dice.isEmpty();
    }

    /** Representacao do termo sem o sinal, ex.: {@code [4, 5]} ou {@code 3}. */
    public String describe() {
        if (isFlat()) {
            return Integer.toString(Math.abs(subtotal));
        }
        StringJoiner joiner = new StringJoiner(", ", "[", "]");
        for (Die die : dice) {
            // Dados descartados por kh/kl aparecem entre parenteses em vez de sumirem.
            joiner.add(die.kept() ? Integer.toString(die.value()) : "(" + die.value() + ")");
        }
        return joiner.toString();
    }
}
