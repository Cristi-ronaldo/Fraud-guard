package com.cristian.fraudguard.domain.rules;

/**
 * Contrato del patron Strategy: cada regla de fraude implementa esta interfaz
 * y es descubierta automaticamente por Spring como un bean.
 */
public interface RiskRule {

    /** Nombre unico de la regla. */
    String name();

    /** Evalua el contexto y devuelve el riesgo aportado. */
    RuleResult evaluate(RiskContext context);
}
