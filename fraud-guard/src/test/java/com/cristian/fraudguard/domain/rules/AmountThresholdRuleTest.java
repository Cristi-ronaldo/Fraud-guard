package com.cristian.fraudguard.domain.rules;

import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AmountThresholdRuleTest {

    private final AmountThresholdRule rule = new AmountThresholdRule();
    private final User user = new User("u-1", "a@b.com", false, Set.of("ES"), 0);

    private RiskContext contextWithAmount(String amount) {
        Payment payment = Payment.pending("p-1", "u-1", new BigDecimal(amount), "EUR", "ES", "1.1.1.1");
        return new RiskContext(payment, user, 0);
    }

    @Test
    void highAmountAddsFortyPoints() {
        RuleResult result = rule.evaluate(contextWithAmount("1500"));
        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(40);
    }

    @Test
    void mediumAmountAddsTwentyPoints() {
        RuleResult result = rule.evaluate(contextWithAmount("700"));
        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(20);
    }

    @Test
    void lowAmountDoesNotTrigger() {
        RuleResult result = rule.evaluate(contextWithAmount("100"));
        assertThat(result.triggered()).isFalse();
        assertThat(result.score()).isZero();
    }
}
