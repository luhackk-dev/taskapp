package br.taskapp.dao;

import br.taskapp.db.Database;
import br.taskapp.model.Tarefa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** CRUD de tarefas. Toda operação é filtrada pelo usuário dono da sessão autorizada. */
public final class TarefaDao {

    public static final int MAX_DESCRICAO = 255;

    public List<Tarefa> listar(String usuario) throws SQLException {
        String sql = "SELECT id, descricao, concluida, data_criacao FROM tarefas "
                   + "WHERE usuario = ? ORDER BY concluida, data_criacao DESC, id DESC";
        List<Tarefa> lista = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("data_criacao");
                    lista.add(new Tarefa(rs.getInt("id"), rs.getString("descricao"),
                            rs.getBoolean("concluida"), ts == null ? null : ts.toLocalDateTime()));
                }
            }
        }
        return lista;
    }

    public boolean criar(String usuario, String descricao) throws SQLException {
        if (descricao == null) {
            return false;
        }
        String d = descricao.trim();
        if (d.isEmpty() || d.length() > MAX_DESCRICAO) {
            return false;
        }
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO tarefas (usuario, descricao) VALUES (?, ?)")) {
            ps.setString(1, usuario);
            ps.setString(2, d);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean alternarConclusao(String usuario, int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE tarefas SET concluida = NOT concluida WHERE id = ? AND usuario = ?")) {
            ps.setInt(1, id);
            ps.setString(2, usuario);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean excluir(String usuario, int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM tarefas WHERE id = ? AND usuario = ?")) {
            ps.setInt(1, id);
            ps.setString(2, usuario);
            return ps.executeUpdate() == 1;
        }
    }
}
