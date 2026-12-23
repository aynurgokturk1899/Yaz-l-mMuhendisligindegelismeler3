package facadeLocal;

import entity.GameRoom;
import entity.GameHistory;
import jakarta.ejb.Local;

import java.util.List;

@Local
public interface GameFacadeLocal {
    GameRoom createRoom();
    GameRoom createRoom(String roomCode);
    GameRoom findRoom(Long id);
    GameRoom findRoomByCode(String roomCode);
    List<GameRoom> availableRooms();
    void update(GameRoom room);
    void delete(GameRoom room);
    String randomWord();
    List<String> threeWords();
    boolean isValidWord(String word);
    void saveHistory(String roomCode, String players, String rankingJson, Integer roundCount);
    List<GameHistory> latestHistory();
}


