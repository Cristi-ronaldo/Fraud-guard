package com.cristian.fraudguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio fraud-guard.
 *
 * <p>Arquitectura orientada a eventos:
 * API REST -> PaymentReceived -> Fraud Evaluator -> PaymentEvaluated -> Action Executor.</p>
 */
@SpringBootApplication
public class FraudGuardApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudGuardApplication.class, args);
    }
}
