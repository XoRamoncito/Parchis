package negocio.partida.impl;

import java.util.ArrayDeque;
import java.util.Deque;

/** Dado de prueba: da los valores indicados en orden; cuando se acaban, da 1. */
class DadoProgramado implements IDado {

    private final Deque<Integer> tiros = new ArrayDeque<>();

    DadoProgramado(int... valores) {
        for (int valor : valores) {
            tiros.add(valor);
        }
    }

    /** Agrega el valor que dará el siguiente tiro. */
    synchronized void poner(int valor) {
        tiros.add(valor);
    }

    @Override
    public synchronized int tirar() {
        Integer siguiente = tiros.poll();
        return siguiente == null ? 1 : siguiente;
    }
}
