import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * PBD (Pattern DataBase) para Loopover 4x4.
 *
 * Lee un fichero .dat y permite consultar, dado un tablero como bitboard, el
 * numero minimo de acciones para resolver el patron de las piezas rastreadas.
 *
 * Formato del fichero (binario, little-endian):
 *   [0..3]  uint32 = numero de entradas de la tabla
 *   [4..]   esa cantidad de bytes, cada uno la profundidad minima de un patron
 *
 * El patron es la lista de piezas rastreadas: la menor se fija en su propia
 * casilla normalizando el tablero, de modo que una tabla de n piezas indexa
 * P(15, n-1) patrones (32.432.400 para 8 piezas, 3.603.600 para 7).
 *
 * El indice de consulta es un indice denso de Lehmer biyectivo en [0, tamanno).
 *
 * TODO Tarea 3: implementar todos los metodos marcados con TODO.
 */
public final class PBD {

    /** P(15,7) = numero de estados del patron de 8 piezas tras normalizar. */
    public static final int TAMANNO = 32_432_400;

    // Coeficientes Lehmer: P(14,0)=1, P(14,1)=9, P(14,2)=90, ..., P(14,6)=2162160
    // COEFS[i] = producto descendente (14-i+1)*(14-i)*(...)*(14-6+1)
    static final int[] COEFS = {2_162_160, 154_440, 11_880, 990, 90, 9, 1};

    // Mascaras SWAR para busqueda de nibble por valor (localizarPieza)
    static final long MASCARA_UNOS = 0x1111111111111111L;
    static final long MASCARA_TOPS = 0x8888888888888888L;

    private final byte[] datos;   // tabla de profundidades
    private final int[] piezas;   // piezas rastreadas, en orden ascendente
    private final int[] resto;    // piezas[1..]: las que se indexan por Lehmer
    private final int[] coefs;    // coeficientes Lehmer, uno por pieza de resto
    private final int minimo;     // piezas[0]: fija en su propia casilla

    /**
     * Carga la PBD "cada dos piezas" desde un recurso del classpath
     * (p.ej. "/pdb8.dat" con minimo 0 o 1). Delega en la version con la lista de
     * piezas: {minimo, minimo+2, ..., minimo+14}.
     * TODO: construir el array y delegar.
     */
    public static PBD desdeRecurso(String nombreRecurso, int minimo) throws IOException {
        // DONE/IMPLEMENTADO
        int[] piezas = new int[8];
        for (int i = 0; i < 8; i++) {
            piezas[i] = minimo + 2 * i;
        }
        return desdeRecurso(nombreRecurso, piezas);
    }

    /**
     * Carga la PBD del patron indicado desde un recurso del classpath
     * (p.ej. "/pdbL.dat" con el patron en L {0,1,2,3,4,8,12}).
     * Usar: PBD.class.getResourceAsStream(nombreRecurso)
     * TODO: abrir stream, leer todos los bytes con readAllBytes(), delegar en PBD(byte[], int[]).
     */
    public static PBD desdeRecurso(String nombreRecurso, int[] piezas) throws IOException {
        // DONE/IMPLEMENTADO
        try (InputStream is = PBD.class.getResourceAsStream(nombreRecurso)) {
            if (is == null) {
                throw new IOException("Recurso no encontrado: " + nombreRecurso);
            }
            byte[] fichero = is.readAllBytes();
            return new PBD(fichero, piezas);
        }
    }

    /** Numero de entradas de la tabla. TODO: return datos.length */
    public int tamanno() {
        return datos.length;
    }

    /** Piezas rastreadas en orden ascendente. TODO: return piezas.clone() */
    public int[] piezas() {
        return piezas.clone();
    }

