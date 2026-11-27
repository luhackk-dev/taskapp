package br.taskapp.auth;

import br.taskapp.db.Database;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controle de Sessão em Login (Aula 8 — Innovation Lab SaaS Infrastructure).
 *
 * Regras de negócio implementadas:
 *  1. No início não há valor válido no token de autenticação (tokenVigente = '').
 *  2. index.jsp compõe o formulário de login.
 *  3. login.jsp sem usuário/senha, ou com credenciais incorretas, apresenta "token não autorizado".
 *  4. Com usuário e senha corretos, login.jsp grava no banco o ID da sessão como token vigente
 *     e expande o acesso (atributo de sessão "autorizacao" = ID da sessão).
 *  5. autorizo.jsp e demais páginas averiguam se o token da sessão confere COM O BANCO DE DADOS
 *     (e não apenas com a sessão em memória — slide 13 do PDF).
 *  6. Se a averiguação for incondizente, o token é invalidado e o acesso é negado.
 *
 * Decisões de segurança além do PDF:
 *  - Senha nunca vai para a sessão nem fica visível: só o token (ID da sessão) circula; o usuário é
 *    resolvido consultando o banco a partir do token (slide 29).
 *  - PBKDF2 com salt no lugar de MD5; comparação em tempo constante.
 *  - request.changeSessionId() no login (evita session fixation).
 *  - Um usuário tem um único token vigente: novo login derruba a sessão anterior.
 *  - Expiração por inatividade tanto na sessão do Tomcat quanto no banco (TIMEOUT_MINUTES).
 *  - Falha de banco = acesso negado (fail closed).
 */
public final class SessionControl {

    private static final Logger LOG = Logger.getLogger(SessionControl.class.getName());

    /** Atributo de sessão: contém o ID da sessão quando autorizada. */
    public static final String ATTR_AUTORIZACAO = "autorizacao";
    /** Valor que revoga a autorização na sessão local. */
    public static final String DESCABIDA = "descabida";
    private static final String ATTR_CSRF = "csrf";

    /** Deve ser igual ao session-timeout do web.xml. */
    public static final int TIMEOUT_MINUTES = 30;

    private static final int MAX_USUARIO = 50;
    private static final int MAX_SENHA = 200;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SessionControl() { }

    // ------------------------------------------------------------------ cabeçalhos

    /** Cabeçalhos de página autenticada: sem cache (voltar no navegador não reabre página protegida). */
    public static void cabecalhosSeguros(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
    }

    // ------------------------------------------------------------------ index.jsp

    /** @return true se a sessão atual traz autorização (regra de redirecionamento do index.jsp). */
    public static boolean sessaoMarcadaComoAutorizada(HttpSession session) {
        Object ses = session.getAttribute(ATTR_AUTORIZACAO);
        return ses instanceof String && ses.equals(session.getId());
    }

    // ------------------------------------------------------------------ login.jsp

