package sn.agricol.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ConfigurationSecurite {

    private static final String POLITIQUE_CONTENU = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self'",
            "img-src 'self' data: blob:",
            "font-src 'self'",
            "connect-src 'self'",
            "worker-src 'self'",
            "manifest-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    private static final String POLITIQUE_PERMISSIONS = String.join(", ",
            "camera=(self)",
            "geolocation=(self)",
            "microphone=()",
            "payment=()",
            "usb=()");

    private static final long UN_AN_EN_SECONDES = 31_536_000L;

    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Order(1)
    @Profile("local")
    public SecurityFilterChain chaineConsoleBase(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/console-base/**")
            .authorizeHttpRequests(acces -> acces.anyRequest().permitAll())
            .csrf(csrf -> csrf.disable())
            .headers(entetes -> entetes.frameOptions(cadre -> cadre.sameOrigin()));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain chaineDeSecurite(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(acces -> {
                acces.requestMatchers("/connexion", "/inscription", "/inscription/**", "/mot-de-passe",
                        "/mot-de-passe/**", "/prix", "/erreur", "/style.css", "/app.js",
                        "/htmx.min.js", "/envois.js", "/preuve.js", "/manifest.json", "/sw.js", "/hors-ligne.html", "/icones/**",
                        "/images/**").permitAll();
                acces.requestMatchers("/sms/**").permitAll();
                acces.requestMatchers("/acteurs/**", "/outils/**", "/admin/**").hasRole("ADMIN");
                acces.requestMatchers("/commandes/*/arbitrage").hasRole("ADMIN");
                acces.requestMatchers("/livraisons/**").hasRole("TRANSPORTEUR");
                acces.requestMatchers("/relais/**").hasRole("RELAIS");
                acces.requestMatchers("/agriculteur/**").hasRole("PRODUCTEUR");
                acces.requestMatchers("/besoins/**").hasRole("ACHETEUR");
                acces.requestMatchers("/commandes/**").hasAnyRole("ACHETEUR", "ADMIN");
                acces.anyRequest().authenticated();
            })
            .formLogin(connexion -> connexion
                .loginPage("/connexion")
                .loginProcessingUrl("/connexion")
                .usernameParameter("telephone")
                .passwordParameter("motDePasse")
                .defaultSuccessUrl("/", true)
                .failureHandler((requete, reponse, echec) -> reponse.sendRedirect(requete.getContextPath()
                        + (echec instanceof LockedException ? "/connexion?bloque"
                                : echec instanceof DisabledException ? "/connexion?attente" : "/connexion?echec")))
                .permitAll())
            .exceptionHandling(erreurs -> erreurs.accessDeniedHandler((requete, reponse, refus) ->
                reponse.sendRedirect(requete.getContextPath() + "/acces-refuse")))
            .logout(deconnexion -> deconnexion
                .logoutUrl("/deconnexion")
                .logoutSuccessUrl("/connexion?deconnecte")
                .deleteCookies("JSESSIONID")
                .permitAll())
            .csrf(csrf -> csrf.ignoringRequestMatchers(new AntPathRequestMatcher("/sms/**")))
            .headers(entetes -> entetes
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLITIQUE_CONTENU))
                .frameOptions(cadre -> cadre.deny())
                .referrerPolicy(referent -> referent.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true)
                    .maxAgeInSeconds(UN_AN_EN_SECONDES))
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", POLITIQUE_PERMISSIONS))
                .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Opener-Policy", "same-origin"))
                .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-origin")));

        return http.build();
    }
}
