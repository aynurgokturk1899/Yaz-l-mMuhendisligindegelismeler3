package entity;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "meal_schedule")
public class MealSchedule implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id")
    private User patient;

    @ManyToOne
    @JoinColumn(name = "dietitian_id")
    private User dietitian;

    @Column(name = "day")
    private String day;

    @Column(name = "meal_name")
    private String mealName;

    @Column(name = "portion")
    private String portion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getPatient() { return patient; }
    public void setPatient(User patient) { this.patient = patient; }
    public User getDietitian() { return dietitian; }
    public void setDietitian(User dietitian) { this.dietitian = dietitian; }
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
    public String getMealName() { return mealName; }
    public void setMealName(String mealName) { this.mealName = mealName; }
    public String getPortion() { return portion; }
    public void setPortion(String portion) { this.portion = portion; }
}


