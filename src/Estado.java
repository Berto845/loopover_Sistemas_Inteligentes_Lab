import java.util.ArrayList;
import java.util.List;

/**
 * Estado del puzzle Loopover 4x4 representado como bitboard en un long sin
 * signo, junto con las acciones que lo transforman en otro estado.
 *
 * Cada casilla ocupa 4 bits: la casilla i (fila i/4, columna i%4) ocupa los
 * bits [i*4, i*4+3], quedando la casilla (0,0) en los bits mas bajos. El
 * estado resuelto vale 0xFEDCBA98_76543210L.
 *
 * Una accion es un movimiento encadenado codificado en 5 bits: los bits 0-1
 * son la fila, los bits 2-3 la columna y el bit 4 vale 1 si el signo es '+'.
 * Con '+' la fila se desplaza a la derecha y la columna hacia abajo; con '-',
 * hacia la izquierda y hacia arriba.
 *
 * TODO Tarea 1: implementar todos los metodos marcados con TODO.
 */
public final class Estado {

    public static final int LADO = 4;
    public static final int NUM_CASILLAS = LADO * LADO;
    public static final int BITS_POR_CASILLA = 4;
    public static final long MASCARA_FICHA = 15L;

    public static final int NUM_ACCIONES = 32;

    // El estado resuelto: ficha i en casilla i → nibble i = i
    private static final long BITBOARD_RESUELTO = 0xFEDCBA98_76543210L;

    // Bits de la codificacion de accion
    private static final int MASCARA_FILA_ACCION    = 0b00011;
    private static final int MASCARA_COLUMNA_ACCION = 0b01100;
    private static final int BIT_SIGNO_ACCION       = 0b10000;
    private static final int MASCARA_CODIGO_ACCION  = 0b11111;

    // Mascaras para operar filas y columnas del tablero
    private static final int  BITS_POR_FILA_TABLERO  = LADO * BITS_POR_CASILLA; // 16
    private static final long MASCARA_FILA_TABLERO   = 0xFFFFL;
    // Selecciona el nibble de columna 0 en cada una de las 4 filas
    private static final long MASCARA_COLUMNA_TABLERO = 0x000F000F000F000FL;

    /**
     * Tabla de 32 codigos de accion. Las primeras 16 entradas tienen signo '+',
     * las 16 siguientes signo '-'. Ya esta inicializada; no modificar.
     *
     * Formato de cada codigo (5 bits):
     *   bit  4  = signo (1 = '+')
     *   bits 3-2 = columna (0..3)
     *   bits 1-0 = fila    (0..3)
     */
    public static final int[] ACCIONES = new int[NUM_ACCIONES];

    static {
        for (int f = 0; f < LADO; f++) {
            for (int c = 0; c < LADO; c++) {
                int codigoBase = f | (c << 2);
                int posicion   = f * LADO + c;
                ACCIONES[posicion]               = codigoBase | BIT_SIGNO_ACCION; // signo '+'
                ACCIONES[NUM_CASILLAS + posicion] = codigoBase;                   // signo '-'
            }
        }
    }

    private final long bitboard;

    // -------------------------------------------------------------------------
    // Constructores — TODO Tarea 1
    // -------------------------------------------------------------------------

    /** Construye el estado directamente desde el bitboard (ya validado). */
    public Estado(long bitboard) {
        // DONE/IMPLEMENTADO: almacenar bitboard
        this.bitboard = bitboard;
    }

    /**
     * Construye el estado desde una cadena de 32 digitos decimales donde cada
     * par representa la ficha de una casilla (casilla 0 = par 0..1, etc.).
     * Ejemplo: "00010203040506070809101112131415" es el estado resuelto.
     */
    public Estado(String representacion) {
        // DONE/IMPLEMENTADO: validar longitud, parsear 16 pares de digitos, llamar a construirBitboard
        if (representacion == null || representacion.length() != NUM_CASILLAS * 2) {
            throw new IllegalArgumentException("La representacion debe tener longitud " + (NUM_CASILLAS * 2));
        }

        int[] fichas = new int[NUM_CASILLAS];
        for (int i = 0; i < NUM_CASILLAS; i++) {
            int index = i * 2;
            char c1 = representacion.charAt(index);
            char c2 = representacion.charAt(index + 1);

            if (!esDigito(c1) || !esDigito(c2)) {
                throw new IllegalArgumentException("Caracter no valido en la representacion: " + c1 + c2);
            }

            fichas[i] = (c1 - '0') * 10 + (c2 - '0');
        }
        this.bitboard = construirBitboard(fichas);
    }

