package com.cristian.fraudguard.domain.rules;

import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Regla: el pago proviene de un pais distinto a los habituales del usuario.
 * Aporta +30.
 */
@Component
public class UnusualCountryRule implements RiskRule {

    @Override
    public String name() {
        return "UNUSUAL_COUNTRY";
    }

    @Override
    public RuleResult evaluate(RiskContext context) {
        Payment payment = context.payment();
        User user = context.user();
        if (user == null || payment.getCountry() == null || user.getUsualCountries().isEmpty()) {
            return RuleResult.notTriggered(name());
        }
        boolean usual = user.getUsualCountries().stream()
                .anyMatch(c -> c.equalsIgnoreCase(payment.getCountry()));
        if (!usual) {
            return RuleResult.triggered(name(), 30,
                    "Pais inusual: " + payment.getCountry());
        }
        return RuleResult.notTriggered(name());
    }
}
