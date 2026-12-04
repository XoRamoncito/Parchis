package negocio.partida.impl;

import java.security.SecureRandom;
import java.util.Random;

/** El dado del juego: un valor al azar de 1 a 6. */
public class DadoAleatorio implements IDado {

    private final Random azar = new SecureRandom();

    @Override
    public int tirar() {
        return azar.nextInt(6) + 1;
    }
}
