package com.cristian.fraudguard.domain.rules;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Regla: multiples pagos en pocos segundos (velocidad).
 * Aporta +35 cuando se supera el maximo configurado en la ventana.
 */
@Component
public class VelocityRule implements RiskRule {

    private final int maxPayments;

    public VelocityRule(@Value("${app.risk.velocity-max-payments:3}") int maxPayments) {
        this.maxPayments = maxPayments;
    }

    @Override
    public String name() {
        return "VELOCITY";
    }

    @Override
    public RuleResult evaluate(RiskContext context) {
        if (context.paymentsLastMinute() > maxPayments) {
            return RuleResult.triggered(name(), 35,
                    "Velocidad alta: " + context.paymentsLastMinute() + " pagos en la ventana");
        }
        return RuleResult.notTriggered(name());
    }
}
