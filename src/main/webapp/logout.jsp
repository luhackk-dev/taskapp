<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ page import="br.taskapp.auth.SessionControl" %>
<%
    request.setCharacterEncoding("UTF-8");
    SessionControl.cabecalhosSeguros(response);

    // Só encerra por POST com token CSRF válido (evita logout forçado por link externo).
    if ("POST".equals(request.getMethod()) && SessionControl.csrfValido(request)) {
        SessionControl.encerrar(request);
        response.sendRedirect("index.jsp");
    } else {
        response.sendRedirect("autorizo.jsp");
    }
%>
