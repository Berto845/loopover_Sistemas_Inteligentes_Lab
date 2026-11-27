import java.util.function.LongToIntFunction;

/**
 * Busqueda en espacio de estados con estrategias configurables y poda por
 * estados visitados.
 *
 * El mapa de visitados almacena el mejor valor visto para cada bitboard.
 * Al extraer un nodo de la frontera se poda si su estado ya esta registrado
 * con un valor igual o mejor; en caso contrario se registra y se expanden
 * todos sus sucesores.
 *
 * TODO Tarea 2: implementar buscar() y asignarValor() para estrategias
 *              no informadas (PROFUNDIDAD, ANCHURA, COSTO_UNIFORME).
 * TODO Tarea 3: completar asignarValor() para VORAZ, A_ESTRELLA, A_ESTRELLA_ACOTADA
 *              e implementar hacerSitio() para SMA*.
 */
public final class Busqueda {

    public enum Estrategia {
        PROFUNDIDAD,
        ANCHURA,
        COSTO_UNIFORME,
        VORAZ,
        A_ESTRELLA,
        A_ESTRELLA_ACOTADA
    }

    private static final int MAX_NODOS_POR_DEFECTO = 10_000_000;

    private final Estado estadoInicial;
    private final Estrategia estrategia;
    private final int profundidadMaxima;
    private final int maxNodosArbol;
    private final LongToIntFunction heuristica;
    private final long maxVisitados;

    private int nodosEnArbol;
    private int nodosExpandidos;
    private int estadosVisitados;
    private long tiempoMs;
    private boolean limiteVisitadosAlcanzado;
    private boolean limiteReexpansionesAlcanzado;
    private boolean profundidadAlcanzada;

    public Busqueda(Estado estadoInicial, Estrategia estrategia, int profundidadMaxima) {
        this(estadoInicial, estrategia, profundidadMaxima, MAX_NODOS_POR_DEFECTO,
                Heuristicas::heuristicaManhattanToroidal, 0L);
    }

    public Busqueda(Estado estadoInicial, Estrategia estrategia, int profundidadMaxima,
                    int maxNodosArbol) {
        this(estadoInicial, estrategia, profundidadMaxima, maxNodosArbol,
                Heuristicas::heuristicaManhattanToroidal);
    }

    public Busqueda(Estado estadoInicial, Estrategia estrategia, int profundidadMaxima,
                    int maxNodosArbol, LongToIntFunction heuristica) {
        this(estadoInicial, estrategia, profundidadMaxima, maxNodosArbol, heuristica, 0L);
    }

    public Busqueda(Estado estadoInicial, Estrategia estrategia, int profundidadMaxima,
                    int maxNodosArbol, LongToIntFunction heuristica, long maxVisitados) {
        if (estadoInicial == null) throw new IllegalArgumentException("El estado inicial no puede ser nulo");
        if (estrategia == null)    throw new IllegalArgumentException("La estrategia no puede ser nula");
        if (profundidadMaxima < 0) throw new IllegalArgumentException("La profundidad maxima debe ser >= 0: " + profundidadMaxima);
        if (estrategia == Estrategia.A_ESTRELLA_ACOTADA && maxNodosArbol < 1)
            throw new IllegalArgumentException("A* acotada requiere maximo de nodos del arbol >= 1");
        if (maxVisitados < 0) throw new IllegalArgumentException("El limite de visitados debe ser >= 0");
        this.estadoInicial    = estadoInicial;
        this.estrategia       = estrategia;
        this.profundidadMaxima = profundidadMaxima;
        this.maxNodosArbol    = maxNodosArbol;
        this.heuristica       = heuristica;
        this.maxVisitados     = maxVisitados;
    }

    /**
     * Ejecuta la busqueda y devuelve el nodo solucion, o null si no se encontro.
     */
    public Nodo buscar() {
        // DONE/IMPLEMENTADO: implementar el bucle de busqueda
        Frontera frontera = new Frontera(maxNodosArbol);
        Visitados visitados = new Visitados();

        long tiempoInicio = System.currentTimeMillis();
        Nodo raiz = new Nodo(estadoInicial);
        this.asignarValor(raiz);
        frontera.insertar(raiz);
        nodosEnArbol++;

        while(true) {

            if (frontera.vacia()) {
                return null;
            }
            Nodo actual = frontera.extraerMejor();

            if (actual.estado().esResuelto()) {
                tiempoMs = System.currentTimeMillis() - tiempoInicio;
                return actual;
            }

            if (actual.profundidad() == profundidadMaxima) {
                profundidadAlcanzada = true;
                continue;
            }

            if (!visitados.registrarSiMejor(actual.estado().bitboard(), actual.valor())) {
                continue;
            }
            estadosVisitados = visitados.tamano();

            if (maxVisitados > 0 && estadosVisitados >= maxVisitados) {
                limiteVisitadosAlcanzado = true;
                return null;
            }

           for (int i = 0; i < Estado.NUM_ACCIONES; i++) {
                nodosEnArbol++;
                Nodo hijo = new Nodo(actual, i);
                this.asignarValor(hijo);
                frontera.insertar(hijo);
            }
            nodosExpandidos++;
            
        }
    }

    public int nodosExpandidos() { return nodosExpandidos; }
    public int estadosVisitados() { return estadosVisitados; }
    public long tiempoMs() { return tiempoMs; }
    public boolean limiteVisitadosAlcanzado() { return limiteVisitadosAlcanzado; }
    public boolean limiteReexpansionesAlcanzado() { return limiteReexpansionesAlcanzado; }
    public boolean arbolLleno() { return nodosEnArbol >= maxNodosArbol; }
    public boolean profundidadAlcanzada() { return profundidadAlcanzada; }

    /**
     * Asigna el valor de ordenamiento del nodo segun la estrategia.
     */
    private void asignarValor(Nodo nodo) {
        switch (estrategia) {
            case PROFUNDIDAD    -> nodo.fijarValor(-nodo.profundidad());
            case ANCHURA        -> nodo.fijarValor(nodo.profundidad());
            case COSTO_UNIFORME -> nodo.fijarValor(nodo.costoAcumulado());
            case VORAZ -> {
                int h = heuristica.applyAsInt(nodo.estado().bitboard());
                nodo.fijarHeuristica(h);
                nodo.fijarValor(h);
            }
            case A_ESTRELLA, A_ESTRELLA_ACOTADA -> {
                int h = heuristica.applyAsInt(nodo.estado().bitboard());
                nodo.fijarHeuristica(h);
                nodo.fijarValor(nodo.costoAcumulado() + h);
            }
            default -> {}
        }
    }

    /**
     * Para SMA*: libera memoria expulsando una hoja descartable y devuelve true
     * si lo consiguio, false si no habia ninguna.
     *
     * TODO: implementar en Tarea 3.
     */
    private boolean hacerSitio(Frontera frontera) {
        // DONE/IMPLEMENTADO: implementar el metodo hacerSitio() para SMA*
        if (frontera.vacia()) return false;

        Nodo hoja = frontera.eliminarPeorHojaNoRaiz();
        if (hoja == null) return false;
        nodosEnArbol--;
        Nodo padre = hoja.padre();
        if (padre != null) {
            boolean mejora = hoja.valor() < padre.valor();
            padre.respaldarMinimo(hoja.valor());
            padre.marcarHijoPodado(hoja.accion());
            if (mejora && padre.tieneHijosPendientes() && !frontera.contiene(padre)) {
                frontera.insertar(padre);
            }
        }
        return true;
    }
}
