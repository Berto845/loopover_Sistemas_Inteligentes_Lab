/**
 * Heuristicas admisibles para el puzzle Loopover 4x4 basadas en geometria toroidal.
 *
 * TODO Tarea 3: implementar las tres versiones que reciben el bitboard y sus
 * helpers privados. Las versiones que reciben un Estado ya estan escritas: solo
 * delegan en las del bitboard. Para leer una casilla del bitboard se usa
 * Estado.ficha(bitboard, casilla), sin construir un Estado.
 */
public final class Heuristicas {

    private Heuristicas() {}

    /** Version con Estado de {@link #heuristicaManhattanToroidal(long)}. */
    public static int heuristicaManhattanToroidal(Estado estado) {
        return heuristicaManhattanToroidal(estado.bitboard());
    }

    /**
     * Suma de distancias de Manhattan toroidales de cada ficha a su casilla objetivo.
     * Para la ficha v en casilla i: d_fila = min(|fi-fv|, 4-|fi-fv|), igual para columna.
     * No es admisible (una accion mueve 8 fichas) pero es informativa.
     * TODO: implementar.
     */
    public static int heuristicaManhattanToroidal(long bitboard) {
        // DONE/IMPLEMENTADO: iterar las 16 casillas con Estado.ficha(bitboard, casilla),
        //       calcular distancia toroidal de fila y columna, sumar
        int suma = 0;
        int ficha;
        int filaActual, colActual;
        int filaObjetivo, colObjetivo;
        int distFila, distCol;
        
        for (int i = 0; i < Estado.NUM_CASILLAS; i++) {
            ficha = (int) ((bitboard >>> (4 * i)) & 0xF);

            filaActual = i / Estado.LADO;
            colActual = i % Estado.LADO;

            filaObjetivo = ficha / Estado.LADO;
            colObjetivo = ficha % Estado.LADO;

            distFila = Math.min(Math.abs(filaActual - filaObjetivo), Estado.LADO - Math.abs(filaActual - filaObjetivo));
            distCol = Math.min(Math.abs(colActual - colObjetivo), Estado.LADO - Math.abs(colActual - colObjetivo));

            suma += distFila + distCol;
        }
        return suma;
    }

    /** Version con Estado de {@link #heuristicaManhattanAdmisible(long)}. */
    public static int heuristicaManhattanAdmisible(Estado estado) {
        return heuristicaManhattanAdmisible(estado.bitboard());
    }

    /**
     * Manhattan admisible: max(ceil(sumaFila/4), ceil(sumaCol/4)).
     * Una accion encadenada puede reducir a lo sumo 4 distancias de fila y 4 de columna.
     * Como ambas mejoras ocurren en la misma accion, la cota es el maximo de los dos cocientes.
     * TODO: implementar.
     */
    public static int heuristicaManhattanAdmisible(long bitboard) {
        // DONE/IMPLEMENTADO: acumular sumaFila y sumaCol (distancias toroidales de fila y columna por separado)
        //       return Math.max((sumaFila + LADO - 1) / LADO, (sumaCol + LADO - 1) / LADO)
        int sumaFila = 0, sumaCol = 0;
        int ficha;
        int filaActual, colActual;
        int filaObjetivo, colObjetivo;
        int distFila, distCol;

        for (int i = 0; i < Estado.NUM_CASILLAS; i++) {
            ficha = (int) ((bitboard >>> (4 * i)) & 0xF);

            filaActual = i / Estado.LADO;
            colActual = i % Estado.LADO;

            filaObjetivo = ficha / Estado.LADO;
            colObjetivo = ficha % Estado.LADO;

            distFila = Math.min(Math.abs(filaActual - filaObjetivo), Estado.LADO - Math.abs(filaActual - filaObjetivo));
            distCol = Math.min(Math.abs(colActual - colObjetivo), Estado.LADO - Math.abs(colActual - colObjetivo));
            
            sumaFila += distFila;
            sumaCol += distCol;
        }
        return Math.max((sumaFila + Estado.LADO - 1) / Estado.LADO, (sumaCol + Estado.LADO - 1) / Estado.LADO);
    }

    /** Version con Estado de {@link #heuristicaPermutaciones(long)}. */
    public static int heuristicaPermutaciones(Estado estado) {
        return heuristicaPermutaciones(estado.bitboard());
    }

    /**
     * Heuristica de permutaciones de filas y columnas (NO admisible).
     * Combina el coste posicional (llevar fichas a su fila/columna correcta) con el
     * coste de ordenacion interna (rotar fichas dentro de su fila/columna destino).
     * Toma el maximo de ambas componentes porque cada accion avanza fila y columna.
     *
     * OJO: el componente de orden NO es cota inferior (una pieza puede salir de su
     * linea y volver ya alineada), asi que la heuristica puede sobreestimar y NO
     * garantiza optimalidad en A*. Contraejemplo: 00011404120906071310150308050211
     * tiene optimo <= 7 y devuelve 8. Para optimalidad usar MANHATTAN_ADMISIBLE,
     * PARES_8, IMPARES_8 o PBD_8.
     * TODO: implementar.
     */
    public static int heuristicaPermutaciones(long bitboard) {
        // TODO: calcular posFilas, posCols, ordFilas (costeOrdenFilas), ordCols (costeOrdenColumnas)
        //       return Math.max(Math.max(posFilas, posCols), Math.max(ordFilas, ordCols))
        throw new UnsupportedOperationException("TODO: Tarea 3 - heuristicaPermutaciones");
    }

    // =========================================================================
    // Helpers privados para heuristicaPermutaciones — TODO Tarea 3
    // =========================================================================

    /** Coste de ordenar las piezas dentro de cada fila (NO es cota inferior, ver arriba). */
    private static int costeOrdenFilas(long bitboard) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }

    /** Coste de ordenar las piezas dentro de cada columna (NO es cota inferior, ver arriba). */
    private static int costeOrdenColumnas(long bitboard) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }

    /**
     * Minimas rotaciones de la fila dada para alinear las piezas homing con su columna objetivo.
     * Probar los 4 desplazamientos y elegir el que maximiza las piezas alineadas.
     */
    private static int minimoRotaciones(int[] fichas, int n, int fila, long bitboard) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }

    /** Minimas rotaciones de la columna dada para alinear las piezas homing con su fila objetivo. */
    private static int minimoRotacionesColumna(int[] fichas, int n, int col, long bitboard) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }

    /** Columna (0..3) donde se encuentra la pieza ficha en la fila dada. */
    private static int localizarEnFila(long bitboard, int fila, int ficha) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }

    /** Fila (0..3) donde se encuentra la pieza ficha en la columna dada. */
    private static int localizarEnColumna(long bitboard, int ficha, int col) {
        throw new UnsupportedOperationException("TODO: Tarea 3");
    }
}
