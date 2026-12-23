package bean;

import entity.*;
import enums.RoleEnum;
import facadeLocal.*;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.logging.*;

@Named
@RequestScoped
public class PlanAssistant {
    @EJB MealFacadeLocal meals;
    @EJB MedicationFacadeLocal medications;
    private String question;
    private String answer;
    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private static final String[] DAYS = {"Pazartesi","Salı","Çarşamba","Perşembe","Cuma","Cumartesi","Pazar"};

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getAnswer() { return answer; }

    public void submit() { ask(question); }

    public void ask(String input) {
        question = input;
        User patient = (User) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("user");
        try {
            answer = lookup(patient, input, LocalDate.now(ZoneId.of("Europe/Istanbul")));
        } catch (RuntimeException ex) {
            Logger.getLogger(PlanAssistant.class.getName()).warning("Plan sorgusu başarısız: " + ex.getClass().getName());
            answer = "Kayıtlara erişemedim. Lütfen tekrar deneyin.";
        }
    }

    String lookup(User patient, String input, LocalDate date) {
        if (patient == null || patient.getRole() != RoleEnum.PATIENT || patient.getId() == null)
            return "Hasta hesabınızla giriş yapın.";
        if (input == null || input.isBlank() || input.length() > 200)
            return "Lütfen 1–200 karakterlik bir soru yazın.";

        String q = input.toLowerCase(TR).replace('ı','i').replace('ç','c').replace('ş','s')
                .replace('ğ','g').replace('ö','o').replace('ü','u').replaceAll("[^a-z0-9]+"," ").trim();
        if (q.matches(".*(degistir|artir|azalt|birak|unut|yan etki|etkilesim|oner|miyim|maliyim|atla|zarar).*"))
            return "Yalnızca kayıtlı planı gösterebilirim. Tedavi veya beslenme değişikliklerini uzmanınıza danışın.";
        if (q.matches(".*([0-9]|hafta|dun|pazar|sali|carsamba|persembe|cuma|obur|sonra|once|gelecek|aylik).*")
                || q.contains("bugun") && q.contains("yarin"))
            return "Tek bir gün seçin. Bugün veya yarın için sorgulama yapabilirsiniz.";
        if (q.contains("yarin")) date = date.plusDays(1);
        String topic = q.replaceAll("bugun|yarin|goster|listele"," ");
        boolean food = matches(topic, "yemek yemeklerim ogun ogunlerim diyet beslenme kahvalti menu neyiyecegim neyiyecegiz");
        boolean meds = matches(topic, "ilac ilaclarim doz dozaj hap haplarim recete");
        if (topic.matches(".*ne +y(i|e).*")) food = true;
        if (!food && !meds) {
            if (!matches(topic, "plan planim program programim cizelgem"))
                return "Örneğin “Bugün ne yiyeceğim?” veya “Yarın hangi ilaçlarım var?” diye sorabilirsiniz.";
            food = meds = true;
        }
        String day = DAYS[date.getDayOfWeek().getValue()-1];
        StringBuilder result = new StringBuilder(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", TR)))
                .append(" · ").append(day).append(" · Tüm gün");
        Long id = patient.getId();
        if (food) {
            result.append("\n\nÖğünler");
            List<MealSchedule> rows = meals.getDailyMeals(id, day);
            if (rows.isEmpty()) result.append("\nKayıt bulunamadı.");
            for (MealSchedule row : rows)
                result.append("\n• ").append(field(row.getMealName())).append(" — ").append(field(row.getPortion()));
        }
        if (meds) {
            result.append("\n\nİlaçlar");
            boolean found = false;
            for (MedicationSchedule row : medications.getAllPatientMedications(id)) {
                if (!day.equals(row.getDay()) && !"Her Gün".equals(row.getDay())) continue;
                if (row.getStartDate()!=null && date.isBefore(asDate(row.getStartDate()))) continue;
                if (row.getEndDate()!=null && date.isAfter(asDate(row.getEndDate()))) continue;
                found = true;
                result.append("\n• ").append(field(row.getMedicationName())).append(" — Doz: ")
                        .append(field(row.getDosage())).append(" · ").append(field(row.getPeriod()));
            }
            if (!found) result.append("\nBu tarih için kayıt bulunamadı.");
        }
        return result.toString();
    }

    private static String field(String s) {
        return s == null || s.isBlank() ? "Belirtilmemiş" : s;
    }

    private static LocalDate asDate(Date d) {
        return new java.sql.Date(d.getTime()).toLocalDate();
    }

    // Nearest example by character trigram Dice similarity, including word boundaries.
    private static boolean matches(String text, String examples) {
        for (String word : text.split(" +")) {
            if (word.length() < 3) continue;
            Set<String> features = grams(word);
            for (String example : examples.split(" ")) {
                if (word.startsWith(example)) return true;
                Set<String> other = grams(example);
                int total = features.size() + other.size();
                other.retainAll(features);
                if (2.0 * other.size() / total >= 0.65) return true;
            }
        }
        return false;
    }

    private static Set<String> grams(String word) {
        String padded = "^" + word + "$";
        Set<String> grams = new HashSet<>();
        for (int i=0; i<word.length(); i++) grams.add(padded.substring(i,i+3));
        return grams;
    }
}
