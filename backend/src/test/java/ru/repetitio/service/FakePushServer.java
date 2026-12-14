package ru.repetitio.service;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Заглушка push-сервиса браузера: принимает запросы, которые отправляет сервер,
 * и отвечает заданным кодом. Нужна, чтобы проверить отправку без настоящего браузера.
 */
class FakePushServer {

    record Request(String path, Map<String, String> headers, byte[] body) {

        String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }
    }

    private final HttpServer server;
    private final List<Request> requests = new CopyOnWriteArrayList<>();
    private volatile int responseCode = 201;

    private FakePushServer(HttpServer server) {
        this.server = server;
    }

    static FakePushServer start() throws IOException {
        FakePushServer fake = new FakePushServer(HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0));
        fake.server.createContext("/", exchange -> {
            Map<String, String> headers = exchange.getRequestHeaders().entrySet().stream()
                    .collect(Collectors.toMap(e -> e.getKey().toLowerCase(Locale.ROOT), e -> e.getValue().get(0)));
            byte[] body = exchange.getRequestBody().readAllBytes();
            fake.requests.add(new Request(exchange.getRequestURI().getPath(), headers, body));
            exchange.sendResponseHeaders(fake.responseCode, -1);
            exchange.close();
        });
        fake.server.start();
        return fake;
    }

    String endpoint() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/push/" + System.nanoTime();
    }

    void reset(int responseCode) {
        this.responseCode = responseCode;
        requests.clear();
    }

    List<Request> requests() {
        return requests;
    }

    void stop() {
        server.stop(0);
    }

    // ключи, которые в реальности генерирует браузер при подписке

    static String browserPublicKey() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        ECPublicKey key = (ECPublicKey) generator.generateKeyPair().getPublic();
        byte[] point = new byte[65];
        point[0] = 4; // несжатая точка: 0x04 || X || Y
        copyFixed(key.getW().getAffineX(), point, 1);
        copyFixed(key.getW().getAffineY(), point, 33);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(point);
    }

    static String authSecret() {
        byte[] secret = new byte[16];
        new SecureRandom().nextBytes(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    private static void copyFixed(BigInteger value, byte[] target, int offset) {
        byte[] bytes = value.toByteArray();
        int length = Math.min(bytes.length, 32);
        System.arraycopy(bytes, bytes.length - length, target, offset + 32 - length, length);
    }
}
