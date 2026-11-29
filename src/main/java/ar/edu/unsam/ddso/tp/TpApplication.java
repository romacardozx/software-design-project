package ar.edu.unsam.ddso.tp;

import ar.edu.unsam.ddso.tp.telegram.TelegramBotProperties;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(TelegramBotProperties.class)
public class TpApplication {
    //hello world
    public static void main(String[] args) {
        SpringApplication.run(TpApplication.class, args);
    }
}
