package tn.esprit.autoloc.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClients;
import tn.esprit.autoloc.gateway.config.RandomLoadBalancerConfig;
import tn.esprit.autoloc.gateway.config.WeightedLoadBalancerConfig;

@SpringBootApplication
@LoadBalancerClients({
        @LoadBalancerClient(name = "PROJECT-SERVICE", configuration = RandomLoadBalancerConfig.class),
        @LoadBalancerClient(name = "TASK-SERVICE", configuration = WeightedLoadBalancerConfig.class)
})
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}