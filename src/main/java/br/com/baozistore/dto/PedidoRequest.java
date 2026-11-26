package br.com.baozistore.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PedidoRequest(
    @NotNull(message = "O cliente é obrigatório.")
    @Positive(message = "O ID do cliente deve ser positivo.") Long clienteId,
    @NotNull(message = "O produto é obrigatório.")
    @Positive(message = "O ID do produto deve ser positivo.") Long produtoId,
    @NotNull(message = "A quantidade é obrigatória.")
    @Positive(message = "A quantidade deve ser maior que zero.") Integer quantidade
) { }
