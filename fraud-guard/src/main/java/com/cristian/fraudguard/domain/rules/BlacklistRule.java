package com.cristian.fraudguard.domain.rules;

import com.cristian.fraudguard.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Regla: usuario en lista negra. Aporta +100 (bloqueo inmediato).
 */
@Component
public class BlacklistRule implements RiskRule {

    @Override
    public String name() {
        return "BLACKLIST";
    }

    @Override
    public RuleResult evaluate(RiskContext context) {
        User user = context.user();
        if (user != null && user.isBlacklisted()) {
            return RuleResult.triggered(name(), 100, "Usuario en lista negra");
        }
        return RuleResult.notTriggered(name());
    }
}
