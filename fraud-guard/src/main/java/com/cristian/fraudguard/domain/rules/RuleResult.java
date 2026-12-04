package com.cristian.fraudguard.domain.rules;

/**
 * Resultado de una regla individual.
 *
 * @param rule      nombre de la regla
 * @param triggered si la regla aporto riesgo
 * @param score     puntos aportados al RiskScore total
 * @param reason    explicacion legible
 */
public record RuleResult(String rule, boolean triggered, int score, String reason) {

    public static RuleResult notTriggered(String rule) {
        return new RuleResult(rule, false, 0, null);
    }

    public static RuleResult triggered(String rule, int score, String reason) {
        return new RuleResult(rule, true, score, reason);
    }
}
