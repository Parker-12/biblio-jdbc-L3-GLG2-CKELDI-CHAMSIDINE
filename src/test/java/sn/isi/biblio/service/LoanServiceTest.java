package sn.isi.biblio.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests sans base de données : calcul de la pénalité (100 FCFA par jour de retard). */
class LoanServiceTest {

    private static final LocalDate DUE = LocalDate.of(2026, 12, 10);

    @Test
    void noPenaltyWhenReturnedOnTime() {
        assertEquals(0, LoanService.computePenalty(DUE, DUE.minusDays(3)));
    }

    @Test
    void noPenaltyOnTheDueDate() {
        assertEquals(0, LoanService.computePenalty(DUE, DUE));
    }

    @Test
    void oneDayLateCosts100() {
        assertEquals(100, LoanService.computePenalty(DUE, DUE.plusDays(1)));
    }

    @Test
    void sixDaysLateCost600() {
        assertEquals(600, LoanService.computePenalty(DUE, DUE.plusDays(6)));
    }

    @Test
    void penaltyIsCountedAcrossMonths() {
        assertEquals(3_000, LoanService.computePenalty(DUE, DUE.plusDays(30)));
    }
}
