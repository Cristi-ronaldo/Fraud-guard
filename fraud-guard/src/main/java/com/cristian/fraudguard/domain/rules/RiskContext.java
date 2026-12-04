package com.cristian.fraudguard.domain.rules;

import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.User;

/**
 * Contexto que reciben todas las reglas: pago, usuario y datos de velocidad.
 *
 * @param payment            pago a evaluar
 * @param user               usuario asociado (puede ser null si no existe)
 * @param paymentsLastMinute numero de pagos del usuario en la ventana de velocidad
 */
public record RiskContext(Payment payment, User user, int paymentsLastMinute) {
}
