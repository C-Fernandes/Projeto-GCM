package br.edu.gcm.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dados para reajuste de preço dos produtos importados")
public record ReajusteDTO(
        @NotNull @Schema(description = "Taxa percentual do reajuste, maior ou igual a -100", example = "10.5", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal taxa) {}
