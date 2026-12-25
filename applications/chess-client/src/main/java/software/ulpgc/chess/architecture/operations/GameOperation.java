package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.in.GameInteraction;
import software.ulpgc.chess.architecture.ports.out.ChessService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class GameOperation implements GameInteraction {
    private final ChessService service;

    public GameOperation(ChessService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<Optional<GameState>> refresh(Match match) {
        return received(match).thenApply(state -> state.map(match::update));
    }

    @Override
    public CompletableFuture<List<Destination>> destinationsFrom(Match match, Square square) {
        return service.findDestinations(match.session(), match.code(), square);
    }

    @Override
    public CompletableFuture<GameState> move(Match match, Move move) {
        int version = match.latest().map(GameState::version).orElse(0);
        return service.move(match.session(), match.code(), move, version).thenApply(match::update);
    }

    @Override
    public CompletableFuture<List<Move>> movesOf(Match match) {
        return service.findMoves(match.session(), match.code());
    }

    @Override
    public CompletableFuture<PlayerNames> namesIn(GameState state) {
        return service.aliasOf(state.white()).thenCombine(service.aliasOf(state.black()), PlayerNames::new);
    }

    private CompletableFuture<Optional<GameState>> received(Match match) {
        if (match.isWatching()) return findStarted(match);
        return match.latest().isPresent() ? find(match) : startWhenReady(match);
    }

    private CompletableFuture<Optional<GameState>> find(Match match) {
        return service.findGame(match.session(), match.code()).thenApply(Optional::of);
    }

    private CompletableFuture<Optional<GameState>> findStarted(Match match) {
        return find(match).exceptionallyCompose(error -> ServiceException.failureOf(error) == Failure.GAME_NOT_FOUND
                ? CompletableFuture.completedFuture(Optional.empty())
                : CompletableFuture.failedFuture(error));
    }

    private CompletableFuture<Optional<GameState>> startWhenReady(Match match) {
        return service.findRoom(match.session(), match.code()).thenCompose(room -> room.isReady()
                ? service.startGame(match.session(), match.code()).thenApply(Optional::of)
                : CompletableFuture.completedFuture(Optional.empty()));
    }
}
