package org.delcom.ifs25022springbootcashflow.adapter;

import org.delcom.ifs25022springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25022springbootcashflow.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25022springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25022springbootcashflow.adapter.repository.InMemoryTransactionRepository;
import org.delcom.ifs25022springbootcashflow.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25022springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25022springbootcashflow.domain.entity.*;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import java.net.CookieHandler;
import java.net.Authenticator;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpHeaders;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;

import static org.junit.jupiter.api.Assertions.*;

class AdapterTest {
    @Test
    void inMemoryRepositoriesAndAiWork() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        User user = new User(null, "budi", "hash", "Budi", Role.USER, null);
        users.save(user);
        assertEquals(user, users.findById(1).orElse(null));
        assertTrue(users.findByUsername("BUDI").isPresent());
        assertTrue(users.existsByUsername("budi"));
        assertFalse(users.existsByUsername("lain"));
        assertEquals(1, users.findAll().size());
        users.save(user);
        users.deleteById(user.getId());
        assertTrue(users.findById(user.getId()).isEmpty());
        users.clear();
        assertTrue(users.findAll().isEmpty());

        InMemoryTransactionRepository transactions = new InMemoryTransactionRepository();
        Transaction income = new Transaction(null, 1, "Gaji", 100,
                TransactionType.INCOME, null, LocalDateTime.now());
        transactions.save(income);
        Transaction expense = new Transaction(null, 1, "Makan", 25,
                TransactionType.EXPENSE, null, LocalDateTime.now());
        transactions.save(expense);
        assertEquals(2, transactions.findAll().size());
        assertEquals(2, transactions.findByUserId(1).size());
        assertEquals(1, transactions.findByUserIdAndType(1, TransactionType.EXPENSE).size());
        assertEquals(1, transactions.search(1, "gaji", null).size());
        assertEquals(1, transactions.search(1, "", TransactionType.INCOME).size());
        assertEquals(2, transactions.search(1, null, null).size());
        assertTrue(transactions.findById(income.getId()).isPresent());
        transactions.save(income);
        transactions.deleteById(income.getId());
        assertTrue(transactions.findById(income.getId()).isEmpty());
        transactions.clear();
    }

    @Test
    void presenterAiAndFileStorageWork() throws Exception {
        Transaction transaction = new Transaction(7, 1, "Gaji", 4975000,
                TransactionType.INCOME, null, LocalDateTime.now());
        assertTrue(FinancePresenter.formatTransaction(transaction).contains("[7] Gaji"));
        Transaction expense = new Transaction(8, 1, "Makan", 25000,
                TransactionType.EXPENSE, null, LocalDateTime.now());
        assertTrue(FinancePresenter.formatTransaction(expense).contains("Pengeluaran"));
        assertEquals("Saldo: Rp 4,975,000.00",
                FinancePresenter.formatBalance(4975000));
        assertEquals("4,975,000.00", FinancePresenter.formatAmount(4975000));
        assertEquals("0.00", FinancePresenter.formatAmount(0));

        InMemoryFinanceAiService ai = new InMemoryFinanceAiService();
        assertTrue(ai.generateTransactions(null).isEmpty());
        var drafts = ai.generateTransactions("Gaji Rp 5.000.000\nMakan siang Rp 25.000");
        assertEquals(2, drafts.size());
        assertEquals(5000000, drafts.get(0).getAmount());
        assertEquals(TransactionType.INCOME, drafts.get(0).getType());
        assertEquals(TransactionType.EXPENSE, drafts.get(1).getType());
        assertTrue(ai.generateTransactions("Belanja").isEmpty());

        Path temp = Files.createTempFile("cashflow-test-", ".png");
        Files.writeString(temp, "png");
        FileStorage storage = new FileStorage("target/test-uploads");
        String stored = storage.store(temp, "proof.png");
        assertTrue(Files.exists(storage.resolve(stored)));
        storage.delete(stored);
        assertFalse(Files.exists(storage.resolve(stored)));
        storage.delete(null);
        storage.delete("");
        assertTrue(storage.getUploadDirectory().contains("test-uploads"));
        Files.deleteIfExists(temp);

        FileStorage defaults = new FileStorage("");
        assertEquals("uploads", defaults.getUploadDirectory());
        FileStorage nullDefaults = new FileStorage(null);
        assertEquals("uploads", nullDefaults.getUploadDirectory());
        Path noExtension = Files.createTempFile("cashflow-test-", "");
        String noExtensionName = storage.store(noExtension, null);
        assertTrue(storage.resolve(noExtensionName).toString().endsWith(noExtensionName));
        storage.delete(noExtensionName);
        Files.deleteIfExists(noExtension);
        Path noDot = Files.createTempFile("cashflow-test-", ".tmp");
        String noDotName = storage.store(noDot, "proof");
        assertTrue(storage.resolve(noDotName).toString().endsWith(noDotName));
        storage.delete(noDotName);
        Files.deleteIfExists(noDot);
        Path protectedDir = Files.createDirectory(Path.of("target/non-empty-storage"));
        Files.writeString(protectedDir.resolve("child.txt"), "data");
        FileStorage protectedStorage = new FileStorage("target");
        assertThrows(IllegalStateException.class,
                () -> protectedStorage.delete("non-empty-storage"));
        Files.deleteIfExists(protectedDir.resolve("child.txt"));
        Files.deleteIfExists(protectedDir);
    }

    @Test
    void fileStorageRejectsUnsafePathsAndUnsupportedExtensions() throws Exception {
        Path uploadDirectory = Path.of("target/upload-safety");
        Path source = Files.createTempFile("cashflow-safety-", ".png");
        Path outside = Path.of("target/upload-safety-sentinel.txt");
        Files.createDirectories(uploadDirectory);
        Files.writeString(outside, "keep");
        FileStorage storage = new FileStorage(uploadDirectory.toString());

        try {
            assertThrows(IllegalArgumentException.class, () -> storage.resolve(null));
            assertThrows(IllegalArgumentException.class, () -> storage.resolve(" "));
            assertThrows(IllegalArgumentException.class,
                    () -> storage.resolve("../upload-safety-sentinel.txt"));
            assertThrows(IllegalArgumentException.class,
                    () -> storage.delete("../upload-safety-sentinel.txt"));
            assertTrue(Files.exists(outside));
            assertThrows(IllegalArgumentException.class,
                    () -> storage.store(source, "document.svg"));
        } finally {
            Files.deleteIfExists(source);
            Files.deleteIfExists(outside);
        }
    }

    @Test
    void openAiParserHandlesJson() {
        OpenAiFinanceService service = new OpenAiFinanceService(
                null, null, null);
        assertTrue(service.parse(null).isEmpty());
        assertTrue(service.parse(" ").isEmpty());
        assertTrue(service.parse("{}").isEmpty());
        var generated = service.parse("""
                [{"description":"Gaji","amount":1000000,"type":"INCOME"},
                 {"description":"Makan","amount":"bad","type":"EXPENSE"},
                 {"description":"Tak dikenal","amount":5000,"type":"LAIN"},
                 {"description":"Kopi","amount":25000,"type":"EXPENSE"}]
                """);
        assertEquals(3, generated.size());
        assertEquals(TransactionType.INCOME, generated.get(0).getType());
        assertEquals(TransactionType.EXPENSE, generated.get(1).getType());
        assertEquals(TransactionType.EXPENSE, generated.get(2).getType());
    }

    @Test
    void openAiParserRejectsMalformedNodesAndHandlesMissingChoices() {
        OpenAiFinanceService service = new OpenAiFinanceService(null, null, null);

        assertTrue(service.parse("not json [").isEmpty());
        assertTrue(service.parse("not json [broken]").isEmpty());
        assertTrue(service.parse("{\"choices\":[{}]}").isEmpty());
        assertTrue(service.parse("{\"choices\":{}}").isEmpty());
        assertTrue(service.parse("[null,1,[]]").isEmpty());
        assertTrue(service.parse("[{\"text\":\"[]\",\"type\":\"other\"}]").isEmpty());
        assertTrue(service.parse("[{\"description\":\"  \",\"amount\":1},"
                + "{\"description\":\"Null amount\",\"amount\":null}]").isEmpty());
    }

    @Test
    void openAiParserDecodesChatCompletionContent() {
        OpenAiFinanceService service = new OpenAiFinanceService(
                null, null, null);
        String response = """
                {"choices":[{"message":{"content":"[{\\"description\\":\\"Kopi\\",\\"amount\\":1000,\\"type\\":\\"EXPENSE\\"}]"}}]}
                """;

        var generated = service.parse(response);

        assertEquals(1, generated.size());
        assertEquals("Kopi", generated.get(0).getDescription());
        assertEquals(1000, generated.get(0).getAmount());
    }

    @Test
    void openAiGenerateAndFileStorageErrorBranches() throws Exception {
        OpenAiFinanceService success = new OpenAiFinanceService(
                "https://example.invalid", "key", "model",
                new TestHttpClient(200, "[{\"description\":\"Gaji\",\"amount\":1000,\"type\":\"INCOME\"}]"));
        assertEquals(1, success.generateTransactions("prompt").size());

        TestHttpClient boundedClient = new TestHttpClient(200,
                "[{\"description\":\"Gaji\",\"amount\":1000,\"type\":\"INCOME\"}]");
        OpenAiFinanceService bounded = new OpenAiFinanceService(
                "https://example.invalid", "test-key", "fast-model", boundedClient);
        assertEquals(1, bounded.generateTransactions("prompt").size());
        assertEquals(Duration.ofSeconds(25), boundedClient.lastRequest.timeout().orElseThrow());
        assertEquals("Bearer test-key",
                boundedClient.lastRequest.headers().firstValue("Authorization").orElseThrow());
        assertTrue(boundedClient.lastRequest.bodyPublisher().isPresent());
        assertTrue(boundedClient.lastRequestBody.contains("\"max_tokens\":400"));
        assertTrue(boundedClient.lastRequestBody.contains("\"temperature\":0"));

        OpenAiFinanceService status = new OpenAiFinanceService(
                "https://example.invalid", "key", "model",
                new TestHttpClient(500, ""));
        assertThrows(IllegalStateException.class, () -> status.generateTransactions("prompt"));

        OpenAiFinanceService interrupted = new OpenAiFinanceService(
                "https://example.invalid", "key", "model",
                new InterruptedHttpClient());
        assertThrows(IllegalStateException.class, () -> interrupted.generateTransactions("prompt"));

        OpenAiFinanceService badUri = new OpenAiFinanceService(
                "://", "key", "model");
        assertThrows(IllegalStateException.class, () -> badUri.generateTransactions("prompt"));
        OpenAiFinanceService successNullPrompt = new OpenAiFinanceService(
                "https://example.invalid", "key", "model",
                new TestHttpClient(200, "[]"));
        assertTrue(successNullPrompt.generateTransactions(null).isEmpty());

        TestHttpClient defaultEndpointClient = new TestHttpClient(200, "[]");
        OpenAiFinanceService defaultEndpoint = new OpenAiFinanceService(
                " ", null, null, defaultEndpointClient);
        assertTrue(defaultEndpoint.generateTransactions(" ").isEmpty());
        assertTrue(defaultEndpoint.generateTransactions(" prompt ").isEmpty());
        assertEquals("https://delcom.org/api/v1/chat/completions",
                defaultEndpointClient.lastRequest.uri().toString());

        Path missing = Path.of("target/missing-cashflow-source-" + System.nanoTime());
        FileStorage storage = new FileStorage("target/test-uploads");
        assertThrows(IllegalStateException.class,
                () -> storage.store(missing, "proof.png"));

        AssignableRepository repository = new AssignableRepository();
        Transaction transaction = new Transaction(null, 1, "X", 100,
                TransactionType.INCOME, null, LocalDateTime.now());
        repository.assignForTest(transaction);
        assertEquals(1, transaction.getId());
        repository.assignForTest(transaction);
        assertEquals(1, transaction.getId());
    }

    @Test
    void inMemoryAiParsesLocalizedAmountsAndSkipsInvalidEntries() {
        InMemoryFinanceAiService ai = new InMemoryFinanceAiService();
        var generated = ai.generateTransactions("""
                Makan Rp 12.500
                Gaji 5.5 juta
                Penjualan 1,5 jt
                Pengeluaran 1.234,56
                Transfer seratus dua puluh tiga ribu
                Bayar seribu
                Makan 0
                Gaji 999999999999999999999999999999999999999
                Rp 15.000 catatan
                """);

        assertEquals(7, generated.size());
        assertEquals(12500, generated.get(0).getAmount());
        assertEquals(TransactionType.EXPENSE, generated.get(0).getType());
        assertEquals(5500000, generated.get(1).getAmount());
        assertEquals(TransactionType.INCOME, generated.get(1).getType());
        assertEquals(1500000, generated.get(2).getAmount());
        assertEquals(1235, generated.get(3).getAmount());
        assertEquals(123000, generated.get(4).getAmount());
        assertEquals(1000, generated.get(5).getAmount());
        assertEquals("catatan", generated.get(6).getDescription());
        assertEquals(15000, generated.get(6).getAmount());
    }

    @Test
    void inMemoryAiHandlesRemainingNumberWordsAndSeparators() {
        InMemoryFinanceAiService ai = new InMemoryFinanceAiService();
        var generated = ai.generateTransactions("""
                Rp 1.000
                Makan lima belas
                Transfer puluh
                Belanja ratus
                Gaji 5 miliar
                Belanja 1.5
                Gaji 1. juta
                Bonus 1.234 juta
                Pemasukan 1.2.3 juta
                """);

        assertEquals(8, generated.size());
        assertEquals(15, generated.get(0).getAmount());
        assertEquals(10, generated.get(1).getAmount());
        assertEquals(100, generated.get(2).getAmount());
        assertEquals(5_000_000_000L, generated.get(3).getAmount());
        assertEquals(15, generated.get(4).getAmount());
        assertEquals(1_000_000, generated.get(5).getAmount());
        assertEquals(1_234_000_000L, generated.get(6).getAmount());
        assertEquals(123_000_000, generated.get(7).getAmount());
    }

    @Test
    void openAiParserHandlesWrappersTextContentAndInvalidTransactions() {
        OpenAiFinanceService service = new OpenAiFinanceService(null, null, null);
        String textContent = """
                [{"type":"text","text":"[{\\"description\\":\\"Gaji\\",\\"amount\\":1000,\\"type\\":\\"PEMASUKAN\\"}]"},
                 {"type":"other","description":"Kopi","amount":"Rp 2.500","text":"not a wrapper"},
                 {"description":"Tanpa jumlah"},
                 {"description":"Jumlah nol","amount":0},
                 {"description":"Jumlah rusak","amount":"bad"}]
                """;

        var parsed = service.parse(textContent);

        assertEquals(2, parsed.size());
        assertEquals(TransactionType.INCOME, parsed.get(0).getType());
        assertEquals(2500, parsed.get(1).getAmount());
        assertEquals(TransactionType.EXPENSE, parsed.get(1).getType());
        assertEquals(1, service.parse("{\"transactions\":[{\"description\":\"Makan\",\"amount\":1000}]}").size());
        assertEquals(1, service.parse("{\"content\":[{\"description\":\"Makan\",\"amount\":1000}]}").size());
        assertEquals(1, service.parse("{\"choices\":[{\"text\":\"[{\\\"description\\\":\\\"Gaji\\\",\\\"amount\\\":1000}]\"}]}").size());
        assertEquals(1, service.parse("Hasil: ```json\n[{\"description\":\"Kopi\",\"amount\":1000}]\n```\n").size());
        assertTrue(service.parse("null").isEmpty());
        assertTrue(service.parse("1").isEmpty());
        assertTrue(service.parse("{broken").isEmpty());
    }

    @Test
    void openAiMapsAuthenticationQuotaAndClientErrors() {
        for (int status : new int[]{401, 403, 429, 400, 503}) {
            OpenAiFinanceService service = new OpenAiFinanceService(
                    "https://example.invalid", "key", "model", new TestHttpClient(status, ""));
            assertThrows(IllegalStateException.class, () -> service.generateTransactions("prompt"));
        }

        TestHttpClient noKeyClient = new TestHttpClient(200, "[]");
        OpenAiFinanceService noKey = new OpenAiFinanceService(
                "https://example.invalid", " ", "model", noKeyClient);
        assertTrue(noKey.generateTransactions(null).isEmpty());
        assertTrue(noKey.generateTransactions("prompt").isEmpty());
        assertTrue(noKeyClient.lastRequest.headers().firstValue("Authorization").isEmpty());
    }

    private static class TestHttpResponse<T> implements HttpResponse<T> {
        private final HttpRequest request;
        private final int status;
        private final T body;

        @SuppressWarnings("unchecked")
        TestHttpResponse(HttpRequest request, int status, String body) {
            this.request = request;
            this.status = status;
            this.body = (T) body;
        }

        @Override public int statusCode() { return status; }
        @Override public HttpRequest request() { return request; }
        @Override public Optional<HttpResponse<T>> previousResponse() { return Optional.empty(); }
        @Override public HttpHeaders headers() { return HttpHeaders.of(java.util.Map.of(), (a, b) -> true); }
        @Override public T body() { return body; }
        @Override public Optional<javax.net.ssl.SSLSession> sslSession() { return Optional.empty(); }
        @Override public URI uri() { return request.uri(); }
        @Override public HttpClient.Version version() { return HttpClient.Version.HTTP_1_1; }
    }

    private static class TestHttpClient extends HttpClient {
        private final int status;
        private final String body;
        private HttpRequest lastRequest;
        private String lastRequestBody;

        TestHttpClient(int status, String body) {
            this.status = status;
            this.body = body;
        }

        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return new SSLParameters(); }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
        @Override public <T> HttpResponse<T> send(HttpRequest request,
                                                   HttpResponse.BodyHandler<T> responseBodyHandler)
        {
            lastRequest = request;
            lastRequestBody = requestBody(request);
            return new TestHttpResponse<>(request, status, body);
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
            throw new UnsupportedOperationException();
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler,
                HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException();
        }
    }

    private static String requestBody(HttpRequest request) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer item) {
                byte[] bytes = new byte[item.remaining()];
                item.get(bytes);
                output.writeBytes(bytes);
            }

            @Override
            public void onError(Throwable throwable) {
                throw new IllegalStateException(throwable);
            }

            @Override
            public void onComplete() {
            }
        });
        return output.toString(StandardCharsets.UTF_8);
    }

    private static class AssignableRepository
            extends org.delcom.ifs25022springbootcashflow.adapter.repository.InMemoryRepository<Transaction, Integer> {
        AssignableRepository() {
            super(Transaction::getId, (transaction, id) -> transaction.setId(id));
        }

        void assignForTest(Transaction transaction) {
            assignId(transaction);
        }
    }

    private static class InterruptedHttpClient extends HttpClient {
        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return new SSLParameters(); }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
        @Override public <T> HttpResponse<T> send(HttpRequest request,
                                                   HttpResponse.BodyHandler<T> responseBodyHandler)
                throws InterruptedException {
            throw new InterruptedException("dibatalkan");
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
            throw new UnsupportedOperationException();
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler,
                HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException();
        }
    }
}
