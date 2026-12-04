package com.cristian.fraudguard.domain.service;

import com.cristian.fraudguard.domain.model.FraudDecision;
import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.RiskScore;
import com.cristian.fraudguard.domain.model.User;
import com.cristian.fraudguard.domain.rules.AmountThresholdRule;
import com.cristian.fraudguard.domain.rules.BlacklistRule;
import com.cristian.fraudguard.domain.rules.RiskContext;
import com.cristian.fraudguard.domain.rules.RiskRule;
import com.cristian.fraudguard.domain.rules.UnusualCountryRule;
import com.cristian.fraudguard.domain.rules.VelocityRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class FraudEvaluationServiceTest {

    private final List<RiskRule> rules = List.of(
            new AmountThresholdRule(),
            new UnusualCountryRule(),
            new VelocityRule(3),
            new BlacklistRule());

    private final FraudEvaluationService service = new FraudEvaluationService(rules, 70, 40);

    private final User normalUser = new User("u-1", "ana@example.com", false, Set.of("ES", "US"), 0);

    private RiskContext context(BigDecimal amount, String country, boolean blacklisted, int recent) {
        Payment payment = Payment.pending("p-1", "u-1", amount, "EUR", country, "1.1.1.1");
        User user = blacklisted
                ? new User("u-1", "ana@example.com", true, Set.of("ES"), 100)
                : normalUser;
        return new RiskContext(payment, user, recent);
    }

    @Test
    void lowRiskPaymentIsApproved() {
        RiskScore score = service.evaluate(context(new BigDecimal("50"), "ES", false, 1));
        assertThat(score.score()).isZero();
        assertThat(service.decide(score)).isEqualTo(FraudDecision.APPROVE);
    }

    @Test
    void mediumRiskPaymentGoesToReview() {
        // Monto medio (+20) + pais inusual (+30) = 50 -> REVIEW
        RiskScore score = service.evaluate(context(new BigDecimal("700"), "FR", false, 1));
        assertThat(score.score()).isEqualTo(50);
        assertThat(service.decide(score)).isEqualTo(FraudDecision.REVIEW);
    }

    @Test
    void blacklistedUserIsBlocked() {
        RiskScore score = service.evaluate(context(new BigDecimal("100"), "ES", true, 1));
        assertThat(score.score()).isGreaterThanOrEqualTo(100);
        assertThat(service.decide(score)).isEqualTo(FraudDecision.BLOCK);
    }

    @Test
    void velocityAndHighAmountTriggersBlock() {
        // Monto alto (+40) + velocidad (+35) = 75 -> BLOCK
        RiskScore score = service.evaluate(context(new BigDecimal("2000"), "ES", false, 5));
        assertThat(score.score()).isEqualTo(75);
        assertThat(service.decide(score)).isEqualTo(FraudDecision.BLOCK);
    }

    @Test
    void reasonsExplainTriggeredRules() {
        RiskScore score = service.evaluate(context(new BigDecimal("2000"), "FR", false, 5));
        assertThat(score.reasons()).hasSize(3);
        assertThat(score.reasons()).anyMatch(r -> r.startsWith("AMOUNT_THRESHOLD"));
    }
}
