package negocio.partida;

/** Las jugadas que las reglas no permiten son parte del contrato de la fachada. */
public class PartidaException extends Exception {

    public enum Motivo {
        /** No hay una partida en curso. */
        NO_HAY_PARTIDA,
        /** El jugador no está en la partida (o ya la abandonó). */
        NO_ESTAS_EN_LA_PARTIDA,
        /** CU-03 A1: no es el turno de este jugador. */
        NO_ES_TU_TURNO,
        /** CU-03: ya lanzó el dado y le falta mover una ficha. */
        YA_LANZASTE,
        /** CU-03: quiere mover sin haber lanzado. */
        FALTA_LANZAR,
        /** CU-03 A3: esa ficha no se puede mover con lo que salió en el dado. */
        FICHA_NO_MOVIBLE,
        /** La partida ya tiene ganador. */
        PARTIDA_TERMINADA,
        /** El dado trae un valor fuera de 1 a 6. */
        DADO_INVALIDO,
        /** El bus de eventos no respondió a tiempo. */
        SIN_RESPUESTA
    }

    private final Motivo motivo;

    public PartidaException(Motivo motivo, String mensaje) {
        super(mensaje);
        this.motivo = motivo;
    }

    public Motivo getMotivo() {
        return motivo;
    }
}
