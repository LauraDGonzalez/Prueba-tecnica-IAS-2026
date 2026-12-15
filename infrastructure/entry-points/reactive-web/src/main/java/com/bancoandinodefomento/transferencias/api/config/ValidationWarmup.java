package com.bancoandinodefomento.transferencias.api.config;

import com.bancoandinodefomento.transferencias.api.dto.CreateTransferRequest;
import jakarta.validation.Validator;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class ValidationWarmup {
    private final Validator validator;

    public ValidationWarmup(Validator validator) {
        this.validator = validator;
    }

    @PostConstruct
    void warmValidationMetadata() {
        validator.validate(new CreateTransferRequest());
    }
}
