package br.taskapp.model;

import java.time.LocalDateTime;

public final class Tarefa {

    private final int id;
    private final String descricao;
    private final boolean concluida;
    private final LocalDateTime dataCriacao;

    public Tarefa(int id, String descricao, boolean concluida, LocalDateTime dataCriacao) {
        this.id = id;
        this.descricao = descricao;
        this.concluida = concluida;
        this.dataCriacao = dataCriacao;
    }

    public int getId() { return id; }
    public String getDescricao() { return descricao; }
    public boolean isConcluida() { return concluida; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
}
