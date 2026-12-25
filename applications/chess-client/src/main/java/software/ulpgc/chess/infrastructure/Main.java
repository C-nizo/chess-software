package software.ulpgc.chess.infrastructure;

import software.ulpgc.chess.architecture.operations.AccessOperation;
import software.ulpgc.chess.architecture.operations.GameOperation;
import software.ulpgc.chess.architecture.operations.RoomOperation;
import software.ulpgc.chess.architecture.ports.out.ChessService;
import software.ulpgc.chess.infrastructure.adapters.in.ChessView;
import software.ulpgc.chess.infrastructure.adapters.out.HttpChessService;
import software.ulpgc.chess.infrastructure.adapters.out.JsonHttpClient;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.net.http.HttpClient;

public class Main {
    private static final int REFRESH_MILLIS = 1000;

    static void main(String[] args) {
        ChessService service = new HttpChessService(new JsonHttpClient(HttpClient.newHttpClient(), args[0]));
        SwingUtilities.invokeLater(() -> open(viewUsing(service)));
    }

    static ChessView viewUsing(ChessService service) {
        return new ChessView(new AccessOperation(service), new RoomOperation(service), new GameOperation(service), REFRESH_MILLIS);
    }

    private static void open(ChessView view) {
        JFrame window = new JFrame("Ajedrez");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(view);
        window.pack();
        window.setMinimumSize(new Dimension(820, 600));
        window.setLocationByPlatform(true);
        window.setVisible(true);
    }
}