    /**
     * Construye el estado desde un array de 16 fichas donde fichas[i] es la
     * ficha en la casilla i.
     */
    public Estado(int[] fichas) {
        // DONE/IMPLEMENTADO: validar longitud, llamar a construirBitboard
        if (fichas == null || fichas.length != NUM_CASILLAS) {
            throw new IllegalArgumentException("El array de fichas debe tener longitud " + NUM_CASILLAS);
        }
        this.bitboard = construirBitboard(fichas);
    }

    // -------------------------------------------------------------------------
    // Consultas — TODO Tarea 1
    // -------------------------------------------------------------------------

    /** Devuelve el bitboard interno (necesario para la tabla de visitados). */
    public long bitboard() {
        // DONE/IMPLEMENTADO: return bitboard
        return bitboard;
    }

    /**
     * Devuelve la ficha (0..15) que se encuentra en la casilla i.
     * Casilla i = fila i/4, columna i%4.
     * Operacion: (bitboard >>> (i * BITS_POR_CASILLA)) & MASCARA_FICHA
     */
    public int ficha(int casilla) {
        // DONE/IMPLEMENTADO
        comprobarCasilla(casilla);
        return (int) ((bitboard >>> (casilla * BITS_POR_CASILLA)) & MASCARA_FICHA);
    }

    /** Devuelve la ficha en la posicion (fila, columna). */
    public int ficha(int fila, int columna) {
        // DONE/IMPLEMENTADO: delegar a ficha(fila * LADO + columna)
        if (fila < 0 || fila >= LADO || columna < 0 || columna >= LADO) {
            throw new IllegalArgumentException("Fila o columna fuera de rango: (" + fila + ", " + columna + ")");
        }
        return ficha(fila * LADO + columna);
    }

    /** Devuelve true si el bitboard es igual al estado resuelto. */
    public boolean esResuelto() {
        // DONE/IMPLEMENTADO: comparar bitboard con BITBOARD_RESUELTO
        return bitboard == BITBOARD_RESUELTO;
    }

    // -------------------------------------------------------------------------
    // Sucesores — TODO Tarea 1
    // -------------------------------------------------------------------------

    /**
     * Devuelve la lista de 32 sucesores: uno por cada accion en ACCIONES[].
     * Cada sucesor tiene: la accion aplicada, el estado resultante y costo 1.0f.
     */
    public List<Sucesor> sucesores() {
        // DONE/IMPLEMENTADO: iterar ACCIONES[], crear new Sucesor(accion, aplicar(accion), 1.0f)
        List<Sucesor> sucesores = new ArrayList<>(NUM_ACCIONES);
        for (int accion : ACCIONES) {
            sucesores.add(new Sucesor(accion, aplicar(accion), 1.0f));
        }
        return sucesores;
    }

    // -------------------------------------------------------------------------
    // Aplicar acciones — TODO Tarea 1
    // -------------------------------------------------------------------------

    /**
     * Aplica la accion y devuelve el nuevo estado sin modificar este.
     * 1. Extraer fila y columna del codigo (bits 0-1 y 2-3).
     * 2. Extraer signo del bit 4.
     * 3. desplazarFila(bitboard, fila, positivo)
     * 4. desplazarColumna(resultado_anterior, columna, positivo)
     */
    public Estado aplicar(int accion) {
        // DONE/IMPLEMENTADO: validarAccion, extraer fila, columna y signo, llamar a desplazarFila y desplazarColumna
        validarAccion(accion);
        int fila = accion & MASCARA_FILA_ACCION;
        int columna = (accion & MASCARA_COLUMNA_ACCION) >> 2;
        boolean positivo = (accion & BIT_SIGNO_ACCION) != 0;

        long bitboardDesplazadoFila = desplazarFila(bitboard, fila, positivo);
        long bitboardDesplazadoColumna = desplazarColumna(bitboardDesplazadoFila, columna, positivo);
        
        Estado nuevoEstado = new Estado(bitboardDesplazadoColumna);
        return nuevoEstado;
    }

