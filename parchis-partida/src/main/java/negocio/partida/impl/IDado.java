package negocio.partida.impl;

/** De dónde sale el valor del dado. Lo tira solo la computadora del jugador en turno; el valor viaja en el evento. */
public interface IDado {

    /** Un valor de 1 a 6. */
    int tirar();
}
