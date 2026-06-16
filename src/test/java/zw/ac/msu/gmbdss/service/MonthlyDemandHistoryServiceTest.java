package zw.ac.msu.gmbdss.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonthlyDemandHistoryServiceTest {
    private final MonthlyDemandHistoryService service = new MonthlyDemandHistoryService();

    @Test
    void loadsTwelveMonthsEndingWithTheSelectedPreviousMonth() throws Exception {
        DemandForecastRequest request = service.loadPreviousMonths(
                "DPT-001",
                "FERT-AN50",
                LocalDate.of(2024, 12, 1));

        assertEquals(12, request.history().size());
        assertEquals(LocalDate.of(2024, 1, 1), request.history().get(0).date());
        assertEquals(LocalDate.of(2024, 12, 1), request.history().get(11).date());
    }

    @Test
    void explainsWhenTheSelectedMonthlyRecordDoesNotExist() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.loadPreviousMonths(
                        "DPT-999",
                        "FERT-AN50",
                        LocalDate.of(2024, 12, 1)));

        assertTrue(exception.getMessage().contains("No record was found"));
    }
}