    // -------------------------------------------------------------------------
    // Utilidades de acciones — TODO Tarea 1
    // -------------------------------------------------------------------------

    /**
     * Convierte el codigo de accion en texto legible, por ejemplo "01+" o "33-".
     * Formato: digito_fila + digito_columna + signo.
     */
    public static String accionComoTexto(int accion) {
        // DONE/IMPLEMENTADO: validarAccion, extraer fila, columna y signo, construir string
        validarAccion(accion);
        int fila = accion & MASCARA_FILA_ACCION;
        int columna = (accion & MASCARA_COLUMNA_ACCION) >> 2;
        char signo = (accion & BIT_SIGNO_ACCION) != 0 ? '+' : '-';
        return "" + fila + columna + signo;
    }

    /**
     * Parsea una accion en formato texto ("01+", "33-", etc.) y devuelve su codigo.
     * Validar: longitud = 3, primer caracter = digito fila 0-3,
     *          segundo = digito columna 0-3, tercero = '+' o '-'.
     */
    public static int accionDesde(String representacion) {
        // DONE/IMPLEMENTADO: validar longitud, parsear caracteres, construir codigo
        if (representacion == null || representacion.length() != 3) {
            throw new IllegalArgumentException("Formato de accion invalido: " + representacion);
        }

        char fila = representacion.charAt(0);
        char columna = representacion.charAt(1);
        char signo = representacion.charAt(2);

        if (fila < '0' || fila > '3' || columna < '0' || columna > '3') {
            throw new IllegalArgumentException("Fila o columna invalida: " + representacion);
        }

        if (signo != '+' && signo != '-') {
            throw new IllegalArgumentException("Signo invalido: " + representacion);
        }
        int accion = (fila - '0') | ((columna - '0') << 2) | ((signo == '+') ? BIT_SIGNO_ACCION : 0);
        validarAccion(accion);
        return accion;
    }

    // -------------------------------------------------------------------------
    // equals, hashCode, toString — TODO Tarea 1
    // -------------------------------------------------------------------------

    @Override
    public boolean equals(Object obj) {
        // DONE/IMPLEMENTADO: comparar bitboard con instanceof Estado
        if (!(obj instanceof Estado)) {
            return false;
        }
        Estado otro = (Estado) obj;
        return this.bitboard == otro.bitboard;
    }

    @Override
    public int hashCode() {
        // DONE/IMPLEMENTADO: Long.hashCode(bitboard)
        return Long.hashCode(bitboard);
    }

    /**
     * Representacion de 32 digitos: cada casilla como dos digitos decimales,
     * empezando por la casilla 0.
     * Ejemplo del estado resuelto: "00010203040506070809101112131415"
     */
    @Override
    public String toString() {
        // DONE/IMPLEMENTADO: StringBuilder, para cada casilla i → ficha(i) con cero inicial si < 10
        StringBuilder sb = new StringBuilder(NUM_CASILLAS * 2);
        for (int i = 0; i < NUM_CASILLAS; i++) {
            int ficha = ficha(i);
            if (ficha < 10) {
                sb.append('0');
            }
            sb.append(ficha);
        }
        return sb.toString();
    }

    // =========================================================================
    // Metodos privados de ayuda — TODO Tarea 1
    // =========================================================================

    /**
     * Construye el bitboard a partir del array de fichas.
     * Para cada casilla i: resultado |= ((long) fichas[i]) << (i * BITS_POR_CASILLA)
     * Validar: sin duplicados, cada ficha en [0, NUM_CASILLAS).
     */
    private static long construirBitboard(int[] fichas) {
        // DONE/IMPLEMENTADO: validar fichas, sin duplicados, construir bitboard
        long resultado = 0L;
        boolean[] visto = new boolean[NUM_CASILLAS];

        for (int i = 0; i < fichas.length; i++) {
            int ficha = fichas[i];
            comprobarCasilla(ficha);

            if (visto[ficha]) {
                throw new IllegalArgumentException("Ficha duplicada: " + ficha);
            }
            
            visto[ficha] = true;
            resultado |= ((long) ficha) << (i * BITS_POR_CASILLA);
        }
        return resultado;
    }

