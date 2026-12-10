package com.studytracker.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.studytracker.enums.MetricType;

/**
 * Regra de negocio 1: calculo de progresso por tipo de metrica.
 * Classe pura (sem Spring) para facilitar os testes.
 */
public final class ProgressCalculator {

    private static final BigDecimal SIXTY = BigDecimal.valueOf(60);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private ProgressCalculator() {
    }

    /**
     * HORAS: soma dos minutos / 60. QUESTOES: soma de questionsDone.
     * Sempre derivado da soma dos registros (regra 3), nunca incrementado manualmente.
     */
    public static BigDecimal currentValue(MetricType type, long totalMinutes, long totalQuestions) {
        if (type == MetricType.HORAS) {
            return BigDecimal.valueOf(totalMinutes).divide(SIXTY, 2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(totalQuestions).setScale(2, RoundingMode.HALF_UP);
    }

    /** progressPercentage = min(100, current / target * 100), com 2 casas decimais. */
    public static double percentage(BigDecimal current, BigDecimal target) {
        if (current == null || target == null || target.signum() <= 0) {
            return 0.0;
        }
        BigDecimal pct = current.multiply(HUNDRED).divide(target, 2, RoundingMode.HALF_UP);
        return pct.min(HUNDRED).doubleValue();
    }

    public static boolean isComplete(BigDecimal current, BigDecimal target) {
        return current != null && target != null && current.compareTo(target) >= 0;
    }
}
