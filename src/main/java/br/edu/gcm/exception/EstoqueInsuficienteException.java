package br.edu.gcm.exception;

public class EstoqueInsuficienteException extends RuntimeException {
    public EstoqueInsuficienteException(Integer codigo) { super("Estoque insuficiente para o produto " + codigo); }
}
