package com.banamex.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas del micro (refresco diario de la configuración). */
@Configuration
@EnableScheduling
public class SchedulingConfig {}
