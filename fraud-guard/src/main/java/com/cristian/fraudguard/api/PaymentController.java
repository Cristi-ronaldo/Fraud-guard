package com.cristian.fraudguard.api;

import com.cristian.fraudguard.api.dto.PaymentRequest;
import com.cristian.fraudguard.application.PaymentApplicationService;
import com.cristian.fraudguard.application.PaymentApplicationService.CreatePaymentResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST v1 de pagos.
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentApplicationService paymentService;

    public PaymentController(PaymentApplicationService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * Recibe un pago. Requiere el header Idempotency-Key.
     * Devuelve 202 Accepted porque la evaluacion es asincrona.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> createPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentRequest request) {

        CreatePaymentResult result = paymentService.create(idempotencyKey, request);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Idempotent-Replay", Boolean.toString(result.replay()));
        return ResponseEntity.status(result.statusCode()).headers(headers).body(result.body());
    }

    /** Consulta el estado de evaluacion de un pago. */
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> getPayment(@PathVariable String id) {
        return ResponseEntity.ok(paymentService.getPayment(id));
    }
}
