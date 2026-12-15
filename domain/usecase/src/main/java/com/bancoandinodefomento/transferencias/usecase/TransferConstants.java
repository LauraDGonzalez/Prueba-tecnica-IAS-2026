package com.bancoandinodefomento.transferencias.usecase;

import java.math.BigDecimal;
import java.time.ZoneId;

public final class TransferConstants {
    public static final BigDecimal MAX_DAILY_TRANSFER_AMOUNT = new BigDecimal("10000000");
    public static final BigDecimal GMF_RATE = new BigDecimal("0.004");
    public static final int UVT_VALUE_2026 = 52374;
    public static final int EXEMPT_UVT_LIMIT = 350;
    public static final BigDecimal EXEMPT_AMOUNT_LIMIT =
            BigDecimal.valueOf((long) UVT_VALUE_2026 * EXEMPT_UVT_LIMIT);
    public static final int MIN_PAGE_SIZE = 1;
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_COMMIT_ATTEMPTS = 32;
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Bogota");

    private TransferConstants() {
    }
}
