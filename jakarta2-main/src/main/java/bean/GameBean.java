package bean;

import entity.GameHistory;
import entity.GameRoom;
import facadeLocal.GameFacadeLocal;
import jakarta.ejb.EJB;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import entity.User;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("gameBean")
@SessionScoped
@SuppressWarnings("unused") // IDE'nin JSF tarafından çağrılan metotlara "never used" demesini engeller
public class GameBean implements Serializable {

    @EJB
    private GameFacadeLocal gameFacade;

    private GameRoom currentRoom;

    private boolean areYouDrawing = false;
    private String activeWord = "AMBULANS";
    private String maskedWord = "________";
    private int remainingTime = 42;
    private String newGuess;

    private final List<Object> playerList;
    private final List<Object> messageList;
    private List<GameRoom> availableRooms = new ArrayList<>();
    private List<GameHistory> gameHistory = new ArrayList<>();

    public GameBean() {
        playerList = new ArrayList<>();
        messageList = new ArrayList<>();

        // Mock Oyuncular
        playerList.add(new PlayerMock(1L, "Ayşe", 320));
        playerList.add(new PlayerMock(2L, "Mehmet", 210));
        playerList.add(new PlayerMock(3L, "Sen", 180));
        playerList.add(new PlayerMock(4L, "Zeynep", 90));

        // Mock Messagelar
        messageList.add(new MessageMock("Mehmet", "kalp", false));
        messageList.add(new MessageMock("Zeynep", "araba", false));
        messageList.add(new MessageMock("Sistem", "Ayşe doğru bildi! +100 score", true));
        messageList.add(new MessageMock("Mehmet", "acil", false));
    }

    @PostConstruct
    public void init() {
        refreshGameLobby();
    }

    public void refreshGameLobby() {
        availableRooms = gameFacade.availableRooms();
        gameHistory = gameFacade.latestHistory();
    }

    public String createRoomAndJoin() {
        User user = getCurrentUser();
        if (user == null) return "/auth/login.xhtml?faces-redirect=true";

        currentRoom = gameFacade.createRoom();
        currentRoom.setDrawerUserId(user.getId());
        currentRoom.setStatus("OYNUYOR");
        gameFacade.update(currentRoom);

        areYouDrawing = true;

        return "game_room?faces-redirect=true&oda=" + currentRoom.getRoomCode();
    }

    public String joinRoomByCode(String roomCode) {
        User user = getCurrentUser();
        if (user == null) return "/auth/login.xhtml?faces-redirect=true";

        currentRoom = gameFacade.findRoomByCode(roomCode);
        if (currentRoom == null) {
            currentRoom = gameFacade.createRoom(roomCode);
        }
        areYouDrawing = false;
        return "game_room?faces-redirect=true&oda=" + currentRoom.getRoomCode();
    }

    public String joinRoom(Long odaId) {
        currentRoom = gameFacade.findRoom(odaId);
        areYouDrawing = false;
        String roomCode = currentRoom != null ? currentRoom.getRoomCode() : String.valueOf(odaId);
        return "game_room?faces-redirect=true&oda=" + roomCode;
    }

    public void sendGuess() {
        if (newGuess != null && !newGuess.trim().isEmpty()) {
            User currentUser = getCurrentUser();
            String name = (currentUser != null) ? currentUser.getUsername() : "Sen";

            messageList.add(new MessageMock(name, newGuess, false));

            if (newGuess.equalsIgnoreCase(activeWord)) {
                messageList.add(new MessageMock("Sistem", name + " doğru bildi! +100 score", true));
            }

            newGuess = "";
        }
    }

    private User getCurrentUser() {
        return (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");
    }

    // --- GETTER & SETTER ---

    public boolean isAreYouDrawing() { return areYouDrawing; }
    public void setAreYouDrawing(boolean areYouDrawing) { this.areYouDrawing = areYouDrawing; }

    public String getActiveWord() { return activeWord; }
    public void setActiveWord(String activeWord) { this.activeWord = activeWord; }

    public String getMaskedWord() { return maskedWord; }
    public void setMaskedWord(String maskedWord) { this.maskedWord = maskedWord; }

    public int getRemainingTime() { return remainingTime; }
    public void setRemainingTime(int remainingTime) { this.remainingTime = remainingTime; }

    public String getNewGuess() { return newGuess; }
    public void setNewGuess(String newGuess) { this.newGuess = newGuess; }

    public List<Object> getPlayerList() { return playerList; }
    public List<Object> getMessageList() { return messageList; }
    public GameRoom getCurrentRoom() { return currentRoom; }
    public List<GameRoom> getAvailableRooms() { return availableRooms; }
    public List<GameHistory> getGameHistory() { return gameHistory; }

    // --- MOCK INNER CLASSES ---
    public static class PlayerMock {
        private final Long id;
        private final String name;
        private final int score;

        public PlayerMock(Long id, String name, int score) {
            this.id = id;
            this.name = name;
            this.score = score;
        }
        public Long getId() { return id; }
        public String getName() { return name; }
        public int getScore() { return score; }
    }

    public static class MessageMock {
        private final String senderName;
        private final String content;
        private final boolean correct;

        public MessageMock(String senderName, String content, boolean correct) {
            this.senderName = senderName;
            this.content = content;
            this.correct = correct;
        }
        public String getSenderName() { return senderName; }
        public String getContent() { return content; }
        public boolean isCorrect() { return correct; }
    }
}


