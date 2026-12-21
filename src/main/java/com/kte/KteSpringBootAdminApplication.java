package com.kte;

import de.codecentric.boot.admin.server.config.EnableAdminServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;


/**
 * @author EalenXie create on 2020/11/24 14:16
 * SpringBootAdmin 监控
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableAdminServer
public class KteSpringBootAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(KteSpringBootAdminApplication.class, args);
    }
}
