package br.edu.gcm.controller;

import br.edu.gcm.service.ProdutoService;
import br.edu.gcm.mapper.ProdutoMapper;
import br.edu.gcm.dto.ProdutoCadastroDTO;
import br.edu.gcm.dto.ProdutoDTO;
import br.edu.gcm.dto.ReajusteDTO;
import br.edu.gcm.dto.EstoqueDTO;
import br.edu.gcm.dto.ErroDTO;
import br.edu.gcm.dto.ErroEstoqueDTO;
import br.edu.gcm.dto.MovimentacaoEstoqueDTO;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/loja/produto")
public class ProdutoController {
    private final ProdutoService service;
    private final ProdutoMapper mapper;

    public ProdutoController(ProdutoService service, ProdutoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(summary = "Cadastrar produto", description = "Cria um produto com o estoque inicial informado ou zero quando omitido.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Produto criado", content = @Content(schema = @Schema(implementation = ProdutoDTO.class))),
        @ApiResponse(responseCode = "400", description = "Campo obrigatório ausente, tipo inválido, preço ou estoque inicial negativo", content = @Content(schema = @Schema(implementation = ErroDTO.class))),
        @ApiResponse(responseCode = "409", description = "Código já cadastrado", content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    })
    @PostMapping
    public ResponseEntity<ProdutoDTO> cadastrar(@Valid @RequestBody ProdutoCadastroDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.paraDTO(service.cadastrar(mapper.paraEntidade(dados))));
    }

    @Operation(summary = "Consultar estoque", description = "Consulta a quantidade em estoque pelo código do produto.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estoque consultado", content = @Content(schema = @Schema(implementation = EstoqueDTO.class))),
        @ApiResponse(responseCode = "400", description = "Código inválido", content = @Content(schema = @Schema(implementation = ErroDTO.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    })
    @GetMapping("/{codigo}/estoque")
    public EstoqueDTO consultarEstoque(@PathVariable Integer codigo) {
        return mapper.paraEstoqueDTO(service.buscar(codigo));
    }

    @Operation(summary = "Registrar entrada de estoque", description = "Soma a quantidade informada ao estoque atual do produto.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estoque atualizado", content = @Content(schema = @Schema(implementation = EstoqueDTO.class))),
        @ApiResponse(responseCode = "400", description = "Quantidade ausente, não inteira ou menor que 1", content = @Content(schema = @Schema(implementation = ErroDTO.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    })
    @PutMapping("/{codigo}/entrada")
    public EstoqueDTO entrada(@PathVariable Integer codigo, @Valid @RequestBody MovimentacaoEstoqueDTO dados) {
        return mapper.paraEstoqueDTO(service.entrada(codigo, dados.quantidade()));
    }

    @Operation(summary = "Registrar saída de estoque", description = "Subtrai a quantidade informada do estoque, que não pode ficar negativo. Se der erro, o estoque não muda.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estoque atualizado", content = @Content(schema = @Schema(implementation = EstoqueDTO.class))),
        @ApiResponse(responseCode = "400", description = "Quantidade ausente, não inteira ou menor que 1", content = @Content(schema = @Schema(implementation = ErroDTO.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado", content = @Content(schema = @Schema(implementation = ErroDTO.class))),
        @ApiResponse(responseCode = "409", description = "Estoque insuficiente", content = @Content(schema = @Schema(implementation = ErroEstoqueDTO.class)))
    })
    @PutMapping("/{codigo}/saida")
    public EstoqueDTO saida(@PathVariable Integer codigo, @Valid @RequestBody MovimentacaoEstoqueDTO dados) {
        return mapper.paraEstoqueDTO(service.saida(codigo, dados.quantidade()));
    }

    @Operation(summary = "Reajustar preço dos importados", description = "Aplica a taxa percentual ao preço de todos os produtos importados. Os demais tipos não mudam.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produtos importados com o novo preço", content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProdutoDTO.class)))),
        @ApiResponse(responseCode = "400", description = "Taxa ausente, não numérica ou menor que -100", content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    })
    @PutMapping("/reajuste")
    public List<ProdutoDTO> reajustar(@Valid @RequestBody ReajusteDTO dados) {
        return service.reajustarImportados(dados.taxa()).stream().map(mapper::paraDTO).toList();
    }
}
