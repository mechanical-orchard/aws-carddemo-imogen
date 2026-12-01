package carddemo.web.access;

import carddemo.web.navigation.Access;
import carddemo.web.navigation.Handover;
import carddemo.web.navigation.Navigation;
import carddemo.web.navigation.Route;
import carddemo.web.navigation.Routes;
import carddemo.web.screen.FunctionKey;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Decides, before any controller runs, whether a request may reach the screen it asks for. The
 * decision depends only on the route table and the session, never on the HTTP method:
 *
 * <ul>
 *   <li>an open screen is let through;
 *   <li>any other screen without a signed-on user is redirected to the sign-on screen. For most
 *       screens the redirect tells the sign-on screen which screen was asked for and with which
 *       key, and the sign-on screen responds to that key; for the two menus it carries nothing
 *       ({@link Route#startHandsOver}), as in the original;
 *   <li>an administration screen with a signed-on user who is not an administrator is redirected
 *       to the main menu.
 * </ul>
 *
 * Nothing of the screen that was asked for runs in either case. Paths that are not in the
 * route table (static files, the error page) are not screens and pass.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AccessFilter extends OncePerRequestFilter {

    private final Routes routes;
    private final Navigation navigation;

    public AccessFilter(Routes routes, Navigation navigation) {
        this.routes = routes;
        this.navigation = navigation;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // The decoded, normalized path, as the controllers are matched: an encoded or padded
        // spelling of a URL must not slip past the table.
        String path = request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
        Optional<Route> route = routes.atPath(path);
        if (route.isEmpty() || route.get().access() == Access.OPEN) {
            chain.doFilter(request, response);
            return;
        }
        Optional<SignedOnUser> user = SignedOnUser.of(request);
        if (user.isEmpty()) {
            Handover start = route.get().startHandsOver()
                    ? Handover.from(route.get().program(), FunctionKey.of(request)) : null;
            redirect(request, response, navigation.address(request, routes.signOn().program(), start));
        } else if (route.get().access() == Access.ADMIN && !user.get().type().isAdmin()) {
            redirect(request, response, routes.of(UserType.USER.menuScreen()).url());
        } else {
            chain.doFilter(request, response);
        }
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, String address) {
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + address);
    }
}
