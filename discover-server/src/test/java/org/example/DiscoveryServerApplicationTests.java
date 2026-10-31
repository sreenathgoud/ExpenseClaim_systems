package org.example;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "server.port=0")
class DiscoveryServerApplicationTests {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${eureka.client.register-with-eureka}")
    private boolean registerWithEureka;

    @Value("${eureka.client.fetch-registry}")
    private boolean fetchRegistry;

    @Test
    void contextLoadsWithStandaloneEurekaServerConfiguration() {
        assertThat(applicationName).isEqualTo("discovery-server");
        assertThat(registerWithEureka).isFalse();
        assertThat(fetchRegistry).isFalse();
    }
}
