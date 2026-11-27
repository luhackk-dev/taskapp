<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ include file="/WEB-INF/jspf/guard.jspf" %>
<%@ page import="br.taskapp.util.Html" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>TaskApp — Acesso autorizado</title>
    <link rel="stylesheet" href="assets/style.css">
</head>
<body>
<%@ include file="/WEB-INF/jspf/nav.jspf" %>
    <main class="conteudo">
        <h1>Acesso autorizado</h1>
        <p>Olá, <strong><%= Html.esc(usuario) %></strong>. Sua sessão está ativa e o token foi
           confirmado no banco de dados. Ela expira após
           <%= SessionControl.TIMEOUT_MINUTES %> minutos sem uso, ou se você entrar em outro lugar.</p>
        <p><a class="botao" href="tarefas.jsp">Ir para minhas tarefas</a></p>
    </main>
</body>
</html>