    /**
     * Desplaza la fila indicada del bitboard una posicion a la derecha (positivo=true)
     * o a la izquierda (positivo=false), con retorno circular.
     *
     * La fila ocupa 16 bits a partir del bit (fila * 16).
     * Mascara de la fila:    MASCARA_FILA_TABLERO << (fila * 16)
     * Mascara del nibble de retorno: MASCARA_FICHA << (fila * 16)
     *
     * Desplazamiento derecha (positivo):
     *   rotada = ((extraida << 4) & mascaraFila) | ((extraida >>> 12) & mascaraRetorno)
     *
     * Desplazamiento izquierda (negativo):
     *   mascaraTope = mascaraRetorno << 12
     *   rotada = ((extraida >>> 4) & mascaraFila) | ((extraida << 12) & mascaraTope)
     */
    private static long desplazarFila(long bitboard, int fila, boolean positivo) {
        // DONE/IMPLEMENTADO: calcular offset, mascaraFila, mascaraRetorno, extraer fila, desplazar y combinar
        int offset = fila * BITS_POR_FILA_TABLERO;
        long mascaraFila = MASCARA_FILA_TABLERO << offset;
        long mascaraRetorno = MASCARA_FICHA << offset;

        long extraida = bitboard & mascaraFila;
        long rotada;

        if (positivo) {
            rotada = ((extraida << 4) & mascaraFila) | ((extraida >>> 12) & mascaraRetorno);
        } else {
            long mascaraTope = mascaraRetorno << 12;
            rotada = ((extraida >>> 4) & mascaraFila) | ((extraida << 12) & mascaraTope);
        }
        rotada = (bitboard & ~mascaraFila) | rotada;
        return rotada;
    }

    /**
     * Desplaza la columna indicada del bitboard una posicion hacia abajo (positivo=true)
     * o hacia arriba (positivo=false), con retorno circular.
     *
     * La columna ocupa 4 nibbles separados 16 bits entre si.
     * Mascara de la columna: MASCARA_COLUMNA_TABLERO << (columna * BITS_POR_CASILLA)
     * Mascara del nibble de retorno: MASCARA_FICHA << (columna * BITS_POR_CASILLA)
     *
     * Desplazamiento abajo (positivo):
     *   rotada = ((extraida << 16) & mascaraColumna) | ((extraida >>> 48) & mascaraRetorno)
     *
     * Desplazamiento arriba (negativo):
     *   mascaraSuperior = 0xF000000000000000L >>> (12 - columna * 4)
     *   rotada = ((extraida >>> 16) & mascaraColumna) | ((extraida << 48) & mascaraSuperior)
     */
    private static long desplazarColumna(long bitboard, int columna, boolean positivo) {
        // DONE/IMPLEMENTADO: calcular offset, mascaraColumna, mascaraRetorno, extraer columna, desplazar y combinar
        int offset = columna * BITS_POR_CASILLA;
        long mascaraColumna = MASCARA_COLUMNA_TABLERO << offset;
        long mascaraRetorno = MASCARA_FICHA << offset;

        long extraida = bitboard & mascaraColumna;
        long rotada;

        if (positivo) {
            rotada = ((extraida << 16) & mascaraColumna) | ((extraida >>> 48) & mascaraRetorno);
        } else {
            long mascaraSuperior = 0xF000000000000000L >>> (12 - columna * 4);
            rotada = ((extraida >>> 16) & mascaraColumna) | ((extraida << 48) & mascaraSuperior);
        }
        rotada = (bitboard & ~mascaraColumna) | rotada;
        return rotada;
    }

    private static void comprobarCasilla(int casilla) {
        if (casilla < 0 || casilla >= NUM_CASILLAS) {
            throw new IllegalArgumentException("Casilla fuera de rango: " + casilla);
        }
    }

    private static void validarAccion(int accion) {
        if (accion < 0 || accion > MASCARA_CODIGO_ACCION) {
            throw new IllegalArgumentException(
                    "La accion debe estar entre 0 y " + MASCARA_CODIGO_ACCION + ": " + accion);
        }
    }

    private static boolean esDigito(char caracter) {
        return caracter >= '0' && caracter <= '9';
    }
}
