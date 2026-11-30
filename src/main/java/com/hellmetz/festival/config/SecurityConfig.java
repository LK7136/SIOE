package com.hellmetz.festival.config;

import com.hellmetz.festival.service.UtilisateurDetailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    @Lazy
    private UtilisateurDetailService utilisateurDetailService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // AJOUT : autorise l'affichage du PDF dans l'iframe (même domaine)
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // Ressources publiques : CSS, JS, images, logo de base
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/assets/**").permitAll()
                        // nimporte qui peut se login
                        .requestMatchers("/login").permitAll()

                        // seuls l'admin et l'organisateur ont accès à la page de paramètres
                        .requestMatchers("/parametres/liste").hasAnyRole("ADMIN", "ORGANISATEUR")
                        .requestMatchers(HttpMethod.POST, "/parametres").hasAnyRole("ADMIN", "ORGANISATEUR")
                        // Logo lu depuis la BDD : visible par tous
                        .requestMatchers("/parametres/logo", "/parametres/uploads/**").permitAll()

                        // Groupes : les permissions individuelles (ou du role) ADD_GRP / UPD_GRP / DEL_GRP
                        // donnent acces en plus des roles. A placer AVANT les regles generiques.
                        .requestMatchers("/groupes/delete/**")
                                .hasAnyAuthority("ROLE_ADMIN", "DEL_GRP")
                        .requestMatchers("/groupes/ajouter")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_ORGANISATEUR", "ADD_GRP", "UPD_GRP")
                        .requestMatchers(HttpMethod.POST, "/groupes/edit")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_ORGANISATEUR", "ADD_GRP", "UPD_GRP")

                        // suppression
                        .requestMatchers("/*/delete/**").hasRole("ADMIN")

                        // édition et ajout
                        .requestMatchers("/*/ajouter").hasAnyRole("ADMIN", "ORGANISATEUR")
                        .requestMatchers(HttpMethod.POST, "/*/edit").hasAnyRole("ADMIN", "ORGANISATEUR")

                        // endpoints internes du back-office (AJAX) : création de rôles réservée à l'admin
                        .requestMatchers(HttpMethod.POST, "/interne/roles").hasRole("ADMIN")

                        // endpoints internes du dashboard : mêmes règles que l'écran (utilisateur connecté)
                        .requestMatchers("/interne/dashboard/**").authenticated()

                        // accès au back office réservé aux admins
                        .requestMatchers("/festival/**").hasRole("ADMIN")
                        // reste des ressources : utilisateur authentifié
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .permitAll()
                )
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider chargerUtilisateur() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(utilisateurDetailService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }
}