package cz.fit.mit.Animal_Habitat_Sightings.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registers the {@link DatabaseConnectionInterceptor}.
 *
 * <p>The home page is left alone as well: it decides by itself whether to
 * show the dashboard or the connection form, so it must not be redirected
 * away before it can decide.
 *
 * <p>The connection form itself, the static resources and the error page are
 * left alone too: the form has to stay reachable while the database is
 * down, and it would be useless without its stylesheet and scripts.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final DatabaseConnectionInterceptor databaseConnectionInterceptor;

    public WebConfig(DatabaseConnectionInterceptor databaseConnectionInterceptor) {
        this.databaseConnectionInterceptor = databaseConnectionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(databaseConnectionInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/",
                        "/database",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/favicon.ico",
                        "/error");
    }
}
