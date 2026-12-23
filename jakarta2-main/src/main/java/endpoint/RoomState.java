package endpoint;

import jakarta.websocket.Session;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class RoomState {

    private final Map<Session, String> sessionNickMap = new ConcurrentHashMap<>();
    private final Map<String, Integer> scoreboard = new ConcurrentHashMap<>();
    private final Set<Session> correctGuessers = ConcurrentHashMap.newKeySet();
    private final List<String> drawingHistory = new CopyOnWriteArrayList<>();
    private final List<Session> orderedPlayers = new CopyOnWriteArrayList<>();

    private int drawerIndex = -1;
    private String activeWord = "";
    private String hintMask = "";
    private boolean roundActive = false;
    private int roundNumber = 0;
    private int remainingTime = 80;
    private int duration = 80;
    private String roomCode;
    private boolean historySaved = false;
    private ScheduledFuture<?> timerFuture;

    public void addSession(Session s) {
        sessionNickMap.put(s, "?");
        orderedPlayers.add(s);
    }

    public void addPlayer(Session s, String nick) {
        sessionNickMap.put(s, nick);
        scoreboard.putIfAbsent(nick, 0);
    }

    public void removePlayer(Session s) {
        sessionNickMap.remove(s);
        orderedPlayers.remove(s);
    }

    public String getNick(Session s) {
        return sessionNickMap.getOrDefault(s, "?");
    }

    public Set<Session> getSessions() { return sessionNickMap.keySet(); }
    public int getPlayerCount() { return sessionNickMap.size(); }

    public void nextDrawer() {
        if (orderedPlayers.isEmpty()) return;
        drawerIndex = (drawerIndex + 1) % orderedPlayers.size();
    }

    public Session getDrawerSession() {
        if (orderedPlayers.isEmpty()) return null;
        return orderedPlayers.get(drawerIndex % orderedPlayers.size());
    }

    public void setActiveWord(String word) {
        this.activeWord = word;
        this.hintMask = word.replaceAll("[^ ]", "_");
    }

    public String getActiveWord() { return activeWord; }

    public String getHintMask() { return hintMask; }

    // Her çağrıda rastgele bir _ yerine harf koy
    public String revealLetter() {
        char[] maskArr = hintMask.toCharArray();
        char[] wordArr = activeWord.toCharArray();
        List<Integer> closedIndexes = new ArrayList<>();
        for (int i = 0; i < maskArr.length; i++) {
            if (maskArr[i] == '_') closedIndexes.add(i);
        }
        if (!closedIndexes.isEmpty()) {
            int idx = closedIndexes.get(new Random().nextInt(closedIndexes.size()));
            maskArr[idx] = wordArr[idx];
        }
        hintMask = new String(maskArr);
        return hintMask;
    }

    public void markCorrectGuess(Session s) {
        correctGuessers.add(s);
    }

    public boolean isCorrectGuess(Session s) { return correctGuessers.contains(s); }

    public int getCorrectGuessCount() { return correctGuessers.size(); }

    // GameEndpoint.java'nın erişebilmesi için eklenen metot
    public void clearCorrectGuessers() { correctGuessers.clear(); }

    public boolean allGuessedCorrectly() {
        // Çizen hariç herkes doğru bildi mi?
        int guesserCount = sessionNickMap.size() - 1;
        return guesserCount > 0 && correctGuessers.size() >= guesserCount;
    }

    public void addScore(String nick, int score) {
        scoreboard.merge(nick, score, Integer::sum);
    }

    public int getScore(String nick) {
        return scoreboard.getOrDefault(nick, 0);
    }

    // Giriş yapan yeni oyuncuya odadaki güncel listeyi basan metot
    public String getPlayerListJson() {
        return sessionNickMap.values().stream()
                .filter(n -> !n.equals("?"))
                .map(n -> "{\"nick\":\"" + n + "\",\"score\":" + scoreboard.getOrDefault(n, 0) + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    public String getScoresJson() {
        return scoreboard.entrySet().stream()
                .map(e -> "{\"nick\":\"" + e.getKey() + "\",\"score\":" + e.getValue() + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    public String getRankingJson() {
        return scoreboard.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> "{\"nick\":\"" + e.getKey() + "\",\"score\":" + e.getValue() + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    public String getPlayerNames() {
        return sessionNickMap.values().stream()
                .filter(n -> !n.equals("?"))
                .distinct()
                .collect(Collectors.joining(", "));
    }

    public int decreaseTime() { return --remainingTime; }
    public int getRemainingTime() { return remainingTime; }
    public void setRemainingTime(int s) { this.remainingTime = s; this.duration = s; }
    public int getDuration() { return duration; }

    public boolean isRoundActive() { return roundActive; }
    public void setRoundActive(boolean b) { this.roundActive = b; this.correctGuessers.clear(); }

    public int getRoundNumber() { return roundNumber; }
    public void setRoundNumber(int n) { this.roundNumber = n; }

    public void setCorrectGuessCount(int n) { /* JSF/WebSocket compatibility no-op. */ }

    public List<String> getDrawingHistory() { return drawingHistory; }

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public boolean isHistorySaved() { return historySaved; }
    public void setHistorySaved(boolean historySaved) { this.historySaved = historySaved; }

    public ScheduledFuture<?> getTimerFuture() { return timerFuture; }
    public void setTimerFuture(ScheduledFuture<?> f) { this.timerFuture = f; }
}


