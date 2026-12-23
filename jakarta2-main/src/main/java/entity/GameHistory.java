package entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "game_history")
public class GameHistory implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, length = 12)
    private String roomCode;

    @Column(name = "players", length = 1000)
    private String players;

    @Column(name = "ranking_json", length = 2000)
    private String rankingJson;

    @Column(name = "round_count")
    private Integer roundCount;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "finished_at")
    private Date finishedAt = new Date();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getPlayers() { return players; }
    public void setPlayers(String players) { this.players = players; }
    public String getRankingJson() { return rankingJson; }
    public void setRankingJson(String rankingJson) { this.rankingJson = rankingJson; }
    public Integer getRoundCount() { return roundCount; }
    public void setRoundCount(Integer roundCount) { this.roundCount = roundCount; }
    public Date getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Date finishedAt) { this.finishedAt = finishedAt; }
}
