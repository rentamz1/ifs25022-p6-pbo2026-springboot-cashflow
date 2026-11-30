package org.delcom.ifs25022springbootcashflow.adapter;

import org.delcom.ifs25022springbootcashflow.adapter.presenter.FinancePresenter;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinancePresenterTest {
    @Test
    void formatDateTimeUsesDayMonthYearAndHandlesNull() {
        assertEquals("30/11/2026 08:05",
                FinancePresenter.formatDateTime(LocalDateTime.of(2026, 11, 30, 8, 5)));
        assertEquals("-", FinancePresenter.formatDateTime(null));
    }
}
