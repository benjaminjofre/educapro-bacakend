package com.example.backendeduca.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final JwtService jwtService;

    public SecurityConfig(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Públicas
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/health", "/api/v1/health").permitAll()
                        .requestMatchers("/api/v1/auth/me").authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()

                        // Gestión académica (antes que las reglas generales de /cursos/**)
                        .requestMatchers(HttpMethod.GET, "/api/v1/cursos/*/estudiantes",
                                "/api/v1/cursos/*/calificaciones", "/api/v1/cursos/*/asistencias")
                        .hasAnyRole("PROFESOR", "COORDINADOR", "DIRECTOR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/cursos/*/profesor").hasAnyRole("COORDINADOR", "ADMIN")
                        .requestMatchers("/api/v1/profesores").hasAnyRole("COORDINADOR", "ADMIN")
                        .requestMatchers("/api/v1/profesor/**").hasRole("PROFESOR")
                        .requestMatchers("/api/v1/calificaciones/**", "/api/v1/asistencias/**")
                        .hasAnyRole("PROFESOR", "ADMIN")
                        .requestMatchers("/api/v1/estudiante/**").hasRole("ESTUDIANTE")
                        .requestMatchers("/api/v1/reportes/**").hasAnyRole("DIRECTOR", "COORDINADOR", "ADMIN")

                        // Catálogo: lectura pública, stock solo para el panel, escritura solo ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/v1/cursos/stock", "/api/v1/cursos/stock-critico")
                        .hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/cursos/**", "/api/v1/categorias/**").permitAll()
                        .requestMatchers("/api/v1/cursos/**", "/api/v1/categorias/**").hasRole("ADMIN")

                        // Administración
                        .requestMatchers("/api/v1/usuarios/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/stats").hasRole("ADMIN")

                        // Compras (el VENDEDOR no compra; solo ve órdenes)
                        .requestMatchers("/api/v1/inscribir", "/api/v1/pagar")
                        .hasAnyRole("ESTUDIANTE", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/boletas/mias").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/boletas", "/api/v1/boletas/*/pagar")
                        .hasAnyRole("ESTUDIANTE", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/boletas/**")
                        .hasAnyRole("ADMIN", "VENDEDOR")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}