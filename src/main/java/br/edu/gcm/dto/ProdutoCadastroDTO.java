package br.edu.gcm.dto;

import java.math.BigDecimal;
import br.edu.gcm.model.TipoProduto;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dados para cadastro de produto")
public record ProdutoCadastroDTO(
        @NotNull @Schema(description = "Código inteiro do produto", example = "123", requiredMode = Schema.RequiredMode.REQUIRED) Integer codigo,
        @NotNull @Schema(description = "Preço decimal do produto", example = "59.90", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal preco,
        @Schema(description = "Tipo do produto; NORMAL quando omitido") TipoProduto tipo,
        @Schema(description = "Estoque inicial do produto; zero quando omitido", example = "20") Integer estoque) {}
