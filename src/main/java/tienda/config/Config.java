package tienda.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public record Config(String login, String secretKey, String url) {
    public static Config cargar(String archivo) throws IOException {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(archivo)) {
            p.load(in);
        }
        return new Config(p.getProperty("login"), p.getProperty("secretKey"), p.getProperty("url"));
    }
}
