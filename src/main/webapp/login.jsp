<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ page import="br.taskapp.auth.SessionControl" %>
<%
    request.setCharacterEncoding("UTF-8");
    SessionControl.cabecalhosSeguros(response);

    // 1ª etapa — o início: a sessão deixa de estar autorizada.
    SessionControl.tornarDescabida(request);

    // 2ª e 3ª etapas — AVERIGUAÇÃO e ATUALIZAÇÃO DO BD COM O TOKEN DA SESSÃO.
    // Credenciais só são aceitas por POST (nunca na URL).
    boolean autorizado = false;
    if ("POST".equals(request.getMethod())) {
        autorizado = SessionControl.autenticar(request,
                request.getParameter("user"), request.getParameter("password"));
    }
%>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>AVERIGUAÇÃO DO ACESSO</title>
    <link rel="stylesheet" href="assets/style.css">
</head>
<body class="centro">
    <main class="cartao">
<% if (autorizado) { %>
        <p class="ok">AUTORIZADO</p>
        <a class="botao" href="autorizo.jsp">ACESSE MAIS</a>
<% } else { %>
        <p class="erro">TOKEN NÃO ENCONTRADO. ASSINE OU ATUALIZE O PLANO...</p>
        <a class="botao secundario" href="index.jsp">VOLTAR AO LOGIN</a>
<% } %>
    </main>
</body>
</html>
