package entity;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "game_rooms")
public class GameRoom implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "active_word")
    private String activeWord;

    @Column(name = "room_code", unique = true, nullable = false, length = 12)
    private String roomCode;

    @Column(name = "drawer_user_id")
    private Long drawerUserId;

    @Column(name = "duration")
    private Integer duration = 60;

    @Column(name = "status")
    private String status = "BEKLIYOR"; // BEKLIYOR, OYNUYOR, BITTI

    // Getter / Setter
    public Long getId()                        { return id; }
    public void setId(Long id)                 { this.id = id; }
    public String getActiveWord()              { return activeWord; }
    public void setActiveWord(String k)        { this.activeWord = k; }
    public String getRoomCode()                { return roomCode; }
    public void setRoomCode(String roomCode)   { this.roomCode = roomCode; }
    public Long getDrawerUserId()              { return drawerUserId; }
    public void setDrawerUserId(Long id)       { this.drawerUserId = id; }
    public Integer getDuration()               { return duration; }
    public void setDuration(Integer s)         { this.duration = s; }
    public String getStatus()                  { return status; }
    public void setStatus(String d)            { this.status = d; }
}


