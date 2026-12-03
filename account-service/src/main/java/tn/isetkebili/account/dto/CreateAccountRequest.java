package tn.isetkebili.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotBlank String accountNumber,
        @NotNull @Positive Long customerId,
        @NotNull @DecimalMin(value = "0.000", inclusive = true) @Digits(integer = 16, fraction = 3) BigDecimal balance
) {
}
