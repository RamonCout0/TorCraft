package dev.torcraft.core.dice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Uma expressao de dados analisada, pronta para rolar quantas vezes for preciso.
 *
 * <p>Gramatica aceita:
 * <pre>
 *   expressao := termo (('+' | '-') termo)*
 *   termo     := conjunto | INTEIRO
 *   conjunto  := [INTEIRO] 'd' INTEIRO [manter]
 *   manter    := ('kh' | 'kl') [INTEIRO]
 * </pre>
 *
 * <p>Exemplos: {@code d20}, {@code 2d6+3}, {@code 4d6kh3}, {@code 2d20kh1+5}, {@code 1d8-1}.
 *
 * <p>O {@code kh}/{@code kl} existe porque vantagem e desvantagem sao rolagens de
 * "dois d20, fica o melhor" — sem isso o Mestre teria que rolar duas vezes e comparar na mao.
 *
 * <p>Instancias sao imutaveis e podem ser reaproveitadas entre rolagens.
 */
public final class DiceExpression {

    /** Tetos para uma expressao digitada no chat nao conseguir travar o servidor. */
    public static final int MAX_DICE_PER_POOL = 100;
    public static final int MAX_SIDES = 1000;
    public static final int MAX_TERMS = 20;

    private final List<Term> terms;
    private final String source;

    private DiceExpression(List<Term> terms, String source) {
        this.terms = List.copyOf(terms);
        this.source = source;
    }

    /**
     * Analisa uma expressao.
     *
     * @throws DiceParseException se a expressao for malformada ou estourar os limites
     */
    public static DiceExpression parse(String input) {
        if (input == null) {
            throw new DiceParseException("", -1, "expressao ausente");
        }
        return new Parser(input).parse();
    }

    /** Rola a expressao inteira usando a fonte informada. */
    public RollResult roll(DiceRandom random) {
        List<TermRoll> rolls = new ArrayList<>(terms.size());
        int total = 0;
        for (Term term : terms) {
            TermRoll roll = rollTerm(term, random);
            rolls.add(roll);
            total += roll.subtotal();
        }
        return new RollResult(source, total, rolls);
    }

    /** Menor total possivel. Serve para prever faixa de dano sem rolar. */
    public int minimum() {
        int total = 0;
        for (Term term : terms) {
            total += term.negative() ? -highMagnitude(term) : lowMagnitude(term);
        }
        return total;
    }

    /** Maior total possivel. */
    public int maximum() {
        int total = 0;
        for (Term term : terms) {
            total += term.negative() ? -lowMagnitude(term) : highMagnitude(term);
        }
        return total;
    }

    /** A expressao como foi escrita, sem espacos nas pontas. */
    public String source() {
        return source;
    }

    public List<Term> terms() {
        return terms;
    }

    @Override
    public String toString() {
        return source;
    }

    // ---------------------------------------------------------------- rolagem

    private static TermRoll rollTerm(Term term, DiceRandom random) {
        if (term instanceof Flat flat) {
            return new TermRoll(List.of(), flat.negative() ? -flat.value() : flat.value(), flat.negative());
        }

        Pool pool = (Pool) term;
        int[] values = new int[pool.count()];
        for (int i = 0; i < values.length; i++) {
            // Uma DiceRandom mal comportada nao pode virar dano fora da faixa.
            values[i] = Math.clamp(random.roll(pool.sides()), 1, pool.sides());
        }

        boolean[] kept = keepMask(values, pool.keep(), pool.keepAmount());

        List<Die> dice = new ArrayList<>(values.length);
        int sum = 0;
        for (int i = 0; i < values.length; i++) {
            dice.add(new Die(pool.sides(), values[i], kept[i]));
            if (kept[i]) {
                sum += values[i];
            }
        }
        return new TermRoll(dice, pool.negative() ? -sum : sum, pool.negative());
    }

