package br.edu.gcm.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Erro de estoque insuficiente")
public record ErroEstoqueDTO(@Schema(example = "Estoque insuficiente para o produto 123") String erro) {}
