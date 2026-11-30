package org.delcom.ifs25022springbootcashflow.adapter.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.delcom.ifs25022springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.repository.IFinanceAiService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OpenAiFinanceService implements IFinanceAiService {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build());
    }

    public OpenAiFinanceService(String endpoint, String apiKey, String model, HttpClient httpClient) {
        String configuredEndpoint = endpoint == null || endpoint.isBlank()
                ? "https://delcom.org/api/v1" : endpoint.trim();
        this.endpoint = configuredEndpoint.replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = model == null ? "" : model;
        this.httpClient = httpClient;
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return List.of();
        }
        try {
            ObjectNode body = OBJECT_MAPPER.createObjectNode();
            body.put("model", model);
            body.put("temperature", 0);
            body.put("max_tokens", 400);
            ArrayNode messages = body.putArray("messages");
            messages.addObject()
                    .put("role", "system")
                    .put("content", "Bertindaklah sebagai asisten pencatatan keuangan. "
                            + "Ekstrak semua transaksi yang disebut pengguna dan kembalikan hanya JSON "
                            + "berbentuk {\"transactions\":[{\"description\":\"string\","
                            + "\"amount\":12345,\"type\":\"INCOME\"}]}. "
                            + "Pahami Bahasa Indonesia sehari-hari dan nominal yang ditulis dengan kata "
                            + "atau satuan, misalnya 'gaji 5 juta' berarti amount 5000000 dan type INCOME, "
                            + "serta 'makan siang dua puluh lima ribu' berarti amount 25000. "
                            + "Gunakan keterangan transaksi yang ringkas dan nilai type INCOME atau EXPENSE. "
                            + "Jumlah harus bilangan bulat Rupiah positif tanpa pemisah. "
                            + "Jangan mengarang nominal yang tidak disebutkan; transaksi tanpa nominal diabaikan. "
                            + "Pemasukan mencakup gaji, bonus, penjualan, dan uang diterima; "
                            + "pengeluaran mencakup belanja, tagihan, dan uang dibayar.");
            messages.addObject().put("role", "user").put("content", prompt.trim());
            body.putObject("response_format").put("type", "json_object");
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(25))
                    .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body)));
            if (!apiKey.isBlank()) {
                requestBuilder.header("Authorization", "Bearer " + apiKey);
            }
            HttpRequest request = requestBuilder.build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            if (statusCode == 401 || statusCode == 403) {
                throw new IllegalStateException("Token API LLM ditolak (HTTP " + statusCode
                        + "). Periksa token dan izin akses model.");
            }
            if (statusCode == 429) {
                throw new IllegalStateException("Batas permintaan atau kuota AI tercapai (HTTP 429). Coba lagi nanti.");
            }
            if (statusCode >= 500) {
                throw new IllegalStateException("Layanan AI sedang bermasalah (HTTP " + statusCode + "). Coba lagi nanti.");
            }
            if (statusCode >= 300) {
                throw new IllegalStateException("Layanan AI menolak permintaan (HTTP " + statusCode + ").");
            }
            return parse(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Permintaan AI dibatalkan", exception);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Gagal menghubungi layanan AI. Periksa koneksi, endpoint, dan konfigurasi token.",
                    exception);
        }
    }

    public List<AiGeneratedTransaction> parse(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return parseNode(OBJECT_MAPPER.readTree(json));
        } catch (Exception exception) {
            String content = json.trim()
                    .replaceFirst("(?is)^```(?:json)?\\s*", "")
                    .replaceFirst("(?s)\\s*```$", "");
            int arrayStart = content.indexOf('[');
            int arrayEnd = content.lastIndexOf(']');
            if (arrayStart >= 0 && arrayEnd > arrayStart) {
                try {
                    return parseNode(OBJECT_MAPPER.readTree(
                            content.substring(arrayStart, arrayEnd + 1)));
                } catch (Exception ignored) {
                    return List.of();
                }
            }
            return List.of();
        }
    }

    private List<AiGeneratedTransaction> parseNode(JsonNode node) {
        List<AiGeneratedTransaction> result = new ArrayList<>();
        if (node == null || node.isNull()) {
            return result;
        }
        if (node.isTextual()) {
            return parse(node.asText());
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (isTextContent(item)) {
                    result.addAll(parseNode(item.get("text")));
                } else {
                    addTransaction(result, item);
                }
            }
            return result;
        }
        if (!node.isObject()) {
            return result;
        }
        JsonNode choices = node.get("choices");
        if (choices != null && choices.isArray()) {
            for (JsonNode choice : choices) {
                JsonNode message = choice.path("message");
                JsonNode content = message.has("content")
                        ? message.get("content") : choice.get("text");
                result.addAll(parseNode(content));
            }
            return result;
        }
        if (node.has("transactions")) {
            return parseNode(node.get("transactions"));
        }
        if (node.has("content")) {
            return parseNode(node.get("content"));
        }
        addTransaction(result, node);
        return result;
    }

    private boolean isTextContent(JsonNode node) {
        return node != null && node.isObject() && node.has("text")
                && ("text".equals(node.path("type").asText()) || !node.has("description"));
    }

    private void addTransaction(List<AiGeneratedTransaction> result, JsonNode node) {
        if (node == null || !node.isObject()) {
            return;
        }
        String description = node.path("description").asText("").trim();
        JsonNode amountNode = node.get("amount");
        if (description.isBlank() || amountNode == null || amountNode.isNull()) {
            return;
        }
        long amount;
        try {
            String amountText = amountNode.isNumber()
                    ? amountNode.asText() : amountNode.asText().replaceAll("[^0-9]", "");
            amount = Long.parseLong(amountText);
        } catch (NumberFormatException exception) {
            return;
        }
        if (amount <= 0) {
            return;
        }
        String typeText = node.path("type").asText("").trim().toUpperCase(Locale.ROOT);
        TransactionType type = switch (typeText) {
            case "INCOME", "PEMASUKAN" -> TransactionType.INCOME;
            default -> TransactionType.EXPENSE;
        };
        result.add(new AiGeneratedTransaction(description, amount, type));
    }
}
