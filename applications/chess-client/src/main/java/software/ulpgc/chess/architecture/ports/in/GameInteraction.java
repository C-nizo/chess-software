package software.ulpgc.chess.architecture.ports.in;

import software.ulpgc.chess.architecture.model.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface GameInteraction {
    CompletableFuture<Optional<GameState>> refresh(Match match);
    CompletableFuture<List<Destination>> destinationsFrom(Match match, Square square);
    CompletableFuture<GameState> move(Match match, GameState seenState, Move move);
    CompletableFuture<GameHistory> historyOf(Match match);
    CompletableFuture<PlayerNames> namesIn(GameState state);
}
