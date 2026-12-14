package com.fengplus.meal.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

public interface StatsService {

    Map<String, Object> daily(Long userId, LocalDate date);

    Map<String, Object> weekly(Long userId, LocalDate date);

    Map<String, Object> monthly(Long userId, YearMonth month);
}
