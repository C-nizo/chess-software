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
        return requestState(match).thenApply(state -> state.map(match::update));
    }

    @Override
    public CompletableFuture<List<Destination>> destinationsFrom(Match match, Square square) {
        return service.findDestinations(match.session(), match.code(), square);
    }

    @Override
    public CompletableFuture<GameState> move(Match match, GameState seenState, Move move) {
        return service.move(match.session(), match.code(), move, seenState.version()).thenApply(match::update);
    }

    @Override
    public CompletableFuture<GameHistory> historyOf(Match match) {
        return service.findHistory(match.session(), match.code());
    }

    @Override
    public CompletableFuture<PlayerNames> namesIn(GameState state) {
        return service.aliasOf(state.white()).thenCombine(service.aliasOf(state.black()), PlayerNames::new);
    }

    private CompletableFuture<Optional<GameState>> requestState(Match match) {
        if (match.isWatching()) return findGameIfStarted(match);
        return match.latestState().isPresent() ? findGame(match) : startWhenReady(match);
    }

    private CompletableFuture<Optional<GameState>> findGame(Match match) {
        return service.findGame(match.session(), match.code()).thenApply(Optional::of);
    }

    private CompletableFuture<Optional<GameState>> findGameIfStarted(Match match) {
        return findGame(match).exceptionallyCompose(error -> ServiceException.failureOf(error) == Failure.GAME_NOT_FOUND
                ? CompletableFuture.completedFuture(Optional.empty())
                : CompletableFuture.failedFuture(error));
    }

    private CompletableFuture<Optional<GameState>> startWhenReady(Match match) {
        return service.findRoom(match.session(), match.code()).thenCompose(room -> room.isReady()
                ? service.startGame(match.session(), match.code()).thenApply(Optional::of)
                : CompletableFuture.completedFuture(Optional.empty()));
    }
}
