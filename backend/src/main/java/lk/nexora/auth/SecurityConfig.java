package lk.nexora.auth;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.session.*;
import org.springframework.security.web.context.*;
import org.springframework.security.web.csrf.*;

@Configuration
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            AccountDetailsService accountDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider();

        provider.setUserDetailsService(accountDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            CsrfTokenRepository csrfTokenRepository) {

        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfTokenRepository)
        ));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository contextRepository,
            CsrfTokenRepository csrfRepository,
UserAccountRepository userRepository) throws Exception {

        http
            .securityMatcher(
    "/api/auth/**",
    "/api/parent/**",
    "/api/admin/**",
    "/api/instructor/**"

            )

            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository))
                .addFilterBefore(
    new CredentialVersionFilter(userRepository),
    CsrfFilter.class
)

            .securityContext(context -> context
                .securityContextRepository(contextRepository))

            .authorizeHttpRequests(auth -> auth
    .requestMatchers(HttpMethod.GET,
        "/api/auth/csrf").permitAll()

    .requestMatchers(HttpMethod.POST,
        "/api/auth/login",
        "/api/auth/register/parent",
        "/api/auth/register/student",
        "/api/auth/register/admin",
        "/api/auth/register/instructor",
"/api/auth/recovery/password/request",
"/api/auth/recovery/password/reset").permitAll()

    .requestMatchers("/api/parent/**").hasRole("PARENT")
    .requestMatchers("/api/admin/**").hasRole("ADMIN")
    .requestMatchers("/api/instructor/**").hasRole("INSTRUCTOR")
    .anyRequest().authenticated())

            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .requestCache(cache -> cache.disable())

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) ->
                    response.setStatus(204)));

        return http.build();
    }
}