package bean;

import chat.Conversation;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class ChatBean implements Serializable {
    private Conversation chat = new Conversation();
    private String mode = "local";
    private String question;
    private static final ChatArchive ARCHIVE = new ChatArchive(java.nio.file.Path.of(
            System.getProperty("user.home"), ".demo6", "chat-history"));
    private Long owner;
    private String threadId;
    private String archiveNotice;
    private String notice;
    private List<ChatArchive.Summary> summaries = new ArrayList<>();

    @jakarta.annotation.PostConstruct
    public void init() { owner = currentUser(); }

    private Long currentUser() {
        Object u = jakarta.faces.context.FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");
        return u instanceof entity.User && ((entity.User) u).getRole() == enums.RoleEnum.PATIENT
                ? ((entity.User) u).getId() : null;
    }

    private boolean authorized() { return owner != null && owner.equals(currentUser()); }
    public String getArchiveNotice() { return archiveNotice; }
    public String getNotice() { return notice; }
    public List<ChatArchive.Summary> getSummaries() { return authorized() ? summaries : List.of(); }

    public void loadHistory() {
        if (!authorized()) return;
        archiveNotice = null;
        summaries.clear();
        try { summaries = ARCHIVE.list(owner); }
        catch (IOException e) { archiveNotice = "Geçmiş okunamadı. Dosya erişimini kontrol edin."; }
    }
    public void openThread(String id) {
        if (!authorized()) return;
        try {
            ChatArchive.Entry entry = ARCHIVE.read(owner, id);
            reset();
            threadId = id;
            mode = entry.mode;
            for (String[] pair : entry.messages) {
                turns.add(new Turn(pair[0], pair[1]));
                if ("general".equals(mode)) chat.remember(pair[0], pair[1]);
            }
        } catch (IOException e) { notice = "Sohbet açılamadı. Geçmişi yeniden açın."; }
    }

    public void deleteThread(String id) {
        if (!authorized()) return;
        try {
            ARCHIVE.delete(owner, id);
            if (id.equals(threadId)) {
                reset();
                archiveNotice = null;
            }
            summaries.removeIf(s -> id.equals(s.getId()));
            archiveNotice = "Sohbet silindi.";
        } catch (IOException e) { archiveNotice = "Sohbet silinemedi."; }
    }

    private final List<Turn> turns = new ArrayList<>();

    public static final class Turn implements Serializable {
        private final String question;
        private final String answer;

        Turn(String question, String answer) {
            this.question = question;
            this.answer = answer;
        }

        public String getQuestion() { return question; }
        public String getAnswer() { return answer; }
    }

    public List<Turn> getTurns() { return owner == null || authorized() ? turns : List.of(); }

    public List<String> getSuggestions() {
        if ("guide".equals(mode)) return List.of("İlaçlarım nerede?", "Öğünlerimi nasıl görürüm?", "Doktoruma nasıl yazarım?");
        if ("general".equals(mode)) return List.of("Bir haftalık okuma planı hazırla", "Bana yeni bir hobi öner", "Kısa bir hikâye anlat");
        return List.of("Beni hatırlıyor musun?", "Bir saatlik ders planı yap", "Doktoruma nasıl mesaj gönderirim?");
    }

    public void reset() {
        chat = new Conversation();
        turns.clear();
        threadId = null;
        notice = null;
        archiveNotice = null;
        question = null;
    }

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).version(HttpClient.Version.HTTP_1_1).build();

    private String localReply() {
        if (question.length() > 300) return "Yerel model için en fazla 300 karakter yazın.";
        try {
            List<String> notes = List.of();
            if (owner != null && authorized()) {
                try { notes = ARCHIVE.notes(owner); }
                catch (IOException ex) { notice = "Hafıza okunamadı."; }
            }
            if (question.strip().matches("(?iu)beni hatırlıyor musun[?!.]*"))
                return notes.isEmpty() ? "Henüz notum yok. Bir not eklemek için Hatırla: diye başla."
                        : "Hatırladıklarım\n" + String.join("\n", notes);
            String memory = String.join(" / ", notes);
            if (memory.length() > 600) memory = memory.substring(0,600);
            List<String[]> history = new ArrayList<>();
            for (Turn turn : turns.subList(Math.max(0, turns.size() - 3), turns.size())) {
                history.add(new String[]{turn.question, turn.answer.substring(0, Math.min(320,turn.answer.length()))});
            }
            String body = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                    java.util.Map.of("question", question, "history", history, "notes", memory));
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8765/ask"))
                .timeout(Duration.ofSeconds(60))
                .header("X-Local-Chat", "1")
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && !response.body().isBlank()) return response.body();
            return "Yerel model yanıt üretemedi.";
        } catch (IOException e) {
            return "Yerel modele ulaşılamadı. Sunucuda local_ai/server.cmd açık olmalı.";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "İstek kesildi.";
        }
    }

    public void submit() {
        if (question == null || question.isBlank() || (owner != null && !authorized())) return;
        notice = null;
        String reply = "local".equals(mode) ? localReply()
                : "general".equals(mode) ? chat.ask(question) : Conversation.guide(question);
        turns.add(new Turn(question.strip(), reply));
        if (authorized()) {
            try { threadId = ARCHIVE.append(owner, threadId, mode, question.strip(), reply); }
            catch (IOException e) { notice = "Bu mesaj kaydedilemedi. Yeni bir sohbet başlatmayı deneyin."; }
        }
        while (turns.size() > 1 && turns.stream().mapToInt(t -> t.question.length() + t.answer.length()).sum() > 24000)
            turns.remove(0);
        question = null;
    }

    public String getMode() { return mode; }
    public void setMode(String value) {
        if (!mode.equals(value)) reset();
        mode = value;
    }
    public String getQuestion() { return question; }
    public void setQuestion(String value) { question = value; }

}
