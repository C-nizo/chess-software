package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

public class JsonServiceClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String baseUrl;

    public JsonServiceClient(HttpClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = baseUrl;
    }

    <T> Optional<T> get(String path, String token, int absentStatus, Class<T> type) {
        HttpResponse<String> response = send(requestTo(path, token));
        if (response.statusCode() == absentStatus) return Optional.empty();
        if (response.statusCode() != 200) throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        return Optional.of(parse(response.body(), type));
    }

    private HttpRequest requestTo(String path, String token) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + token)
                .timeout(TIMEOUT)
                .build();
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return gson.fromJson(body, type);
        } catch (JsonParseException e) {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        }
    }
}
