package com.example.informationsystemslab1.config;

import com.example.informationsystemslab1.enums.Role;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ID_PATTERN = "{id:[0-9]+}";
    private static final String[] RESOURCES = {"labworks", "disciplines", "locations", "persons"};

    private static final String[] GET_BY_ID_PATHS = Arrays.stream(RESOURCES)
            .map(resource -> "/api/" + resource + "/" + ID_PATTERN)
            .toArray(String[]::new);
    private static final String[] READ_ROLES = {Role.STUDENT.name(), Role.TEACHER.name(), Role.ADMIN.name()};
    private static final String[] EDIT_ROLES = {Role.TEACHER.name(), Role.ADMIN.name()};

    @Value("${cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigin;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(new AndRequestMatcher(
                                new DispatcherTypeRequestMatcher(DispatcherType.ASYNC),
                                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/events")
                        )).permitAll()
                        .requestMatchers(HttpMethod.GET, GET_BY_ID_PATHS).denyAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers("/api/users/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/import-history", "/api/import-history/{id}/file")
                                .hasAnyRole(EDIT_ROLES)
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(READ_ROLES)
                        .requestMatchers(HttpMethod.POST, "/api/**").hasAnyRole(EDIT_ROLES)
                        .requestMatchers(HttpMethod.PUT, "/api/**").hasAnyRole(EDIT_ROLES)
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasAnyRole(EDIT_ROLES)
                        .anyRequest().denyAll()
                )

                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(List.of(allowedOrigin));
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
                    config.setAllowCredentials(true);
                    return config;
                }))

                // токен в cookie XSRF-TOKEN, каждый POST/PUT/DELETE обязан вернуть его в заголовке X-XSRF-TOKEN, иначе 403.
                .csrf(csrf -> csrf.spa())

                // отказы в доступе по дефолту обрабатываются в фильтрах, до Spring MVC
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, ex) ->
                                resolver.resolveException(request, response, null, ex))
                        .accessDeniedHandler((request, response, ex) ->
                                resolver.resolveException(request, response, null, ex))
                )

                .logout(logout ->
                        logout.logoutUrl("/api/auth/logout").logoutSuccessHandler(
                                new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)
                        )
          );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
