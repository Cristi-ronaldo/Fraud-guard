package com.cristian.fraudguard.domain.rules;

import com.cristian.fraudguard.domain.model.Payment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Regla: montos altos incrementan el riesgo.
 * - Mas de 1000 -> +40
 * - Mas de 500  -> +20
 */
@Component
public class AmountThresholdRule implements RiskRule {

    private static final BigDecimal HIGH_AMOUNT = new BigDecimal("1000");
    private static final BigDecimal MEDIUM_AMOUNT = new BigDecimal("500");

    @Override
    public String name() {
        return "AMOUNT_THRESHOLD";
    }

    @Override
    public RuleResult evaluate(RiskContext context) {
        Payment payment = context.payment();
        if (payment.getAmount() == null) {
            return RuleResult.notTriggered(name());
        }
        if (payment.getAmount().compareTo(HIGH_AMOUNT) > 0) {
            return RuleResult.triggered(name(), 40,
                    "Monto elevado: " + payment.getAmount() + " " + payment.getCurrency());
        }
        if (payment.getAmount().compareTo(MEDIUM_AMOUNT) > 0) {
            return RuleResult.triggered(name(), 20,
                    "Monto medio-alto: " + payment.getAmount() + " " + payment.getCurrency());
        }
        return RuleResult.notTriggered(name());
    }
}
