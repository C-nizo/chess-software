package software.ulpgc.chess.infrastructure.adapters.out;

import java.util.List;

record StoredGame(String id, String white, String black, String createdAt, String initialPosition, List<String> moves) {
}
