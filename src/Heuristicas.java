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
        // DONE/IMPLEMENTADO: calcular posFilas, posCols, ordFilas (costeOrdenFilas), ordCols (costeOrdenColumnas)
        //       return Math.max(Math.max(posFilas, posCols), Math.max(ordFilas, ordCols))
        int posFilas = 0, posCols = 0, ordFilas = 0, ordCols = 0;
        int ficha;
        int filaActual, colActual;
        int filaObjetivo, colObjetivo;
        int distFila, distCol;
        int sumaFila = 0, sumaCol = 0;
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
        posFilas = (sumaFila + Estado.LADO - 1) / Estado.LADO;
        posCols = (sumaCol + Estado.LADO - 1) / Estado.LADO;
       
        ordFilas = costeOrdenFilas(bitboard);
        ordCols = costeOrdenColumnas(bitboard);
        return Math.max(Math.max(posFilas, posCols), Math.max(ordFilas, ordCols));
    }

    // =========================================================================
    // Helpers privados para heuristicaPermutaciones — TODO Tarea 3
    // =========================================================================

    /** Coste de ordenar las piezas dentro de cada fila (NO es cota inferior, ver arriba). */
    private static int costeOrdenFilas(long bitboard) {
        int coste = 0;
        int[] fichas = new int[Estado.LADO];
        for (int fila = 0; fila < Estado.LADO; fila++) {
            int n = 0;
            for (int col = 0; col < Estado.LADO; col++) {
                int casilla = fila * Estado.LADO + col;
                int ficha = (int) ((bitboard >>> (4 * casilla)) & 0xF);
                if (ficha / Estado.LADO == fila) {
                    fichas[n++] = ficha;
                }
            }
            coste += minimoRotaciones(fichas, n, fila, bitboard);
        }
        return coste;
    }

    /** Coste de ordenar las piezas dentro de cada columna (NO es cota inferior, ver arriba). */
    private static int costeOrdenColumnas(long bitboard) {
        int coste = 0;
        int[] fichas = new int[Estado.LADO];
        for (int col = 0; col < Estado.LADO; col++) {
            int n = 0;
            for (int fila = 0; fila < Estado.LADO; fila++) {
                int casilla = fila * Estado.LADO + col;
                int ficha = (int) ((bitboard >>> (4 * casilla)) & 0xF);
                if (ficha % Estado.LADO == col) {
                    fichas[n++] = ficha;
                }
            }
            coste += minimoRotacionesColumna(fichas, n, col, bitboard);
        }
        return coste;
    }

    /**
     * Minimas rotaciones de la fila dada para alinear las piezas homing con su columna objetivo.
     * Probar los 4 desplazamientos y elegir el que maximiza las piezas alineadas.
     */
    private static int minimoRotaciones(int[] fichas, int n, int fila, long bitboard) {
        if (n == 0) return 0; // No hay fichas que alinear

        int maxAlineadas = -1;
        int mejorRotaciones = Integer.MAX_VALUE;

        for (int d = 0; d < Estado.LADO; d++) {
            int rotaciones = Math.min(d, Estado.LADO - d);
            int alineadas = 0;

            for (int i = 0; i < n; i++) {
                int colActual = localizarEnFila(bitboard, fila, fichas[i]);
                int colObjetivo = fichas[i] % Estado.LADO;
                int nuevaCol = (colActual + d) % Estado.LADO;
                if (nuevaCol == colObjetivo) {
                    alineadas++;
                }
            }

            if (alineadas > maxAlineadas || (alineadas == maxAlineadas && rotaciones < mejorRotaciones)) {
                maxAlineadas = alineadas;
                mejorRotaciones = rotaciones;
            }
        }

        return mejorRotaciones + (n - maxAlineadas);
    }

    /** Minimas rotaciones de la columna dada para alinear las piezas homing con su fila objetivo. */
    private static int minimoRotacionesColumna(int[] fichas, int n, int col, long bitboard) {
        if (n == 0) return 0; // No hay fichas que alinear

        int maxAlineadas = -1;
        int mejorRotaciones = Integer.MAX_VALUE;

        for (int d = 0; d < Estado.LADO; d++) {
            int rotaciones = Math.min(d, Estado.LADO - d);
            int alineadas = 0;

            for (int i = 0; i < n; i++) {
                int filaActual = localizarEnColumna(bitboard, fichas[i], col);
                int filaObjetivo = fichas[i] / Estado.LADO;
                int nuevaFila = (filaActual + d) % Estado.LADO;
                if (nuevaFila == filaObjetivo) {
                    alineadas++;
                }
            }

            if (alineadas > maxAlineadas || (alineadas == maxAlineadas && rotaciones < mejorRotaciones)) {
                maxAlineadas = alineadas;
                mejorRotaciones = rotaciones;
            }
        }

        return mejorRotaciones + (n - maxAlineadas);
    }

    /** Columna (0..3) donde se encuentra la pieza ficha en la fila dada. */
    private static int localizarEnFila(long bitboard, int fila, int ficha) {
        for (int col = 0; col < Estado.LADO; col++) {
            int casilla = fila * Estado.LADO + col;
            int fichaActual = (int) ((bitboard >>> (4 * casilla)) & 0xF);
            if (fichaActual == ficha) {
                return col;
            }
        }
        return -1; // Ficha no encontrada en la fila
    }

    /** Fila (0..3) donde se encuentra la pieza ficha en la columna dada. */
    private static int localizarEnColumna(long bitboard, int ficha, int col) {
        for (int fila = 0; fila < Estado.LADO; fila++) {
            int casilla = fila * Estado.LADO + col;
            int fichaActual = (int) ((bitboard >>> (4 * casilla)) & 0xF);
            if (fichaActual == ficha) {
                return fila;
            }
        }
        return -1; // Ficha no encontrada en la columna
    }
}
