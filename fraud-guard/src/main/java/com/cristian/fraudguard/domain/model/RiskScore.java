package com.cristian.fraudguard.domain.model;

import java.util.List;

/**
 * Resultado agregado de aplicar todas las reglas de riesgo a un pago.
 *
 * @param score   puntuacion total (puede superar 100 si varias reglas disparan)
 * @param level   nivel cualitativo
 * @param reasons motivos legibles de cada regla que disparo
 */
public record RiskScore(int score, RiskLevel level, List<String> reasons) {

    public RiskScore {
        reasons = reasons == null ? List.of() : List.copyOf(reasons);
    }

    public static RiskScore of(int score, List<String> reasons) {
        RiskLevel level;
        if (score >= 70) {
            level = RiskLevel.HIGH;
        } else if (score >= 40) {
            level = RiskLevel.MEDIUM;
        } else {
            level = RiskLevel.LOW;
        }
        return new RiskScore(score, level, reasons);
    }
}
