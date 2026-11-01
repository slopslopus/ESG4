package ru.mirea.visitpass.android.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Map;

public class RequestValidatorTest {

    private static String goodDate() {
        return LocalDate.now().plusDays(1).toString();
    }

    @Test
    public void emptyRequiredFieldsFail() {
        Map<String, String> errors = RequestValidator.validate("", "",
                "", "", goodDate(), "09:00", "10:00", 1);
        assertTrue(errors.containsKey("visitorFullName"));
        assertTrue(errors.containsKey("visitorDocumentNumber"));
        assertTrue(errors.containsKey("hostEmployeeId"));
        assertTrue(errors.containsKey("purpose"));
    }

    @Test
    public void guestCountZeroAndOverflowFail() {
        Map<String, String> low = RequestValidator.validate("Ivan Ivanov",
                "123", "h1", "Visit purpose here", goodDate(), "09:00",
                "10:00", 0);
        assertTrue(low.containsKey("guestCount"));
        Map<String, String> high = RequestValidator.validate("Ivan Ivanov",
                "123", "h1", "Visit purpose here", goodDate(), "09:00",
                "10:00", 51);
        assertTrue(high.containsKey("guestCount"));
    }

    @Test
    public void windowBeforeOpeningFails() {
        Map<String, String> errors = RequestValidator.validate("Ivan Ivanov",
                "123", "h1", "Visit purpose here", goodDate(), "07:00",
                "08:00", 1);
        assertTrue(errors.containsKey("timeFrom"));
    }

    @Test
    public void dateBeyondSixMonthsFails() {
        String far = LocalDate.now().plusMonths(7).toString();
        Map<String, String> errors = RequestValidator.validate("Ivan Ivanov",
                "123", "h1", "Visit purpose here", far, "09:00", "10:00", 1);
        assertTrue(errors.containsKey("visitDate"));
    }

    @Test
    public void validInputPasses() {
        Map<String, String> errors = RequestValidator.validate("Ivan Ivanov",
                "123456", "h1", "Business meeting", goodDate(), "09:00",
                "10:00", 2);
        assertEquals(0, errors.size());
    }
}
