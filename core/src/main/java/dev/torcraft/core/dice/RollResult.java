package dev.torcraft.core.dice;

import java.util.List;
import java.util.StringJoiner;

/**
 * Resultado completo de uma rolagem, incluindo cada dado individual.
 *
 * <p>Guardar os dados soltos (e nao so o total) e o que permite mostrar
 * "[<b>20</b>, 7] + 3 = 30" na mesa em vez de um numero sem historia.
 *
 * @param expression a expressao original
 * @param total      soma final ja com sinais e modificadores
 * @param terms      um resultado por termo, na ordem em que foram escritos
 */
public record RollResult(String expression, int total, List<TermRoll> terms) {

    public RollResult {
        terms = List.copyOf(terms);
    }

    /** Todos os dados de todos os termos, na ordem. */
    public List<Die> allDice() {
        return terms.stream().flatMap(t -> t.dice().stream()).toList();
    }

    /**
     * Verdadeiro quando existe exatamente um d20 na expressao e ele saiu 20.
     *
     * <p>Deliberadamente restrito: um acerto critico so faz sentido quando ha um
     * unico dado de ataque. {@code 4d20} nao tem "o" d20.
     */
    public boolean isNatural20() {
        return singleD20().filter(Die::isMax).isPresent();
    }

    /** Mesma regra do {@link #isNatural20()}, para a falha critica. */
    public boolean isNatural1() {
        return singleD20().filter(Die::isMin).isPresent();
    }

    private java.util.Optional<Die> singleD20() {
        List<Die> d20s = allDice().stream().filter(d -> d.sides() == 20 && d.kept()).toList();
        return d20s.size() == 1 ? java.util.Optional.of(d20s.getFirst()) : java.util.Optional.empty();
    }

    /**
     * Detalhamento legivel, ex.: {@code [4, 5] + 3}.
     *
     * <p>Nao inclui o total: quem exibe decide como formatar o "= N", ja que no
     * jogo isso vai colorido e aqui nao ha como saber disso.
     */
    public String breakdown() {
        StringJoiner joiner = new StringJoiner(" ");
        for (int i = 0; i < terms.size(); i++) {
            TermRoll term = terms.get(i);
            // O primeiro termo positivo nao leva sinal; os demais sempre levam.
            if (i > 0 || term.negative()) {
                joiner.add(term.negative() ? "-" : "+");
            }
            joiner.add(term.describe());
        }
        return joiner.toString();
    }
}
