package com.cristian.fraudguard.domain.service;

import com.cristian.fraudguard.domain.model.FraudDecision;
import com.cristian.fraudguard.domain.model.RiskScore;
import com.cristian.fraudguard.domain.rules.RiskContext;
import com.cristian.fraudguard.domain.rules.RiskRule;
import com.cristian.fraudguard.domain.rules.RuleResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio de dominio que agrega el resultado de todas las reglas y decide.
 * No conoce Kafka, JPA ni HTTP: logica de negocio pura.
 */
@Service
public class FraudEvaluationService {

    private final List<RiskRule> rules;
    private final int blockThreshold;
    private final int reviewThreshold;

    public FraudEvaluationService(List<RiskRule> rules,
                                  @Value("${app.risk.block-threshold:70}") int blockThreshold,
                                  @Value("${app.risk.review-threshold:40}") int reviewThreshold) {
        // Orden estable por nombre para que el resultado sea reproducible.
        this.rules = rules.stream()
                .sorted(Comparator.comparing(RiskRule::name))
                .toList();
        this.blockThreshold = blockThreshold;
        this.reviewThreshold = reviewThreshold;
    }

    /** Aplica todas las reglas y devuelve el RiskScore agregado. */
    public RiskScore evaluate(RiskContext context) {
        List<String> reasons = new ArrayList<>();
        int total = 0;
        for (RiskRule rule : rules) {
            RuleResult result = rule.evaluate(context);
            if (result.triggered()) {
                total += result.score();
                reasons.add(result.rule() + ": " + result.reason());
            }
        }
        return RiskScore.of(total, reasons);
    }

    /** Traduce el RiskScore a una decision de negocio. */
    public FraudDecision decide(RiskScore riskScore) {
        if (riskScore.score() >= blockThreshold) {
            return FraudDecision.BLOCK;
        }
        if (riskScore.score() >= reviewThreshold) {
            return FraudDecision.REVIEW;
        }
        return FraudDecision.APPROVE;
    }

    /** Atajo: evalua y decide en una sola llamada. */
    public EvaluationResult evaluateAndDecide(RiskContext context) {
        RiskScore score = evaluate(context);
        return new EvaluationResult(score, decide(score));
    }

    /** Resultado combinado de evaluacion + decision. */
    public record EvaluationResult(RiskScore riskScore, FraudDecision decision) {
    }
}