    /** Marca quais indices entram na soma, preservando a ordem original da rolagem. */
    private static boolean[] keepMask(int[] values, Keep keep, int keepAmount) {
        boolean[] kept = new boolean[values.length];
        if (keep == Keep.ALL) {
            Arrays.fill(kept, true);
            return kept;
        }

        Integer[] order = new Integer[values.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Comparator<Integer> byValue = Comparator.comparingInt(i -> values[i]);
        Arrays.sort(order, keep == Keep.HIGHEST ? byValue.reversed() : byValue);

        for (int i = 0; i < keepAmount && i < order.length; i++) {
            kept[order[i]] = true;
        }
        return kept;
    }

    private static int lowMagnitude(Term term) {
        return term instanceof Flat flat ? flat.value() : ((Pool) term).keepAmount();
    }

    private static int highMagnitude(Term term) {
        if (term instanceof Flat flat) {
            return flat.value();
        }
        Pool pool = (Pool) term;
        return pool.keepAmount() * pool.sides();
    }

    // ------------------------------------------------------------------ tipos

    /** Como tratar os dados de um conjunto na hora de somar. */
    public enum Keep {
        /** Soma todos. */
        ALL,
        /** Fica com os maiores ({@code kh}) — vantagem. */
        HIGHEST,
        /** Fica com os menores ({@code kl}) — desvantagem. */
        LOWEST
    }

    /** Um termo da expressao. */
    public sealed interface Term permits Pool, Flat {
        /** Se o termo entra subtraindo. */
        boolean negative();
    }

    /** Um conjunto de dados, ex.: o {@code 4d6kh3}. */
    public record Pool(boolean negative, int count, int sides, Keep keep, int keepAmount) implements Term {
    }

    /** Um modificador constante, ex.: o {@code +3} de {@code 2d6+3}. */
    public record Flat(boolean negative, int value) implements Term {
    }

    // ---------------------------------------------------------------- analise

    private static final class Parser {

        private final String input;
        private int pos;

        Parser(String input) {
            this.input = input;
        }

        DiceExpression parse() {
            List<Term> terms = new ArrayList<>();

            skipSpaces();
            if (eof()) {
                throw error("expressao vazia");
            }

            // Um sinal solto na frente e valido: "-1d4" e uma penalidade.
            boolean negative = false;
            if (peek() == '+' || peek() == '-') {
                negative = peek() == '-';
                pos++;
            }
            terms.add(readTerm(negative));

            while (true) {
                skipSpaces();
                if (eof()) {
                    break;
                }
                char c = peek();
                if (c != '+' && c != '-') {
                    throw error("esperava '+' ou '-', encontrei '" + c + "'");
                }
                pos++;
                if (terms.size() >= MAX_TERMS) {
                    throw error("no maximo " + MAX_TERMS + " termos por expressao");
                }
                terms.add(readTerm(c == '-'));
            }

            return new DiceExpression(terms, input.trim());
        }

        private Term readTerm(boolean negative) {
            skipSpaces();
            Integer leading = readOptionalInt();
            skipSpaces();

            if (eof() || (peek() != 'd' && peek() != 'D')) {
                if (leading == null) {
                    throw error("esperava um numero ou um dado (ex.: 2d6)");
                }
                return new Flat(negative, leading);
            }
            pos++; // consome o 'd'
            skipSpaces();

            int count = leading == null ? 1 : leading;
            if (count < 1 || count > MAX_DICE_PER_POOL) {
                throw error("quantidade de dados deve ficar entre 1 e " + MAX_DICE_PER_POOL);
            }

            Integer sidesRead = readOptionalInt();
            if (sidesRead == null) {
                throw error("faltou o numero de faces depois do 'd'");
            }
            int sides = sidesRead;
            if (sides < 1 || sides > MAX_SIDES) {
                throw error("numero de faces deve ficar entre 1 e " + MAX_SIDES);
            }

            Keep keep = Keep.ALL;
            int keepAmount = count;

            skipSpaces();
            if (!eof() && Character.toLowerCase(peek()) == 'k') {
                pos++;
                if (eof()) {
                    throw error("depois de 'k' vem 'h' (manter maiores) ou 'l' (manter menores)");
                }
                char hl = Character.toLowerCase(peek());
                if (hl == 'h') {
                    keep = Keep.HIGHEST;
                } else if (hl == 'l') {
                    keep = Keep.LOWEST;
                } else {
                    throw error("esperava 'kh' ou 'kl', encontrei 'k" + peek() + "'");
                }
                pos++;

                // "kh" sozinho mantem um dado so, que e o caso de vantagem.
                Integer amount = readOptionalInt();
                keepAmount = amount == null ? 1 : amount;
                if (keepAmount < 1 || keepAmount > count) {
                    throw error("nao da para manter " + keepAmount + " de " + count + " dados");
                }
            }

            return new Pool(negative, count, sides, keep, keepAmount);
        }

        private Integer readOptionalInt() {
            int start = pos;
            long value = 0;
            while (!eof() && Character.isDigit(peek())) {
                value = value * 10 + (peek() - '0');
                if (value > 1_000_000L) {
                    throw error("numero grande demais");
                }
                pos++;
            }
            return pos == start ? null : (int) value;
        }

        private void skipSpaces() {
            while (!eof() && Character.isWhitespace(peek())) {
                pos++;
            }
        }

        private boolean eof() {
            return pos >= input.length();
        }

        private char peek() {
            return input.charAt(pos);
        }

        private DiceParseException error(String message) {
            return new DiceParseException(input, pos, message);
        }
    }
}
