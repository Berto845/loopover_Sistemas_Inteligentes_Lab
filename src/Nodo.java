import java.util.Collections;
import java.util.Objects;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;

/**
 * Nodo del arbol de busqueda sobre el espacio de estados del puzzle Loopover.
 *
 * Cada nodo contiene un identificador unico creciente asignado al crearse, el
 * estado alcanzado, una referencia al nodo padre, el indice de la accion
 * aplicada al padre para generar este nodo, la profundidad (acciones desde la
 * raiz), el costo acumulado del camino y el valor asignado por la estrategia de
 * busqueda.
 *
 * La accion de un nodo se identifica por su indice 0..31 en Estado.ACCIONES,
 * no por su codigo de 5 bits: el indice 0 es "00+", el 1 es "01+", el 4 es
 * "10+", el 16 es "00-" y el 31 es "33-". El codigo de la accion i-ésima se
 * obtiene leyendo Estado.ACCIONES[i].
 *
 * La raiz se crea a partir de un estado sin padre ni accion. Un nodo hijo se
 * crea a partir de su padre, el indice de una accion y el costo de esa accion.
 *
 * TODO Tarea 2: implementar todos los metodos marcados con TODO.
 */
public final class Nodo implements Comparable<Nodo> {

    private static final int SIN_ACCION = -1;

    // El contador y el identificador son long: un int se desbordaria a los 2^31
    // nodos y los ids negativos alterarian el desempate de compareTo, que asume
    // que un nodo creado despues tiene un id mayor.
    private static long siguienteId = 0L;

    private final long id;
    private final long bitboard;      // el estado se guarda como bitboard, no como objeto
    private final Nodo padre;
    private final int indiceAccion;   // indice 0..31 de la accion en Estado.ACCIONES
    private final int profundidad;
    private final int costoAcumulado;
    private int heuristica;
    private int valor;
    // Para SMA* (Tarea 3):
    private int hijosPendientes;  // mascara de 32 bits, uno por accion; bit i a 1 =
                                  //   hijo pendiente de generar o de reconstruir
    private int hijosVivos;       // cuantos de esos 32 hijos estan ahora en el arbol
    private boolean expandido;

    /**
     * Constructor de la raiz: nodo sin padre ni accion.
     * - id = siguienteId++
     * - profundidad = 0, costoAcumulado = 0
     * - hijosPendientes = los 32 bits a 1, hijosVivos = 0, expandido = false
     */
    public Nodo(Estado estado) {
        if (estado == null) throw new IllegalArgumentException("El estado no puede ser nulo");
        // DONE/IMPLEMENTADO: inicializar todos los campos
        this.id = siguienteId++;
        this.bitboard = estado.bitboard();
        this.padre = null;
        this.indiceAccion = SIN_ACCION;
        this.profundidad = 0;
        this.costoAcumulado = 0;
        this.heuristica = 0;
        this.valor = 0;
        this.hijosPendientes = 0xFFFFFFFF; // todos los hijos pendientes
        this.hijosVivos = 0;
        this.expandido = false;
    }

    /**
     * Constructor de nodo hijo con costo de accion 1 (costo por defecto).
     * Delega en Nodo(padre, indiceAccion, 1).
     */
    public Nodo(Nodo padre, int indiceAccion) {
        // DONE/IMPLEMENTADO: this(padre, indiceAccion, 1)
        this(padre, indiceAccion, 1);
    }

    /**
     * Constructor de nodo hijo con costo de accion explicito.
     * - validar el indice (0..31)
     * - estado = padre.estado.aplicar(Estado.ACCIONES[indiceAccion])
     * - profundidad = padre.profundidad + 1
     * - costoAcumulado = padre.costoAcumulado + costoAccion
     * - hijosPendientes = los 32 bits a 1, hijosVivos = 0, expandido = false
     */
    public Nodo(Nodo padre, int indiceAccion, int costoAccion) {
        if (padre == null) throw new IllegalArgumentException("El padre no puede ser nulo");
        // DONE/IMPLEMENTADO: inicializar todos los campos
        validarIndice(indiceAccion);
        if(costoAccion < 0) {
            throw new IllegalArgumentException("Costo de accion no puede ser negativo: " + costoAccion);
        }
        
        this.id = siguienteId++;
        this.bitboard = padre.estado().aplicar(Estado.ACCIONES[indiceAccion]).bitboard();
        this.indiceAccion = indiceAccion;
        this.profundidad = padre.profundidad + 1;
        this.costoAcumulado = padre.costoAcumulado + costoAccion;
        this.hijosPendientes = 0xFFFFFFFF; // todos los hijos pendientes
        this.hijosVivos = 0;
        this.expandido = false;
        this.heuristica = 0;
        this.valor = 0;
        this.padre = padre;
    }

    public Estado estado() {
        // DONE/IMPLEMENTADO: return estado
        return new Estado(bitboard);
    }

    public Nodo padre() {
        // DONE/IMPLEMENTADO: return padre
        return padre;
    }

