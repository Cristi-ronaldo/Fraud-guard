package com.cristian.fraudguard.api.dto;

/**
 * DTO de salida para el score de riesgo de un usuario.
 */
public record RiskResponse(
        String userId,
        int riskScore,
        String level,
        boolean blacklisted
) {
}
