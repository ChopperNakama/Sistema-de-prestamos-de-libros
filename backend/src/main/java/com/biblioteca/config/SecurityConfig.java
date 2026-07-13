package com.biblioteca.config;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.biblioteca.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authProvider;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, AuthenticationProvider authProvider) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authProvider = authProvider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception
    {
        return http
            .csrf(csrf -> 
                csrf
                .disable())
            .authorizeHttpRequests(authRequest ->
              authRequest
                .requestMatchers(HttpMethod.OPTIONS).permitAll()
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/api/v1/admin/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/repartidor/**").hasAnyAuthority("REPARTIDOR", "EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/repartidor/**").hasAnyAuthority("REPARTIDOR", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/prestamos/usuario/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/prestamos/empleado/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/prestamos/multas").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/prestamos/multas/*/pagar").hasAuthority("USER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/prestamos/delivery/*/pagar").hasAuthority("USER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/prestamos/reservas/*/delivery/pagar").hasAuthority("USER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/prestamos/*/entregar").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/prestamos/reservas/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/prestamos/*/devolucion").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/libros/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/libros/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/libros/**").hasAnyAuthority("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.GET).permitAll()
                .anyRequest().authenticated()
                )
            .sessionManagement(sessionManager->
                sessionManager 
                  .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationProvider(authProvider)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
            
            
    }

}

