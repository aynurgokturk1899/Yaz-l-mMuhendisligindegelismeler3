package chat;

import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

public class Conversation implements Serializable {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).build();
    private final List<Map<String,Object>> history = new ArrayList<>();

    private static Map<String,Object> turn(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }

    String payload(String question) throws IOException {
        List<Map<String,Object>> contents = new ArrayList<>(history);
        contents.add(turn("user", question));
        return JSON.writeValueAsString(Map.of("contents", contents,
                "systemInstruction", Map.of("parts", List.of(Map.of("text",
                "Türkçe, kısa ve anlaşılır yanıt ver. Hasta kayıtlarına erişimin yok. Kişisel sağlık verisi isteme, tanı koyma veya tedavi önerme.")))));
    }

    String accept(String question, String body) throws IOException {
        JsonNode candidate = JSON.readTree(body).path("candidates").path(0);
        StringBuilder answer = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts"))
            if (!part.path("thought").asBoolean()) answer.append(part.path("text").asText(""));
        if (answer.toString().isBlank()) return "Yanıt alınamadı. Sorunuzu farklı ifade edin.";
        remember(question, answer.toString());
        return answer.toString();
    }

    public synchronized void remember(String question, String reply) {
        history.add(turn("user", question));
        history.add(turn("model", reply));
        if (history.size() > 10) history.subList(0, 2).clear();
    }

    public synchronized String ask(String question) {
        if (question == null || question.isBlank() || question.length() > 1500)
            return "1–1500 karakterlik bir soru yazın.";
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) return "Genel sohbet için GEMINI_API_KEY ayarlanmalı.";
        String model = System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.5-flash");
        if (!model.matches("[a-zA-Z0-9.-]+")) return "GEMINI_MODEL ayarını kontrol edin.";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(
                    "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(40)).header("Content-Type", "application/json")
                    .header("x-goog-api-key", key).POST(HttpRequest.BodyPublishers.ofString(payload(question))).build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            switch (response.statusCode()) {
                case 200: return accept(question, response.body());
                case 429: return "Kota veya istek sınırına ulaşıldı.";
                case 404: return "GEMINI_MODEL ayarını kontrol edin.";
                case 400: case 401: case 403: return "API anahtarını ve model erişimini kontrol edin.";
                default: return "Gemini şu anda yanıt veremiyor.";
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "İstek kesildi.";
        } catch (IOException | IllegalArgumentException e) {
            return "Gemini bağlantısını ve yapılandırmasını kontrol edin.";
        }
    }

    public static String guide(String input) {
        String q = input == null ? "" : input.toLowerCase(Locale.forLanguageTag("tr"))
                .replace('ı','i').replace('ç','c').replace('ğ','g').replace('ö','o').replace('ş','s');
        if (q.matches(".*(ilac|recete|doz).*")) return "İlaçlarım menüsünü açın. Bugün veya yarın için Sağlık Asistanım bölümünü de kullanabilirsiniz.";
        if (q.matches(".*(yemek|ogun|diyet|beslenme).*")) return "Yemek Çizelgem menüsünden öğünlerinizi görebilirsiniz.";
        if (q.matches(".*(mesaj|doktor|uzman|iletisim).*")) return "Uzmanınıza yazmak için Mesajlarım menüsünü açın.";
        if (q.contains("oyun")) return "Menüden Sağlık Oyunu seçeneğine tıklayın.";
        if (q.contains("cikis")) return "Oturumunuzu kapatmak için menüde Çıkış Yap seçeneğini kullanın.";
        return "Hasta menüsü hakkında yardımcı olabilirim. İlaçlar, öğünler, mesajlar, oyun veya çıkış hakkında sorun.";
    }
}
