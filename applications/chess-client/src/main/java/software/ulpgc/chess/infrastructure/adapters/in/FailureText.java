package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.Failure;

class FailureText {
    private FailureText() {
    }

    static String of(Failure failure) {
        return switch (failure) {
            case INVALID_REQUEST -> "Revisa los datos: el alias necesita de 3 a 20 letras sin tilde, números o guiones, y la contraseña de 8 a 128 caracteres.";
            case INVALID_CREDENTIALS -> "El alias o la contraseña no son correctos.";
            case INVALID_SESSION -> "Tu sesión ya no es válida. Vuelve a entrar.";
            case INVALID_CODE -> "El código de sala tiene ocho letras y números, sin 0, O, 1 ni I.";
            case ALIAS_TAKEN -> "Ese alias ya está en uso. Elige otro.";
            case ROOM_NOT_FOUND -> "No existe ninguna sala con ese código.";
            case ROOM_NOT_READY -> "Todavía falta el segundo jugador.";
            case ROOM_FULL -> "La sala ya tiene dos jugadores. Puedes observar la partida.";
            case ALREADY_IN_ROOM -> "Ya estás en esa sala.";
            case GAME_NOT_FOUND -> "La partida todavía no ha empezado.";
            case GAME_FINISHED -> "La partida ya ha terminado.";
            case NOT_A_PARTICIPANT -> "Sólo pueden mover los dos jugadores.";
            case NOT_YOUR_TURN -> "Espera a tu turno.";
            case ILLEGAL_MOVE -> "Ese movimiento no es válido.";
            case VERSION_CONFLICT -> "La partida ha cambiado. Revisa el tablero y vuelve a mover.";
            case SERVICE_UNAVAILABLE -> "El servicio no está disponible en este momento.";
            case CONNECTION_FAILED -> "No hay conexión con el servidor.";
            case UNEXPECTED -> "Ha ocurrido un error inesperado.";
        };
    }
}
