package com.hunesion.drools_v6_webflux.config;

import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.StatelessKieSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DroolsConfig {

    private static final Logger log = LoggerFactory.getLogger(DroolsConfig.class);

    @Bean
    public KieContainer kieContainer() {
        try {
            log.info("Starting Drools KieContainer initialization...");
            log.info("Using KieClasspathContainer to load rules from classpath...");
            
            KieServices kieServices = KieServices.Factory.get();
            KieContainer kieContainer = kieServices.getKieClasspathContainer();
            
            log.info("KieContainer created successfully!");
            log.info("Available KieBases: {}", kieContainer.getKieBaseNames());
            
            return kieContainer;

        } catch (Exception e) {
            log.error("Failed to create KieContainer", e);
            throw new RuntimeException("Failed to create KieContainer", e);
        }
    }

    @Bean
    public StatelessKieSession authzSession(KieContainer kieContainer) {
        try {
            log.info("Creating StatelessKieSession 'authzSession'...");
            
            StatelessKieSession session = kieContainer.newStatelessKieSession("authzSession");
            
            if (session == null) {
                log.error("Failed to create session 'authzSession'. Please check kmodule.xml configuration.");
                throw new RuntimeException("Failed to create StatelessKieSession 'authzSession'");
            }
            
            log.info("StatelessKieSession 'authzSession' created successfully!");
            return session;
            
        } catch (Exception e) {
            log.error("Failed to create StatelessKieSession", e);
            throw new RuntimeException("Failed to create StatelessKieSession", e);
        }
    }
}
