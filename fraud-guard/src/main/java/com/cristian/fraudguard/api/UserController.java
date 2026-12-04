package com.cristian.fraudguard.api;

import com.cristian.fraudguard.api.dto.RiskResponse;
import com.cristian.fraudguard.application.PaymentApplicationService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST v1 de usuarios.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final PaymentApplicationService paymentService;

    public UserController(PaymentApplicationService paymentService) {
        this.paymentService = paymentService;
    }

    /** Devuelve el score de riesgo actual del usuario. */
    @GetMapping(value = "/{id}/risk", produces = MediaType.APPLICATION_JSON_VALUE)
    public RiskResponse getUserRisk(@PathVariable String id) {
        return paymentService.getUserRisk(id);
    }
}
