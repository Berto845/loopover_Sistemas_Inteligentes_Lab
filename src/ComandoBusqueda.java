import java.util.concurrent.Callable;
import java.util.function.LongToIntFunction;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(
        name = "solve",
        description = "Resuelve un estado del puzzle Loopover mediante búsqueda y muestra la secuencia de acciones."
)
public class ComandoBusqueda implements Callable<Integer> {

    // No se usa mixinStandardHelpOptions: anadiria -h/--help y -h ya esta tomada
    // por la heuristica, asi que picocli descartaba el mixin entero y 'solve' se
    // quedaba sin ayuda (ni --help ni -V). Se declara --help a mano para
    // conservar -h como heuristica.
    @Option(names = "--help", usageHelp = true,
            description = "Muestra esta ayuda y sale.")
    private boolean ayuda;

    @Option(names = "-s", required = true, description = "Estado como secuencia de 32 digitos.")
    private String estado;

    @Option(names = {"-e", "--estrategia"},
            description = "Estrategia de búsqueda: PROFUNDIDAD, ANCHURA, COSTO_UNIFORME, VORAZ, A_ESTRELLA o A_ESTRELLA_ACOTADA. Por defecto A_ESTRELLA.")
    private Busqueda.Estrategia estrategia = Busqueda.Estrategia.A_ESTRELLA;

    @Option(names = {"-p", "--profundidad"}, description = "Profundidad máxima de búsqueda. Por defecto 1000.")
    private int profundidadMaxima = 1000;

    @Option(names = {"-c", "--capacidad"}, description = "Numero maximo de nodos del arbol en memoria (SMA*). Obligatorio para A_ESTRELLA_ACOTADA.")
    private Integer capacidad;
    @Option(names = {"-h", "--heuristica"},
            description = "Heurística para A_ESTRELLA: MANHATTAN (toroidal, por defecto, no admisible), CERO, MANHATTAN_ADMISIBLE, PARES_8, IMPARES_8 y PBD_8 (admisibles), PBD_8_SUMA (no admisible) y PERMUTACIONES (no admisible: su componente de orden puede sobreestimar, no garantiza óptimo). Con CERO la búsqueda explora en anchura; usa -m o -c para limitarla.")
    private Heuristica elegida = Heuristica.MANHATTAN;

    @Option(names = {"-m", "--max-visitados"},
            description = "Límite de estados visitados para abortar la búsqueda antes de quedarse sin memoria. 0 = ilimitado (por defecto).")
    private long maxVisitados = 0L;

    @Option(names = {"-v", "--verbose"}, description = "Muestra estadísticas de la búsqueda.")
    private boolean verbose;

    private enum Heuristica {
        MANHATTAN,
        CERO,
        PARES_8,
        IMPARES_8,
        PBD_8,
        PBD_8_SUMA,
        MANHATTAN_ADMISIBLE,
        PERMUTACIONES
    }

