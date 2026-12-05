package br.edu.gcm.dto;

import java.math.BigDecimal;
import br.edu.gcm.model.TipoProduto;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Produto cadastrado")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProdutoDTO(@Schema(example = "123") Integer codigo,
                         @Schema(example = "59.90") BigDecimal preco,
                         @Schema(example = "0") Integer estoque,
                         TipoProduto tipo,
                         Integer pontuacaoPopularidade) {}
