package com.banamex.app.config;

import com.banamex.cops.app.service.impl.CopOfferFulfillmentServiceImpl;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

/**
 * Deja listo lo que el micro necesita de la librería {@code chnn-cop-lib-operation-db} ({@code
 * com.banamex.cops.app}), que Spring Boot no encuentra solo porque está fuera de {@code
 * com.banamex.app}:
 *
 * <ul>
 *   <li>Las entidades JPA de la librería, para evitar el error {@code Not a managed type}.
 *   <li>El servicio de consulta {@code CopOfferFulfillmentServiceImpl}. Los repositorios JPA los
 *       habilita {@code CopsDbAutoConfiguration}, por eso aquí no se habilitan otra vez.
 *   <li>Las implementaciones personalizadas de repositorios (por ejemplo {@code
 *       DOfferpaletteRepositoryCustomImpl}), que Spring Data busca por nombre. Solo esas: el resto
 *       de la librería no se escanea, para no duplicar beans.
 * </ul>
 */
@Configuration
@EntityScan(basePackages = "com.banamex.cops.app")
@Import(CopOfferFulfillmentServiceImpl.class)
@ComponentScan(
    basePackages = "com.banamex.cops.app",
    useDefaultFilters = false,
    includeFilters =
        @ComponentScan.Filter(type = FilterType.REGEX, pattern = ".*Repository(Custom)?Impl"))
public class LibraryDbConfig {}