    @Override
    public Integer call() {
        Estado actual;
        try {
            actual = new Estado(estado);
        } catch (IllegalArgumentException e) {
            System.err.println("Error en el estado: " + e.getMessage());
            return 1;
        }
        if (actual.esResuelto()) {
            System.out.println("(ya resuelto)");
            return CommandLine.ExitCode.OK;
        }

        Busqueda busqueda;
        int maxNodosArbol = capacidad != null ? capacidad : 10_000_000;
        try {
            // La capacidad acota el arbol en cualquier estrategia (Frontera la
            // recibe siempre), asi que un valor no positivo se rechaza aqui y no
            // como excepcion sin capturar desde dentro de la busqueda.
            if (capacidad != null && capacidad < 1) {
                throw new IllegalArgumentException(
                        "El maximo de nodos del arbol (-c) debe ser >= 1: " + capacidad);
            }
            if (estrategia == Busqueda.Estrategia.A_ESTRELLA_ACOTADA && capacidad == null) {
                throw new IllegalArgumentException(
                        "A* acotada requiere indicar el maximo de nodos del arbol con -c");
            }
            LongToIntFunction heuristica = resolverHeuristica(elegida);
            busqueda = new Busqueda(actual, estrategia, profundidadMaxima,
                    maxNodosArbol, heuristica, maxVisitados);
        } catch (IllegalArgumentException | java.io.IOException e) {
            System.err.println("Error de configuración: " + e.getMessage());
            return 1;
        }

        Nodo solucion = busqueda.buscar();
        if (solucion == null) {
            if (busqueda.limiteVisitadosAlcanzado()) {
                System.err.println("Búsqueda abortada: se alcanzó el límite de "
                        + maxVisitados + " estados visitados. "
                        + "El espacio de estados 4x4 es enorme; reduce el problema, "
                        + "limita los nodos del arbol con -c o sube -m.");
            } else if (busqueda.limiteReexpansionesAlcanzado()) {
                System.err.println("Búsqueda acotada detenida: tras "
                        + busqueda.nodosExpandidos() + " nodos expandidos seguía "
                        + "reconstruyendo hijos podados sin encontrar solución. "
                        + "La memoria indicada con -c no basta para reconstruir los hijos "
                        + "expulsados; sube -c o reduce la profundidad.");
            } else if (busqueda.arbolLleno()) {
                // El arbol llego a su tope: la frontera no se agoto por -p, sino por
                // falta de memoria para retener las ramas necesarias.
                StringBuilder aviso = new StringBuilder("Búsqueda acotada sin solución: "
                        + "el árbol llegó a su tope de " + maxNodosArbol + " nodos y la "
                        + "frontera acabó agotándose, así que esa memoria no basta para "
                        + "retener un camino hasta la solución.");
                if (busqueda.profundidadAlcanzada()) {
                    aviso.append(" Además se alcanzó la profundidad máxima ")
                            .append(profundidadMaxima).append('.');
                }
                aviso.append(" Sube -c");
                if (busqueda.profundidadAlcanzada()) {
                    aviso.append(" o baja -p");
                }
                aviso.append(", y prueba una heurística más informativa.");
                System.err.println(aviso);
            } else if (busqueda.profundidadAlcanzada()) {
                System.err.println("No se encontró solución dentro del límite de profundidad "
                        + profundidadMaxima + ".");
            } else {
                System.err.println("La búsqueda agotó la frontera sin encontrar solución.");
            }
            return 1;
        }

        System.out.println(solucion.caminoComoTexto());

        if (verbose) {
            System.out.println("profundidad=" + solucion.profundidad()
                    + ", nodosExpandidos=" + busqueda.nodosExpandidos()
                    + ", estadosVisitados=" + busqueda.estadosVisitados()
                    + ", tiempo=" + busqueda.tiempoMs() + "ms");
        }
        return CommandLine.ExitCode.OK;
    }

    private static LongToIntFunction resolverHeuristica(Heuristica elegida)
            throws java.io.IOException {
        switch (elegida) {
            case MANHATTAN:
                return Heuristicas::heuristicaManhattanToroidal;
            case CERO:
                return bitboard -> 0;
            case MANHATTAN_ADMISIBLE:
                return Heuristicas::heuristicaManhattanAdmisible;
            case PERMUTACIONES:
                return Heuristicas::heuristicaPermutaciones;
            case PARES_8:
            case IMPARES_8:
            case PBD_8:
            case PBD_8_SUMA:
                return new HeuristicasPBD().funcion(
                        switch (elegida) {
                            case PARES_8 -> HeuristicasPBD.Tipo.PARES_8;
                            case IMPARES_8 -> HeuristicasPBD.Tipo.IMPARES_8;
                            case PBD_8_SUMA -> HeuristicasPBD.Tipo.PBD_8_SUMA;
                            default -> HeuristicasPBD.Tipo.PBD_8;
                        });
            default:
                throw new IllegalArgumentException("Heuristica no soportada: " + elegida);
        }
    }
}
