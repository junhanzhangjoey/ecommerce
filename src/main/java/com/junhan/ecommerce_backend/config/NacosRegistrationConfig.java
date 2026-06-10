package com.junhan.ecommerce_backend.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class NacosRegistrationConfig {

    @Value("${spring.cloud.nacos.discovery.server-addr:127.0.0.1:8848}")
    private String nacosAddr;

    @Value("${server.port:8081}")
    private int port;

    @Value("${spring.application.name:ecommerce-backend}")
    private String serviceName;

    @PostConstruct
    public void registerToNacos() {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "http://" + nacosAddr + "/nacos/v1/ns/instance"
                    + "?serviceName=" + serviceName
                    + "&ip=app"
                    + "&port=" + port;
            restTemplate.postForObject(url, null, String.class);
            System.out.println("[Nacos] Registered " + serviceName + " to " + nacosAddr);
        } catch (Exception e) {
            System.out.println("[Nacos] Registration failed: " + e.getMessage());
        }
    }
}
