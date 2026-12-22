package com.banamex.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad del micro: deja las rutas abiertas. Sin esta clase, Spring Security pediria usuario y
 * contrasena en todos los endpoints.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  /**
   * Cadena de seguridad sin CSRF y con todas las rutas abiertas.
   *
   * @param http configuracion HTTP
   * @return cadena de seguridad
   * @throws Exception si no se puede construir
   */
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
    return http.build();
  }
}
