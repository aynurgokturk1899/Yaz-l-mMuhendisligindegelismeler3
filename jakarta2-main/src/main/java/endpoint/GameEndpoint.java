package endpoint;

import jakarta.ejb.EJB;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import facadeLocal.GameFacadeLocal;

import java.io.IOException;
import java.io.StringReader;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import jakarta.json.Json;
import jakarta.json.JsonObject;

@ServerEndpoint("/oyunSocket/{roomId}")
public class GameEndpoint {

    private static final Map<String, RoomState> rooms = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    @EJB
    private GameFacadeLocal gameFacade;
    @OnOpen
    public void onOpen(Session session, @PathParam("roomId") String roomId) {
        RoomState room = rooms.computeIfAbsent(roomId, k -> {
            RoomState state = new RoomState();
            state.setRoomCode(roomId);
            return state;
        });
        ensurePersistentRoom(roomId);
        room.addSession(session);

        // Yeni gelen oyuncuya mevcut çizim geçmişini gönder
        for (String oldDrawing : room.getDrawingHistory()) {
            try {
                if (session.isOpen()) session.getBasicRemote().sendText(oldDrawing);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
    @OnMessage
    public void onMessage(String message, Session session, @PathParam("roomId") String roomId) {
        RoomState room = rooms.get(roomId);
        if (room == null) return;

        try {
            JsonObject v = Json.createReader(new StringReader(message)).readObject();
            String type = v.getString("tip", "");

            switch (type) {

                case "GIRIS": {
                    String nick = v.getString("nick", "?");
                    room.addPlayer(session, nick);

                    // Diğer oyunculara yeni kişinin geldiğini bildir
                    broadcast(room, message, session);

                    // Yeni gelen kişiye mevcut oyuncu listesini gönder
                    try {
                        session.getBasicRemote().sendText(
                                "{\"tip\":\"OYUNCU_LISTESI\",\"oyuncular\":" + room.getPlayerListJson() + "}"
                        );
                    } catch (IOException e) { e.printStackTrace(); }

                    // Eğer tur devam ediyorsa yeni gelene tur statusunu da gönder
                    if (room.isRoundActive()) {
                        Session drawerSession = room.getDrawerSession();
                        String drawerNick = room.getNick(drawerSession);
                        try {
                            session.getBasicRemote().sendText(
                                    "{\"tip\":\"TUR_BASLADI\",\"cizenNick\":\"" + drawerNick +
                                            "\",\"roundNumber\":" + room.getRoundNumber() +
                                            ",\"toplamTur\":5,\"duration\":" + room.getRemainingTime() + "}"
                            );
                            session.getBasicRemote().sendText(
                                    "{\"tip\":\"KELIME_SECILDI\",\"ipucu\":\"" + room.getHintMask() +
                                            "\",\"uzunluk\":" + room.getActiveWord().length() + "}"
                            );
                        } catch (IOException e) { e.printStackTrace(); }
                    }

                    if (room.getPlayerCount() >= 2 && !room.isRoundActive() && room.getRoundNumber() == 0) {
                        startRound(room, roomId);
                    }
                    break;
                }

                case "KELIME_SECILDI": {
                    String word = v.getString("kelime", "");
                    if (!gameFacade.isValidWord(word)) return;
                    room.setActiveWord(word);
                    room.setRoundActive(true);
                    broadcast(room,
                            "{\"tip\":\"KELIME_SECILDI\",\"ipucu\":\"" + room.getHintMask() +
                                    "\",\"uzunluk\":" + word.length() + "}",
                            null);
                    startTimer(room, roomId);
                    break;
                }

                case "CIZIM": {
                    room.getDrawingHistory().add(message);
                    broadcast(room, message, session);
                    break;
                }

                case "TEMIZLE": {
                    room.getDrawingHistory().clear();
                    broadcast(room, message, null);
                    break;
                }

                case "TAHMIN": {
                    checkGuess(room, session, v, roomId);
                    break;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    @OnClose
    public void onClose(Session session, @PathParam("roomId") String roomId) {
        RoomState room = rooms.get(roomId);
        if (room == null) return;

        String nick = room.getNick(session);
        room.removePlayer(session);
        broadcast(room, "{\"tip\":\"AYRILDI\",\"nick\":\"" + nick + "\"}", null);

        if (room.getPlayerCount() == 0) {
            if (room.getTimerFuture() != null) room.getTimerFuture().cancel(true);
            rooms.remove(roomId);
        }
    }

    @OnError
    public void onError(Session session, Throwable t) {
        t.printStackTrace();
    }
    private void startRound(RoomState room, String roomId) {
        room.nextDrawer();
        room.setRoundNumber(room.getRoundNumber() + 1);
        room.getDrawingHistory().clear();
        room.setRoundActive(false);
        room.clearCorrectGuessers();

        Session drawerSession = room.getDrawerSession();
        if (drawerSession == null) return;
        String drawerNick = room.getNick(drawerSession);

        broadcast(room,
                "{\"tip\":\"TUR_BASLADI\",\"cizenNick\":\"" + drawerNick +
                        "\",\"roundNumber\":" + room.getRoundNumber() +
                        ",\"toplamTur\":5,\"duration\":80}",
                null);

        List<String> words = gameFacade.threeWords();
        if (words.isEmpty()) {
            broadcast(room, "{\"tip\":\"SISTEM\",\"mesaj\":\"Kelime havuzu bos. Veritabanina game_words kaydi ekleyin.\"}", null);
            return;
        }
        String wordsJson = words.stream()
                .map(k -> "\"" + k + "\"")
                .collect(Collectors.joining(",", "[", "]"));
        try {
            if (drawerSession.isOpen()) {
                drawerSession.getBasicRemote().sendText(
                        "{\"tip\":\"KELIME_SEC\",\"kelimeler\":" + wordsJson + "}"
                );
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void startTimer(RoomState room, String roomId) {
        if (room.getTimerFuture() != null) room.getTimerFuture().cancel(false);
        room.setRemainingTime(80);

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            int kalan = room.decreaseTime();

            if (kalan == 60 || kalan == 40 || kalan == 20) {
                broadcast(room,
                        "{\"tip\":\"IPUCU_GUNCELLE\",\"ipucu\":\"" + room.revealLetter() + "\"}",
                        null);
            }

            if (kalan <= 0) endRound(room, roomId);

        }, 1, 1, TimeUnit.SECONDS);

        room.setTimerFuture(future);
    }
    private void checkGuess(RoomState room, Session session, JsonObject v, String roomId) {
        if (!room.isRoundActive()) return;
        if (session.equals(room.getDrawerSession())) return;
        if (room.isCorrectGuess(session)) return;

        String nick        = v.getString("nick", "?");
        String message       = v.getString("mesaj", "");
        String activeWord = room.getActiveWord();

        if (message.equalsIgnoreCase(activeWord)) {
            room.markCorrectGuess(session);
            int score = calculateScore(room.getRemainingTime(), 80, room.getCorrectGuessCount());
            room.addScore(nick, score);

            broadcast(room,
                    "{\"tip\":\"DOGRU_TAHMIN\",\"nick\":\"" + nick +
                            "\",\"score\":" + score +
                            ",\"toplamPuan\":" + room.getScore(nick) + "}",
                    null);

            if (room.allGuessedCorrectly()) endRound(room, roomId);

        } else {
            String type = isClose(message, activeWord) ? "YAKIN" : "TAHMIN";
            String cleanMessage = message.replace("\"", "\\\"");
            broadcast(room,
                    "{\"tip\":\"" + type + "\",\"nick\":\"" + nick +
                            "\",\"mesaj\":\"" + cleanMessage + "\"}",
                    null);
        }
    }
    private void endRound(RoomState room, String roomId) {
        if (room.getTimerFuture() != null) {
            room.getTimerFuture().cancel(false);
            room.setTimerFuture(null);
        }
        room.setRoundActive(false);

        broadcast(room,
                "{\"tip\":\"TUR_BITTI\",\"kelime\":\"" + room.getActiveWord() +
                        "\",\"scorelar\":" + room.getScoresJson() + "}",
                null);

        scheduler.schedule(() -> {
            if (room.getRoundNumber() < 5 && room.getPlayerCount() >= 2) {
                startRound(room, roomId);
            } else {
                endGame(room);
            }
        }, 6, TimeUnit.SECONDS);
    }
    private void endGame(RoomState room) {
        if (!room.isHistorySaved()) {
            gameFacade.saveHistory(room.getRoomCode(), room.getPlayerNames(), room.getRankingJson(), room.getRoundNumber());
            room.setHistorySaved(true);
        }
        broadcast(room,
                "{\"tip\":\"OYUN_BITTI\",\"siralama\":" + room.getRankingJson() + "}",
                null);
    }

    private void ensurePersistentRoom(String roomId) {
        try {
            if (gameFacade.findRoomByCode(roomId) == null) {
                gameFacade.createRoom(roomId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private int calculateScore(int remainingTime, int totalTime, int correctGuessCount) {
        int base = correctGuessCount == 0 ? 100 : correctGuessCount == 1 ? 80 : 60;
        return Math.max(10, (int)(base * ((double) remainingTime / totalTime)));
    }

    private boolean isClose(String guess, String word) {
        guess = guess.toLowerCase(new Locale("tr")).trim();
        word = word.toLowerCase(new Locale("tr")).trim();
        if (Math.abs(guess.length() - word.length()) > 2) return false;
        int difference = 0;
        int minLen = Math.min(guess.length(), word.length());
        for (int i = 0; i < minLen; i++) {
            if (guess.charAt(i) != word.charAt(i)) difference++;
        }
        difference += Math.abs(guess.length() - word.length());
        return difference <= 2;
    }

    private void broadcast(RoomState room, String message, Session excluded) {
        for (Session s : room.getSessions()) {
            if (!s.equals(excluded) && s.isOpen()) {
                try {
                    s.getBasicRemote().sendText(message);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}



