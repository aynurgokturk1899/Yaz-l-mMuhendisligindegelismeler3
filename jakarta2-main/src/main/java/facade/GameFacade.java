package facade;

import entity.GameHistory;
import entity.GameRoom;
import facadeLocal.GameFacadeLocal;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;

import java.util.*;

@Stateless
public class GameFacade extends AbstractFacade<GameRoom> implements GameFacadeLocal {

    private static final int VISIBLE_ROOM_COUNT = 5;

    @Override
    protected EntityManager getEntityManager() {
        return super.getEntityManager();
    }

    public GameFacade() { super(GameRoom.class); }

    @Override
    public GameRoom createRoom() {
        return createRoom(generateRoomCode());
    }

    @Override
    public GameRoom createRoom(String roomCode) {
        GameRoom room = new GameRoom();
        room.setRoomCode(roomCode.trim().toUpperCase(Locale.ROOT));
        room.setActiveWord(randomWord());
        room.setStatus("BEKLIYOR");
        room.setDuration(80);
        this.create(room);
        return room;
    }

    @Override
    public GameRoom findRoom(Long id) {
        return find(id);
    }

    @Override
    public GameRoom findRoomByCode(String roomCode) {
        if (roomCode == null || roomCode.trim().isEmpty()) return null;
        try {
            return getEntityManager()
                    .createQuery("SELECT r FROM GameRoom r WHERE r.roomCode = :roomCode", GameRoom.class)
                    .setParameter("roomCode", roomCode.trim().toUpperCase(Locale.ROOT))
                    .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    public List<GameRoom> availableRooms() {
        List<GameRoom> rooms = getEntityManager()
                .createQuery("SELECT r FROM GameRoom r WHERE r.status <> :finished ORDER BY r.id DESC", GameRoom.class)
                .setParameter("finished", "BITTI")
                .setMaxResults(VISIBLE_ROOM_COUNT)
                .getResultList();

        while (rooms.size() < VISIBLE_ROOM_COUNT) {
            GameRoom room = createRoom(generateRoomCode());
            rooms.add(room);
        }
        return rooms;
    }

    @Override
    public void update(GameRoom room) {
        edit(room);
    }

    @Override
    public List<String> threeWords() {
        return getEntityManager()
                .createQuery("SELECT w.word FROM GameWord w WHERE w.active = true ORDER BY FUNCTION('RANDOM')", String.class)
                .setMaxResults(3)
                .getResultList();
    }

    @Override
    public void delete(GameRoom room) {
        remove(room);
    }

    @Override
    public String randomWord() {
        List<String> words = getEntityManager()
                .createQuery("SELECT w.word FROM GameWord w WHERE w.active = true ORDER BY FUNCTION('RANDOM')", String.class)
                .setMaxResults(1)
                .getResultList();
        return words.isEmpty() ? "" : words.get(0);
    }

    @Override
    public boolean isValidWord(String word) {
        if (word == null || word.trim().isEmpty()) return false;
        Long count = getEntityManager()
                .createQuery("SELECT COUNT(w) FROM GameWord w WHERE LOWER(w.word) = LOWER(:word) AND w.active = true", Long.class)
                .setParameter("word", word.trim())
                .getSingleResult();
        return count > 0;
    }

    @Override
    public void saveHistory(String roomCode, String players, String rankingJson, Integer roundCount) {
        GameHistory history = new GameHistory();
        history.setRoomCode(roomCode);
        history.setPlayers(players);
        history.setRankingJson(rankingJson);
        history.setRoundCount(roundCount);
        getEntityManager().persist(history);

        GameRoom room = findRoomByCode(roomCode);
        if (room != null) {
            room.setStatus("BITTI");
            edit(room);
        }
    }

    @Override
    public List<GameHistory> latestHistory() {
        return getEntityManager()
                .createQuery("SELECT h FROM GameHistory h ORDER BY h.finishedAt DESC", GameHistory.class)
                .setMaxResults(10)
                .getResultList();
    }

    private String generateRoomCode() {
        Random random = new Random();
        String code;
        do {
            code = String.valueOf(10000 + random.nextInt(90000));
        } while (findRoomByCode(code) != null);
        return code;
    }
}


