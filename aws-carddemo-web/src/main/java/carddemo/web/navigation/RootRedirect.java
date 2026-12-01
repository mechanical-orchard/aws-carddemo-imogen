package carddemo.web.navigation;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** The root of the application leads to the sign-on screen, where every session starts. */
@Configuration
public class RootRedirect implements WebMvcConfigurer {

    private final Routes routes;

    public RootRedirect(Routes routes) {
        this.routes = routes;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", routes.signOn().url());
    }
}
