package com.example.unla.grupo7.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.example.unla.grupo7.services.implementation.UserService;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(
            UserService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    
    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        AuthenticationProvider authenticationProvider)
        throws Exception {

    http
        .authenticationProvider(authenticationProvider)

        .csrf(csrf -> csrf
            .ignoringRequestMatchers("/api/**")
        )

        .authorizeHttpRequests(auth -> auth
            .requestMatchers(
                "/",
                "/login",
                "/registrarunidad",
                "/registrarunidad/**",
                "/exito",
                "/css/**",
                "/js/**",
                "/images/**",
                "/webjars/**"
            ).permitAll()

            // Acceso público a la API REST y Swagger
            .requestMatchers(
                "/api/**",
                "/error",
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs/**"
            ).permitAll()

            .requestMatchers(
                "/festivales/*/unidades",
                "/festivales/reporte-mayores-canon"
            ).hasRole("ADMINISTRADOR")

            .requestMatchers("/responsable/platos/**")
            .hasAnyRole("RESPONSABLE", "EMPLEADO")

            .anyRequest().authenticated()
        )

        .formLogin(form -> form
            .loginPage("/login")
            .loginProcessingUrl("/login")
            .defaultSuccessUrl("/", true)
            .failureUrl("/login?error=true")
            .permitAll()
        )

        .logout(logout -> logout
            .logoutSuccessUrl("/?logout=true")
            .permitAll()
        );

    return http.build();
}

}