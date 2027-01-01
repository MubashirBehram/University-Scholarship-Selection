package edu.university.scholarship.web;

import edu.university.scholarship.config.StaffUser;
import edu.university.scholarship.config.StaffUserDao;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;

// Protects the REST API. A caller is accepted in one of two ways:
// 1. HTTP Basic authentication with a staff username (or email) and password, e.g. from Postman or curl.
// 2. The staff member's browser session plus the X-CSRF-Token header, used by the API page.
@WebFilter("/api/*")
public class ApiAuthFilter implements Filter {
    private static final Logger LOGGER = Logger.getLogger(ApiAuthFilter.class.getName());

    private final StaffUserDao staffUsers = new StaffUserDao();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        httpResponse.setHeader("Cache-Control", "no-store");

        String csrfHeader = httpRequest.getHeader("X-CSRF-Token");
        boolean allowed;
        try {
            allowed = csrfHeader != null
                    ? Web.staffId(httpRequest) > 0 && Web.csrfMatches(httpRequest, csrfHeader)
                    : validBasicLogin(httpRequest.getHeader("Authorization"));
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "API sign-in failed because of the database.", ex);
            ApiServlet.sendError(httpResponse, 500, "The server could not complete the request.");
            return;
        }

        if (!allowed) {
            if (csrfHeader == null) {
                httpResponse.setHeader("WWW-Authenticate", "Basic realm=\"Scholarship API\", charset=\"UTF-8\"");
            }
            ApiServlet.sendError(httpResponse, 401, "Sign in with a staff username and password.");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean validBasicLogin(String header) throws SQLException {
        String[] login = readBasicHeader(header);
        if (login == null) {
            return false;
        }
        StaffUser user = staffUsers.authenticate(login[0], login[1]);
        return user != null;
    }

    // "Basic dXNlcjpwYXNz" holds "user:pass" in Base64. Returns {user, pass}, or null if it is malformed.
    static String[] readBasicHeader(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return null;
        }
        try {
            String text = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
            int colon = text.indexOf(':');
            return colon < 1 ? null : new String[] {text.substring(0, colon), text.substring(colon + 1)};
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
