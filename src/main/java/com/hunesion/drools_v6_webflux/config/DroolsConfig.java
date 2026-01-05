package com.hunesion.drools_v6_webflux.config;

import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.StatelessKieSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DroolsConfig {

    @Bean
    KieContainer kieContainer() {
        return KieServices.Factory.get().getKieClasspathContainer();
    }

    @Bean
    StatelessKieSession authzSession(KieContainer kieContainer) {
        return kieContainer().newStatelessKieSession("authzStateless");
    }
}