    /** 1ª etapa do login.jsp: a sessão deixa de estar autorizada e o token vigente dela é revogado. */
    public static void tornarDescabida(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s == null) {
            return;
        }
        if (sessaoMarcadaComoAutorizada(s)) {
            revogarToken(s.getId());
        }
        s.setAttribute(ATTR_AUTORIZACAO, DESCABIDA);
    }

    /**
     * 2ª e 3ª etapas do login.jsp: averigua usuário/senha e atualiza o banco com o token da sessão.
     *
     * @return true se autorizado; false para qualquer entrada ausente ou incorreta
     */
    public static boolean autenticar(HttpServletRequest request, String usuario, String senha) {
        if (usuario == null || senha == null) {
            return false;
        }
        usuario = usuario.trim();
        if (usuario.isEmpty() || senha.isEmpty()
                || usuario.length() > MAX_USUARIO || senha.length() > MAX_SENHA) {
            return false;
        }

        HttpSession s = request.getSession(true);
        try (Connection c = Database.getConnection()) {
            String hashGravado = buscarHash(c, usuario);
            if (!PasswordHasher.verify(senha, hashGravado)) {
                return false;
            }

            String token = request.changeSessionId();            // novo ID após autenticar
            if (!registrarToken(c, usuario, token)) {
                return false;
            }
            s.setAttribute(ATTR_AUTORIZACAO, token);
            s.setAttribute(ATTR_CSRF, novoCsrf());
            s.setMaxInactiveInterval(TIMEOUT_MINUTES * 60);
            return true;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Falha ao autenticar", e);
            return false;
        }
    }

    // ------------------------------------------------------------------ autorizo.jsp e mais

    /**
     * 5ª e 6ª etapas: averigua o token da sessão contra o banco.
     *
     * @return o usuário dono do token, ou {@code null} se o acesso não for condizente
     *         (nesse caso o token é invalidado e a sessão encerrada)
     */
    public static String usuarioAutorizado(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s == null) {
            return null;
        }
        Object ses = s.getAttribute(ATTR_AUTORIZACAO);
        if (ses == null) {
            return null;                                          // nunca autenticou
        }
        if (!(ses instanceof String) || !ses.equals(s.getId())) {
            encerrar(request);                                    // incondizente: invalida
            return null;
        }

        String token = s.getId();
        try (Connection c = Database.getConnection()) {
            String usuario = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT usuario FROM autenticacaoMais "
                  + "WHERE tokenVigente = ? AND sessaoUltima = ? "
                  + "AND dataHoraUltimaAutorizacao >= NOW() - INTERVAL ? MINUTE")) {
                ps.setString(1, token);
                ps.setString(2, token);
                ps.setInt(3, TIMEOUT_MINUTES);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        usuario = rs.getString(1);
                    }
                }
            }
            if (usuario == null) {                                // token trocado, expirado ou removido
                encerrar(request);
                return null;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE autenticacaoMais SET dataHoraUltimaAutorizacao = NOW() "
                  + "WHERE tokenVigente = ? AND usuario = ?")) {
                ps.setString(1, token);
                ps.setString(2, usuario);
                ps.executeUpdate();
            }
            return usuario;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Falha ao averiguar token", e);
            return null;                                          // fail closed
        }
    }

    // ------------------------------------------------------------------ logout / invalidação

    /** Revoga o token no banco e destrói a sessão HTTP. */
    public static void encerrar(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s == null) {
            return;
        }
        revogarToken(s.getId());
        try {
            s.invalidate();
        } catch (IllegalStateException ja_invalidada) {
            // nada a fazer
        }
    }

    // ------------------------------------------------------------------ CSRF

    public static String csrf(HttpSession session) {
        Object v = session.getAttribute(ATTR_CSRF);
        return v instanceof String ? (String) v : "";
    }

    public static boolean csrfValido(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        String dado = request.getParameter("_csrf");
        if (s == null || dado == null) {
            return false;
        }
        String esperado = csrf(s);
        return !esperado.isEmpty()
                && MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                                         dado.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ banco

    private static String buscarHash(Connection c, String usuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT senha FROM autenticacaoMais WHERE usuario = ?")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static boolean registrarToken(Connection c, String usuario, String token) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE autenticacaoMais SET tokenVigente = ?, sessaoUltima = ?, "
              + "dataHoraUltimaAutorizacao = NOW() WHERE usuario = ?")) {
            ps.setString(1, token);
            ps.setString(2, token);
            ps.setString(3, usuario);
            return ps.executeUpdate() == 1;
        }
    }

    /** Volta o token ao estado inicial (sem valor válido). Só afeta a linha que ainda tem esse token. */
    private static void revogarToken(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE autenticacaoMais SET tokenVigente = '', sessaoUltima = NULL, "
                   + "dataHoraUltimaAutorizacao = NULL WHERE tokenVigente = ?")) {
            ps.setString(1, token);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Falha ao revogar token", e);
        }
    }

    private static String novoCsrf() {
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
