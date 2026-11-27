import java.io.IOException;
import java.util.function.LongToIntFunction;

/**
 * Heuristicas basadas en patrones de 8 piezas (PBD) para Loopover.
 *
 * Carga las tres pattern databases (pares, impares y el patron en L) desde los
 * recursos del classpath y expone funciones heuristicas admisibles como
 * LongToIntFunction (sobre el bitboard). La heuristica combinada PBD_8 devuelve
 * el maximo entre pares e impares; PBD_8_L anade el patron en L, que es el
 * maximo mas informativo y sigue siendo admisible.
 *
 * TODO Tarea 3: implementar el constructor y todos los metodos.
 */
public final class HeuristicasPBD {

    public static final String RECURSO_PARES   = "/pdb8.dat";
    public static final String RECURSO_IMPARES = "/pdb8_impares.dat";
    public static final String RECURSO_L       = "/pdbL.dat";

    /** Patron en L: la primera fila y la primera columna (7 piezas). */
    public static final int[] PIEZAS_L = {0, 1, 2, 3, 4, 8, 12};

    public enum Tipo {
        PARES_8,
        IMPARES_8,
        PBD_8,       // max(pares, impares) — admisible
        PBD_8_SUMA,  // pares + impares — NO admisible en Loopover
        PBD_8_L      // max(pares, impares, patron L) — admisible
    }

    private final PBD pares;
    private final PBD impares;
    private final PBD l;

    /**
     * Carga las tres PBD desde el classpath.
     * pares   = PBD.desdeRecurso(RECURSO_PARES,   0)
     * impares = PBD.desdeRecurso(RECURSO_IMPARES, 1)
     * l       = PBD.desdeRecurso(RECURSO_L, PIEZAS_L)
     * TODO: implementar.
     */
    public HeuristicasPBD() throws IOException {
        // DONE/IMPLEMENTADO: cargar las tres PBD desde el classpath
        this.pares = PBD.desdeRecurso(RECURSO_PARES, 0);
        this.impares = PBD.desdeRecurso(RECURSO_IMPARES, 1);
        this.l = PBD.desdeRecurso(RECURSO_L, PIEZAS_L);
    }

    /**
     * Devuelve la funcion heuristica indicada por el tipo.
     * TODO: implementar el switch sobre Tipo.
     */
    public LongToIntFunction funcion(Tipo tipo) {
        // DONE/IMPLEMENTADO: switch (tipo) { case PARES_8 → pares::valor; case IMPARES_8 → impares::valor;
        //       case PBD_8 → estado → Math.max(pares.valor(estado), impares.valor(estado));
        //       case PBD_8_SUMA → estado → pares.valor(estado) + impares.valor(estado); }
        switch (tipo) {
            case PARES_8:
                return pares::valor;
            case IMPARES_8:
                return impares::valor;
            case PBD_8:
                return estado -> Math.max(pares.valor(estado), impares.valor(estado));
            case PBD_8_SUMA:
                return estado -> pares.valor(estado) + impares.valor(estado);
            case PBD_8_L:
                return estado -> Math.max(Math.max(pares.valor(estado), impares.valor(estado)), l.valor(estado));
            default:
                throw new IllegalArgumentException("Tipo de heuristica no soportado: " + tipo);
        }
    }

    /** DONE/IMPLEMENTADO: return pares.valor(estado) */
    public int valorPares(Estado estado) {
        return pares.valor(estado);
    }

    /** DONE/IMPLEMENTADO: return impares.valor(estado) */
    public int valorImpares(Estado estado) {
        return impares.valor(estado);
    }

    /** max(pares, impares) — admisible. DONE/IMPLEMENTADO: implementar. */
    public int valorMaximo(Estado estado) {
        return Math.max(pares.valor(estado), impares.valor(estado));
    }

    /** pares + impares — NO admisible. DONE/IMPLEMENTADO: implementar. */
    public int valorSuma(Estado estado) {
        return pares.valor(estado) + impares.valor(estado);
    }

    /** patron en L. DONE/IMPLEMENTADO: return l.valor(estado) */
    public int valorL(Estado estado) {
        return l.valor(estado);
    }

    /** max(pares, impares, patron L) — admisible. DONE/IMPLEMENTADO: implementar. */
    public int valorMaximoConL(Estado estado) {
        return Math.max(Math.max(pares.valor(estado), impares.valor(estado)), l.valor(estado));
    }
}
