package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class JsonHttpClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private final Gson gson = new Gson();
    private final HttpClient client;
    private final String baseUrl;

    public JsonHttpClient(HttpClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = baseUrl;
    }

    <T> CompletableFuture<T> send(String method, String path, String token, Class<T> type) {
        return send(request(method, path, BodyPublishers.noBody()).header("Authorization", "Bearer " + token), type);
    }

    <T> CompletableFuture<T> send(String method, String path, String token, Object body, Class<T> type) {
        return send(jsonRequest(method, path, body).header("Authorization", "Bearer " + token), type);
    }

    <T> CompletableFuture<T> sendPublic(String method, String path, Object body, Class<T> type) {
        return send(jsonRequest(method, path, body), type);
    }

    <T> CompletableFuture<T> getPublic(String path, Class<T> type) {
        return send(request("GET", path, BodyPublishers.noBody()), type);
    }

    private HttpRequest.Builder request(String method, String path, BodyPublisher body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).method(method, body).timeout(TIMEOUT);
    }

    private HttpRequest.Builder jsonRequest(String method, String path, Object body) {
        return request(method, path, BodyPublishers.ofString(gson.toJson(body))).header("Content-Type", "application/json");
    }

    private <T> CompletableFuture<T> send(HttpRequest.Builder request, Class<T> type) {
        return client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString())
                .exceptionally(error -> {
                    throw new CompletionException(new ServiceException(Failure.CONNECTION_FAILED));
                })
                .thenApply(response -> read(response, type));
    }

    private <T> T read(HttpResponse<String> response, Class<T> type) {
        if (response.statusCode() / 100 != 2) throw new ServiceException(failureIn(response));
        return parse(response.body(), type);
    }

    private Failure failureIn(HttpResponse<String> response) {
        if (response.statusCode() == 502 || response.statusCode() == 504) return Failure.SERVICE_UNAVAILABLE;
        ErrorResponse error = parse(response.body(), ErrorResponse.class);
        return error == null ? Failure.UNEXPECTED : Failure.of(error.error());
    }

    private <T> T parse(String body, Class<T> type) {
        try {
            return gson.fromJson(body, type);
        } catch (JsonParseException e) {
            throw new ServiceException(Failure.UNEXPECTED);
        }
    }

    private record ErrorResponse(String error) {
    }
}
