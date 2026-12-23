package bean;

import entity.*;
import enums.RoleEnum;
import facadeLocal.*;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PlanAssistantTest {
    final PlanAssistant bot = new PlanAssistant();
    final User user = new User();
    final LocalDate monday = LocalDate.of(2026,12,14);

    PlanAssistantTest() {
        user.setId(42L);
        user.setRole(RoleEnum.PATIENT);
    }

    @Test void access() {
        user.setRole(RoleEnum.DOCTOR);
        assertTrue(bot.lookup(user,"planım", monday).contains("giriş"));
        assertTrue(bot.lookup(null,"planım", monday).contains("giriş"));
    }

    @Test void meals() {
        bot.meals = (MealFacadeLocal) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class[]{MealFacadeLocal.class}, (p,m,args) -> {
                assertArrayEquals(new Object[]{42L,"Pazartesi"},args);
                return List.of();
            });
        assertTrue(bot.lookup(user,"Bugün ne yiyeceğim?",monday).contains("Öğünler"));
        assertTrue(bot.lookup(user,"Bugünkü öğünlerim",monday).contains("Öğünler"));
    }

    @Test void medicationDates() {
        MedicationSchedule daily = new MedicationSchedule();
        daily.setDay("Her Gün");
        daily.setMedicationName("Daily");
        daily.setEndDate(Date.valueOf(monday));
        MedicationSchedule weekly = new MedicationSchedule();
        weekly.setDay("Salı");
        weekly.setMedicationName("Weekly");
        weekly.setStartDate(Date.valueOf(monday.plusDays(1)));
        bot.medications = (MedicationFacadeLocal) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class[]{MedicationFacadeLocal.class}, (p,m,args) -> {
                assertEquals(42L,args[0]);
                return List.of(daily,weekly);
            });
        String today = bot.lookup(user,"Bugünkü ilaçlarım",monday);
        String tomorrow = bot.lookup(user,"Yarın hangi ilaçlarım var?",monday);
        assertTrue(today.contains("Daily") && !today.contains("Weekly"));
        assertTrue(tomorrow.contains("Weekly") && !tomorrow.contains("Daily"));
        assertFalse(bot.lookup(user,"İlaçlarım",monday.minusDays(6)).contains("Weekly"));
    }
}
