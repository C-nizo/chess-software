package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation.Input;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Promotion;
import software.ulpgc.chess.architecture.model.board.Square;

record MoveRequest(Move move, int expectedVersion) {

    static MoveRequest from(Input input) {
        try {
            return new MoveRequest(moveIn(input), Integer.parseInt(input.require("expectedVersion")));
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private static Move moveIn(Input input) {
        return new Move(
                Square.at(input.require("from")),
                Square.at(input.require("to")),
                input.get("promotion").map(Promotion::of)
        );
    }
}