    /**
     * Constructor privado principal: valida el formato del fichero .dat e
     * inicializa datos[], piezas[], resto[], coefs[] y minimo.
     *
     * Validacion:
     *   - piezas: entre 2 y 10, sin repetir, en 0..15 (se ordenan)
     *   - tamanno = P(15, piezas.length - 1); completo.length == 4 + tamanno
     *   - Leer uint32 little-endian en bytes [0..3] y comparar con tamanno
     * Inicializacion:
     *   - datos = copia de completo[4..]
     *   - resto = piezas[1..]; coefs[i] = P(14-i, resto.length-1-i)
     */
    private PBD(byte[] completo, int[] piezas) throws IOException {
        if (piezas == null || piezas.length < 2 || piezas.length > 10) {
            throw new IllegalArgumentException("El número de piezas debe estar entre 2 y 10.");
        }
        int[] piezasOrdenadas = piezas.clone();
        Arrays.sort(piezasOrdenadas);
        for (int i = 0; i < piezasOrdenadas.length; i++) {
            if (piezasOrdenadas[i] < 0 || piezasOrdenadas[i] > 15) {
                throw new IllegalArgumentException("Pieza fuera de rango [0..15]: " + piezasOrdenadas[i]);
            }
            if (i > 0 && piezasOrdenadas[i] == piezasOrdenadas[i - 1]) {
                throw new IllegalArgumentException("Pieza repetida en el patrón: " + piezasOrdenadas[i]);
            }
        }

        int tamannoEsperado = 1;
        for (int i = 0; i < piezasOrdenadas.length - 1; i++) {
            tamannoEsperado *= (15 - i);
        }
        if (completo == null || completo.length != 4 + tamannoEsperado) {
            throw new IOException("Longitud de fichero PBD inválida: esperada " + (4 + tamannoEsperado));
        }

        long cabecera = (completo[0] & 0xFFL)
                | ((completo[1] & 0xFFL) << 8)
                | ((completo[2] & 0xFFL) << 16)
                | ((completo[3] & 0xFFL) << 24);
        if (cabecera != tamannoEsperado) {
            throw new IOException("Cabecera PBD inválida: esperada " + tamannoEsperado + ", leída " + cabecera);
        }

        this.piezas = piezasOrdenadas;
        this.minimo = piezasOrdenadas[0];
        this.resto = Arrays.copyOfRange(piezasOrdenadas, 1, piezasOrdenadas.length);
        this.datos = Arrays.copyOfRange(completo, 4, completo.length);
        this.coefs = new int[this.resto.length];
        for (int i = 0; i < this.resto.length; i++) {
            int coef = 1;
            int r = this.resto.length - 1 - i;
            for (int j = 0; j < r; j++) {
                coef *= (14 - i - j);
            }
            this.coefs[i] = coef;
        }
    }

    // =========================================================================
    // Consulta principal — TODO Tarea 3
    // =========================================================================

    /**
     * Devuelve el numero minimo de acciones para la configuracion del tablero.
     * Pasos: normalizar(tablero) → calcularIndice(normalizado) → datos[indice] & 0xFF
     */
    public int valor(long tablero) {
        // DONE/IMPLEMENTADO
        long normalizado = normalizar(tablero);
        int indice = calcularIndice(normalizado);
        return datos[indice] & 0xFF;
    }

    public int valor(Estado estado) {
        return valor(estado.bitboard());
    }

    // =========================================================================
    // Normalizacion — TODO Tarea 3
    // =========================================================================

    /**
     * Traslada el tablero para que la pieza minima quede en su casilla objetivo.
     * Calcular dr = (fila_objetivo - fila_actual + 4) % 4
     *         dc = (col_objetivo  - col_actual  + 4) % 4
     * Llamar a trasladar(e, dr, dc).
     */
    long normalizar(long e) {
        // DONE/IMPLEMENTADO
        int casilla = localizarPieza(e, minimo);
        int filaActual = casilla / 4;
        int colActual = casilla % 4;
        int filaObjetivo = minimo / 4;
        int colObjetivo = minimo % 4;
        int dr = (filaObjetivo - filaActual + 4) % 4;
        int dc = (colObjetivo - colActual + 4) % 4;
        return trasladar(e, dr, dc);
    }

