package bg.tues.echo12;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import bg.tues.echo12.game.GameService;
import bg.tues.echo12.game.ProgressRepository;
import bg.tues.echo12.game.RoomRepository;

@SpringBootApplication
public class Echo12Application {

    public static void main(String[] args) {
        SpringApplication.run(Echo12Application.class, args);
    }

    /** Declared here, so that the game package stays free of Spring. */
    @Bean
    GameService gameService(RoomRepository rooms, ProgressRepository progress) {
        return new GameService(rooms, progress);
    }
}
