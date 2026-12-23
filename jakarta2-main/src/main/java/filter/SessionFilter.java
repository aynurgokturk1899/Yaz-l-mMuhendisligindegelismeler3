package filter;

import enums.RoleEnum;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter(filterName = "SessionFilter", urlPatterns = {"/panel/*", "/app/*"})
public class SessionFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;
        HttpSession session = request.getSession(false);
        String url = request.getRequestURI();

        // 1. KRİTİK ADIM: PrimeFaces AJAX altyapısını ve statik kaynakları (CSS/JS) filtrenin tamamen dışında tut.
        // Bu kontrole yapılmazsa yapay zeka sayfası butonları veya sayfa tasarımları kilitlenir.
        if (url.contains("jakarta.faces.resource") || url.contains("/resources/")) {
            chain.doFilter(req, resp);
            return;
        }

        String loginPath = request.getContextPath() + "/auth/login.xhtml";

        entity.User user = (session != null) ? (entity.User) session.getAttribute("user") : null;
        boolean loggedIn = (user != null);

        // Giriş yapmamış kullanıcı kontroleü
        if (!loggedIn) {
            if (isAJAXRequest(request)) {
                sendAjaxRedirect(response, loginPath);
            } else {
                response.sendRedirect(loginPath);
            }
            return;
        }

        RoleEnum role = user.getRole();

        // 2. DÖNGÜ KONTROLÜ: Kullanıcı zaten gitmesi gereken dashboard sayfasındaysa yönlendirme yapma (chain.doFilter ile devam et).
        // Bu sayede sonsuz redirect döngüleri (Infinite Loop) engellenir.
        boolean zatenDoktorDashboard = url.contains("/panel/doctor_dashboard.xhtml");
        boolean zatenDiyetisyenDashboard = url.contains("/panel/dietitian_dashboard.xhtml");
        boolean zatenHastaDashboard = url.contains("/app/dashboard.xhtml");

        // PATIENT roleündeki kullanıcı /panel/ (uzman) sayfalarına erişmeye çalışırsa ve zaten kendi sayfasında değilse engelle
        if (url.contains("/panel/") && RoleEnum.PATIENT.equals(role)) {
            if (!zatenHastaDashboard) {
                response.sendRedirect(request.getContextPath() + "/app/dashboard.xhtml");
                return;
            }
        }

        // UZMAN (Doktor/Diyetisyen) kullanıcılar /app/ (patient) sayfalarına erişmeye çalışırsa engelle
        if (url.contains("/app/") && (RoleEnum.DOCTOR.equals(role) || RoleEnum.DIETITIAN.equals(role))) {
            if (RoleEnum.DOCTOR.equals(role) && !zatenDoktorDashboard) {
                response.sendRedirect(request.getContextPath() + "/panel/doctor_dashboard.xhtml");
                return;
            } else if (RoleEnum.DIETITIAN.equals(role) && !zatenDiyetisyenDashboard) {
                response.sendRedirect(request.getContextPath() + "/panel/dietitian_dashboard.xhtml");
                return;
            }
        }

        // Her şey yolundaysa isteğin hedefine gitmesine izin ver
        chain.doFilter(request, response);
    }

    private boolean isAJAXRequest(HttpServletRequest request) {
        return "partial/ajax".equals(request.getHeader("Faces-Request"));
    }

    private void sendAjaxRedirect(HttpServletResponse response, String url) throws IOException {
        response.setContentType("text/xml");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("<?xml version='1.0' encoding='UTF-8'?>"
                + "<partial-response><redirect url='" + url + "'/></partial-response>");
    }

    @Override public void init(FilterConfig filterConfig) throws ServletException {}
    @Override public void destroy() {}
}


