package com.bancoandinodefomento.transferencias.usecase;

public final class TransferMessages {
    public static final String INVALID_DATA = "Los datos de la solicitud no son válidos.";
    public static final String INSUFFICIENT_BALANCE = "La cuenta no tiene saldo disponible suficiente.";
    public static final String ACCOUNT_NOT_ACTIVE = "La cuenta de origen no está activa.";
    public static final String DAILY_LIMIT_EXCEEDED = "El límite diario de %s COP fue excedido.";
    public static final String TRANSFER_NOT_FOUND = "La transferencia no existe.";
    public static final String ACCOUNT_NOT_FOUND = "La cuenta no existe.";
    public static final String IDEMPOTENCY_CONFLICT =
            "La clave de idempotencia ya fue utilizada con otros datos.";
    public static final String CONCURRENT_UPDATE =
            "No fue posible completar la operación por concurrencia. Intente nuevamente.";

    private TransferMessages() {
    }
}
