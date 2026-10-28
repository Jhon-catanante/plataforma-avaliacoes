package br.com.plataformaavaliacoes.seguranca;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

import br.com.plataformaavaliacoes.usuario.Perfil;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    /** Campo do formulário de login: e-mail (professor) ou id da conta escolhida na lista (aluno). */
    static final String PARAMETRO_LOGIN = "login";

    /** Sem scripts/estilos inline: todo JS e CSS vem de arquivos servidos pela própria aplicação. */
    static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self'",
            "img-src 'self' data:",
            "font-src 'self'",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/login/professor", "/acesso", "/acesso/**").permitAll()
                        .requestMatchers("/error", "/css/**", "/js/**", "/img/**", "/favicon.ico").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/professor/**").hasAuthority(Perfil.PROFESSOR.authority())
                        .requestMatchers("/aluno/**").hasAuthority(Perfil.ALUNO.authority())
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter(PARAMETRO_LOGIN)
                        .passwordParameter("senha")
                        .defaultSuccessUrl("/", false)
                        .failureHandler(new FalhaDeLoginHandler()))
                .logout(logout -> logout.logoutSuccessUrl("/login?saiu"))
                .addFilterAfter(new TrocaDeSenhaObrigatoriaFilter(), AuthorizationFilter.class)
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    /** Hash com prefixo de algoritmo ({bcrypt}, {argon2}...), permitindo migrar o algoritmo sem invalidar senhas. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
