package ru.mirea.visitpass.android.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UiFormatTest {

    @Test
    public void statusesRu() {
        assertEquals("Подана", UiFormat.statusRu("SUBMITTED"));
        assertEquals("Выдана", UiFormat.statusRu("ISSUED"));
        assertEquals("Завершена", UiFormat.statusRu("COMPLETED"));
        assertEquals("Отменена", UiFormat.statusRu("CANCELLED"));
    }

    @Test
    public void risksRu() {
        assertEquals("Низкий", UiFormat.riskRu("LOW"));
        assertEquals("Средний", UiFormat.riskRu("MEDIUM"));
        assertEquals("Высокий", UiFormat.riskRu("HIGH"));
    }

    @Test
    public void datesAndNumbers() {
        assertEquals("05.11.2026", UiFormat.dateRu("2026-11-05"));
        assertEquals("Да", UiFormat.boolRu(true));
        assertEquals("Нет", UiFormat.boolRu(false));
        assertEquals("2.5", UiFormat.avg1(2.5));
    }
}
