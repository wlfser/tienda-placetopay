package tienda;

import java.io.IOException;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tienda.config.Config;
import tienda.model.PlacetopayClient;

@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    Config config() throws IOException {
        return Config.cargar("config.properties");
    }

    @Bean
    PlacetopayClient placetopay(Config config) {
        return new PlacetopayClient(config);
    }
}
