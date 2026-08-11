package dev.torcraft.core.dice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiceExpressionTest {

    /**
     * Fonte que devolve valores numa ordem fixa.
     *
     * <p>Estoura se a expressao pedir mais dados do que o teste previu — assim um
     * erro de contagem aparece como falha em vez de virar um numero plausivel.
     */
    private static DiceRandom sequence(int... values) {
        int[] cursor = {0};
        return sides -> {
            if (cursor[0] >= values.length) {
                throw new AssertionError("a expressao pediu mais dados do que o teste forneceu");
            }
            return values[cursor[0]++];
        };
    }

    @Test
    @DisplayName("soma dados e modificador")
    void rollsPoolPlusModifier() {
        RollResult result = DiceExpression.parse("2d6+3").roll(sequence(4, 5));

        assertAll(
                () -> assertEquals(12, result.total()),
                () -> assertEquals("[4, 5] + 3", result.breakdown()),
                () -> assertEquals("2d6+3", result.expression())
        );
    }

    @Test
    @DisplayName("d20 sem quantidade rola um dado so")
    void countDefaultsToOne() {
        RollResult result = DiceExpression.parse("d20").roll(sequence(17));

        assertEquals(17, result.total());
        assertEquals(1, result.allDice().size());
    }

    @Test
    @DisplayName("kh mantem os maiores e mostra os descartados")
    void keepHighestDropsLowest() {
        RollResult result = DiceExpression.parse("4d6kh3").roll(sequence(1, 6, 3, 5));

        assertAll(
                () -> assertEquals(14, result.total()),
                () -> assertEquals("[(1), 6, 3, 5]", result.breakdown()),
                () -> assertEquals(4, result.allDice().size())
        );
    }

    @Test
    @DisplayName("kl sozinho mantem um dado, que e a desvantagem")
    void keepLowestDefaultsToOneDie() {
        RollResult result = DiceExpression.parse("2d20kl").roll(sequence(18, 4));

        assertEquals(4, result.total());
    }

    @Test
    @DisplayName("kh sozinho mantem um dado, que e a vantagem")
    void keepHighestDefaultsToOneDie() {
        RollResult result = DiceExpression.parse("2d20kh+5").roll(sequence(9, 14));

        assertEquals(19, result.total());
    }

    @Test
    @DisplayName("termo negativo subtrai")
    void handlesNegativeTerms() {
        RollResult result = DiceExpression.parse("1d8-2").roll(sequence(8));

        assertEquals(6, result.total());
    }

    @Test
    @DisplayName("sinal na frente da expressao vale como penalidade")
    void handlesLeadingMinus() {
        RollResult result = DiceExpression.parse("-1d4").roll(sequence(3));

        assertEquals(-3, result.total());
    }

    @Test
    @DisplayName("espacos em qualquer lugar nao atrapalham")
    void toleratesWhitespace() {
        RollResult result = DiceExpression.parse("  2 d 6  +  3 ").roll(sequence(2, 2));

        assertEquals(7, result.total());
    }

    @Test
    @DisplayName("faixa minima e maxima sem rolar")
    void reportsRange() {
        DiceExpression simple = DiceExpression.parse("2d6+3");
        DiceExpression keeping = DiceExpression.parse("4d6kh3");
        DiceExpression negative = DiceExpression.parse("10-1d4");

        assertAll(
                () -> assertEquals(5, simple.minimum()),
                () -> assertEquals(15, simple.maximum()),
                () -> assertEquals(3, keeping.minimum()),
                () -> assertEquals(18, keeping.maximum()),
                () -> assertEquals(6, negative.minimum()),
                () -> assertEquals(9, negative.maximum())
        );
    }

    @Test
    @DisplayName("critico exige um unico d20 na expressao")
    void detectsCriticals() {
        RollResult natural20 = DiceExpression.parse("1d20+5").roll(sequence(20));
        RollResult natural1 = DiceExpression.parse("1d20+5").roll(sequence(1));
        RollResult twoD20s = DiceExpression.parse("2d20").roll(sequence(20, 20));
        RollResult advantage = DiceExpression.parse("2d20kh").roll(sequence(20, 3));

        assertAll(
                () -> assertTrue(natural20.isNatural20()),
                () -> assertFalse(natural20.isNatural1()),
                () -> assertTrue(natural1.isNatural1()),
                // Sem um d20 unico nao existe "o" dado de ataque.
                () -> assertFalse(twoD20s.isNatural20()),
                // Mas com vantagem so um dado conta, e ele foi 20.
                () -> assertTrue(advantage.isNatural20())
        );
    }

    @Test
    @DisplayName("a mesma expressao pode ser rolada varias vezes")
    void isReusable() {
        DiceExpression expression = DiceExpression.parse("1d6");

        assertEquals(3, expression.roll(sequence(3)).total());
        assertEquals(5, expression.roll(sequence(5)).total());
    }

    @Test
    @DisplayName("uma fonte fora da faixa nao vira dano invalido")
    void clampsMisbehavingRandom() {
        RollResult tooHigh = DiceExpression.parse("1d6").roll(sides -> 999);
        RollResult tooLow = DiceExpression.parse("1d6").roll(sides -> -4);

        assertEquals(6, tooHigh.total());
        assertEquals(1, tooLow.total());
    }

    @Test
    @DisplayName("expressoes malformadas viram erro legivel")
    void rejectsBadInput() {
        assertAll(
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("   ")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse(null)),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("abc")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("2d")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("2d6+")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("2d6 3")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("1d6kh9")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("2d6kx1"))
        );
    }

    @Test
    @DisplayName("limites protegem o servidor de expressao abusiva")
    void enforcesLimits() {
        assertAll(
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("200d6")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("1d5000")),
                () -> assertThrows(DiceParseException.class, () -> DiceExpression.parse("1d99999999999")),
                () -> assertThrows(DiceParseException.class,
                        () -> DiceExpression.parse("1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1"))
        );
    }
}
