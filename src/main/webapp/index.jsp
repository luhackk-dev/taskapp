<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ page import="br.taskapp.auth.SessionControl" %>
<%
    SessionControl.cabecalhosSeguros(response);

    // Sessão que já carrega autorização passa por login.jsp, que a coloca como "descabida"
    // e exige nova autenticação (index.jsp é sempre o início do fluxo).
    if (SessionControl.sessaoMarcadaComoAutorizada(session)) {
        response.sendRedirect("login.jsp");
        return;
    }
%>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>LOGIN...</title>
    <link rel="stylesheet" href="assets/style.css">
</head>
<body class="centro">
    <main class="cartao">
        <h1>TaskApp</h1>
        <form action="login.jsp" method="post" autocomplete="off">
            <label for="user">USER</label>
            <input type="text" id="user" name="user" maxlength="50" required autofocus>

            <label for="password">PASSWORD</label>
            <input type="password" id="password" name="password" maxlength="200" required>

            <button type="submit">ENTRAR NO SISTEMA COM SESSÃO</button>
        </form>
    </main>
</body>
</html>
