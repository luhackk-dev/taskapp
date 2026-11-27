<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ include file="/WEB-INF/jspf/guard.jspf" %>
<%@ page import="java.util.List, java.time.format.DateTimeFormatter" %>
<%@ page import="br.taskapp.dao.TarefaDao, br.taskapp.model.Tarefa, br.taskapp.util.Html" %>
<%
    request.setCharacterEncoding("UTF-8");
    TarefaDao dao = new TarefaDao();

    if ("POST".equals(request.getMethod())) {
        if (!SessionControl.csrfValido(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String acao = request.getParameter("acao");
        try {
            if ("criar".equals(acao)) {
                dao.criar(usuario, request.getParameter("descricao"));
            } else if ("alternar".equals(acao)) {
                dao.alternarConclusao(usuario, Integer.parseInt(request.getParameter("id")));
            } else if ("excluir".equals(acao)) {
                dao.excluir(usuario, Integer.parseInt(request.getParameter("id")));
            }
        } catch (NumberFormatException e) {
            // id inválido: ignora
        }
        response.sendRedirect("tarefas.jsp");   // Post/Redirect/Get
        return;
    }

    List<Tarefa> tarefas = dao.listar(usuario);
    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    String csrf = Html.esc(SessionControl.csrf(session));
%>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>TaskApp — Tarefas</title>
    <link rel="stylesheet" href="assets/style.css">
</head>
<body>
<%@ include file="/WEB-INF/jspf/nav.jspf" %>
    <main class="conteudo">
        <h1>Minhas tarefas</h1>

        <form action="tarefas.jsp" method="post" class="nova">
            <input type="hidden" name="_csrf" value="<%= csrf %>">
            <input type="hidden" name="acao" value="criar">
            <input type="text" name="descricao" maxlength="<%= TarefaDao.MAX_DESCRICAO %>"
                   placeholder="Descreva a nova tarefa" required>
            <button type="submit">Adicionar</button>
        </form>

<% if (tarefas.isEmpty()) { %>
        <p class="vazio">Nenhuma tarefa ainda.</p>
<% } else { %>
        <ul class="tarefas">
<%   for (Tarefa t : tarefas) { %>
            <li class="<%= t.isConcluida() ? "feita" : "" %>">
                <form action="tarefas.jsp" method="post" class="alterna">
                    <input type="hidden" name="_csrf" value="<%= csrf %>">
                    <input type="hidden" name="acao" value="alternar">
                    <input type="hidden" name="id" value="<%= t.getId() %>">
                    <button type="submit" class="check" title="<%= t.isConcluida() ? "Reabrir" : "Concluir" %>"
                            aria-label="<%= t.isConcluida() ? "Reabrir tarefa" : "Concluir tarefa" %>">
                        <%= t.isConcluida() ? "&#10003;" : "" %>
                    </button>
                </form>
                <div class="texto">
                    <span class="desc"><%= Html.esc(t.getDescricao()) %></span>
                    <small><%= t.getDataCriacao() == null ? "" : t.getDataCriacao().format(fmt) %></small>
                </div>
                <form action="tarefas.jsp" method="post" onsubmit="return confirm('Excluir esta tarefa?');">
                    <input type="hidden" name="_csrf" value="<%= csrf %>">
                    <input type="hidden" name="acao" value="excluir">
                    <input type="hidden" name="id" value="<%= t.getId() %>">
                    <button type="submit" class="perigo">Excluir</button>
                </form>
            </li>
<%   } %>
        </ul>
<% } %>
    </main>
</body>
</html>