    /**
     * Desplaza ciclicamente el tablero dr filas hacia abajo y dc columnas a la derecha.
     * Llamar rotarColumna(e, true) dr veces y rotarFila(e, true) dc veces.
     */
    private static long trasladar(long e, int dr, int dc) {
        for (int i = 0; i < dr; i++) {
            e = rotarColumna(e, true);
        }
        for (int i = 0; i < dc; i++) {
            e = rotarFila(e, true);
        }
        return e;
    }

    /** Rota todas las filas una celda a la derecha (derecha=true) o izquierda. */
    private static long rotarFila(long e, boolean derecha) {
        if (derecha) {
            return ((e & 0x0FFF0FFF0FFF0FFFL) << 4) | ((e & 0xF000F000F000F000L) >>> 12);
        } else {
            return ((e & 0xFFF0FFF0FFF0FFF0L) >>> 4) | ((e & 0x000F000F000F000FL) << 12);
        }
    }

    /** Rota todas las columnas una celda hacia abajo (abajo=true) o arriba. */
    private static long rotarColumna(long e, boolean abajo) {
        if (abajo) {
            return (e << 16) | (e >>> 48);
        } else {
            return (e >>> 16) | (e << 48);
        }
    }

    // =========================================================================
    // SWAR: localizar pieza por valor — TODO Tarea 3
    // =========================================================================

    /**
     * Localiza la casilla que contiene la pieza v usando SWAR sin bucle.
     *
     * Tecnica:
     *   long y = e ^ (MASCARA_UNOS * v)   // XOR: pone a 0 el nibble con valor v
     *   long anySet = (y | (y<<1) | (y<<2) | (y<<3)) & MASCARA_TOPS
     *   long zero   = (~anySet) & MASCARA_TOPS   // bit 3 del nibble 0 = el que buscamos
     *   return Long.numberOfTrailingZeros(zero) / 4
     */
    static int localizarPieza(long e, int v) {
        // DONE/IMPLEMENTADO
        long y = e ^ (MASCARA_UNOS * v);
        long anySet = (y | (y << 1) | (y << 2) | (y << 3)) & MASCARA_TOPS;
        long zero = (~anySet) & MASCARA_TOPS;
        return Long.numberOfTrailingZeros(zero) / 4;
    }

    // =========================================================================
    // Indice de Lehmer — TODO Tarea 3
    // =========================================================================

    /**
     * Posicion relativa de la celda entre las 15 casillas libres (sin la del minimo).
     * Si celda < minimo → return celda; si no → return celda - 1.
     */
    private int rangoLibre(int celda) {
        // DONE/IMPLEMENTADO
        if (celda < minimo) {
            return celda;
        } else {
            return celda - 1;
        }
    }

    /**
     * Calcula el indice de Lehmer del patron normalizado.
     *
     * Para cada pieza del array resto[] (en orden):
     *   celda = localizarPieza(e, resto[i])
     *   rango = rangoLibre(celda) - Integer.bitCount(usadas & ((1 << celda) - 1))
     *   idx  += rango * COEFS[i]
     *   usadas |= (1 << celda)
     *
     * "usadas" es un bitmask de las casillas ya procesadas; se usa para contar
     * cuantas casillas menores que la actual ya se usaron (inversiones de Lehmer).
     */
    int calcularIndice(long e) {
        // DONE/IMPLEMENTADO
        int idx = 0;
        int usadas = 0;
        for (int i = 0; i < resto.length; i++) {
            int casillaActual = localizarPieza(e, resto[i]);
            int rango = rangoLibre(casillaActual) - Integer.bitCount(usadas & ((1 << casillaActual) - 1));
            idx += rango * coefs[i];
            usadas |= (1 << casillaActual);

        }
        return idx;
    }
}