    /** Indice 0..31 de la accion aplicada al padre en Estado.ACCIONES. */
    public int accion() {
        // DONE/IMPLEMENTADO: return indiceAccion
        return indiceAccion;
    }

    public int profundidad() {
        // DONE/IMPLEMENTADO: return profundidad
        return profundidad;
    }

    public int costoAcumulado() {
        // DONE/IMPLEMENTADO: return costoAcumulado
        return costoAcumulado;
    }

    public void fijarHeuristica(int heuristica) { 
        // DONE/IMPLEMENTADO: fijar heuristica
        this.heuristica = heuristica;
    }

    public int valor() { 
        // DONE/IMPLEMENTADO: return valor
        return valor;
    }

    public void fijarValor(int valor) { 
        // DONE/IMPLEMENTADO: fijar valor
        this.valor = valor;
    }

    // Gestion de hijos para SMA* — TODO: Tarea 3
    public void marcarHijoGenerado(int indiceAccion) { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public void marcarHijoPodado(int indiceAccion) { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public int mascaraHijosPendientes() { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public boolean tieneHijosPendientes() { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public boolean tieneHijosVivos() { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public void marcarExpandido(){ throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public boolean necesitaReexpansion() { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public boolean agotado()    { throw new UnsupportedOperationException("TODO: Tarea 3"); }
    public void respaldarMinimo(int valor) { throw new UnsupportedOperationException("TODO: Tarea 3"); }

    public boolean esRaiz() {
        // DONE/IMPLEMENTADO: return padre == null
        return padre == null;
    }

    /**
     * Orden por valor ascendente; en caso de empate, por id ascendente (FIFO).
     * Integer.compare(this.valor, otro.valor); si == 0 → Long.compare(id, otro.id)
     * (el id es long para no desbordar en busquedas largas)
     */
    @Override
    public int compareTo(Nodo otro) {
        // DONE/IMPLEMENTADO: comparar por valor, y si son iguales, por id
        int valorCompare = Integer.compare(this.valor, otro.valor);
        if (valorCompare != 0) {
            return valorCompare;
        } else {
            return Long.compare(this.id, otro.id);
        }
    }

    /**
     * Recorre la cadena de padres desde este nodo hasta la raiz y devuelve
     * la lista en orden raiz → este nodo.
     */
    public ObjectList<Nodo> camino() {
        // DONE/IMPLEMENTADO: acumular en lista, Collections.reverse
        ObjectList<Nodo> camino = new ObjectArrayList<>();
        Nodo actual = this;
        while (actual != null) {
            camino.add(actual);
            actual = actual.padre;
        }
        Collections.reverse(camino);
        return camino;
    }

    public String caminoComoTexto() {
        // DONE/IMPLEMENTADO: construir texto a partir de camino()
        ObjectList<Nodo> camino = camino();
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < camino.size(); i++) {
            Nodo nodo = camino.get(i);
            sb.append(nodo.toString()); //PREGUNTAR SI ES NODO ENTERO O SOLO ACCION
            sb.append("\n");
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Dos nodos son iguales si coinciden en valor e identificador, la misma
     * condicion que la de compareTo() para valer 0. El guion detalla el contrato.
     */
    @Override
    public boolean equals(Object obj) {
        boolean sonIguales = false;
        if (this == obj) {
            sonIguales = true;
        } else if (obj instanceof Nodo) {
            Nodo otro = (Nodo) obj;
            sonIguales = (this.valor == otro.valor) && (this.id == otro.id);
        }
        return sonIguales;
    }

    /** Coherente con equals(). */
    @Override
    public int hashCode() {
        return Objects.hash(this.valor, this.id);
    }

    /**
     * Representacion textual del nodo, con el formato
     * "[id,padre,accion,estado,profundidad,coste,heuristica,valor]"; en la raiz,
     * el padre y la accion se sustituyen por "raiz" y "NoAccion".
     *
     * Se entrega ya implementado: el corrector compara la salida del programa
     * con la del jar de referencia, asi que este formato no puede variar (en los
     * hijos se ve el texto de la accion, no su indice).
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[").append(id);
        if (padre == null) {
            sb.append(",raiz,NoAccion");
        } else {
            sb.append(",").append(padre.id);
            sb.append(",").append(Estado.accionComoTexto(Estado.ACCIONES[indiceAccion]));
        }
        sb.append(",").append(new Estado(bitboard))
                .append(",").append(profundidad)
                .append(",").append(costoAcumulado)
                .append(",").append(heuristica)
                .append(",").append(valor)
                .append("]");
        return sb.toString();
    }

    /**
     * Comprueba que el indice de accion esta en 0..Estado.NUM_ACCIONES - 1.
     */
    private static void validarIndice(int indiceAccion) {
        // DONE/IMPLEMENTADO
        if (indiceAccion < 0 || indiceAccion >= Estado.NUM_ACCIONES) {
            throw new IllegalArgumentException("Indice de accion fuera de rango: " + indiceAccion);
        }
    }
}
