package bg.tues.echo12.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import bg.tues.echo12.game.CycleSnapshot;
import bg.tues.echo12.game.GameService;

@RestController
@RequestMapping("/api")
class GameController {

    private final GameService game;

    GameController(GameService game) {
        this.game = game;
    }

    @PostMapping("/rooms/{roomId}/games")
    @ResponseStatus(HttpStatus.CREATED)
    NewGame enterRoom(@PathVariable int roomId) {
        UUID gameId = game.enterRoom(roomId);
        return new NewGame(gameId, game.startCycle(gameId));
    }

    @PostMapping("/games/{gameId}/steps/{key}")
    CycleSnapshot step(@PathVariable UUID gameId, @PathVariable Key key) {
        return game.step(gameId, key.toCommand());
    }

    @PostMapping("/games/{gameId}/cycles")
    CycleSnapshot startCycle(@PathVariable UUID gameId) {
        return game.startCycle(gameId);
    }

    @PostMapping("/games/{gameId}/echoes")
    CycleSnapshot keepAsEcho(@PathVariable UUID gameId) {
        return game.keepAsEcho(gameId);
    }

    @PutMapping("/games/{gameId}/echoes/{index}")
    CycleSnapshot replaceEcho(@PathVariable UUID gameId, @PathVariable int index) {
        return game.replaceEcho(gameId, index);
    }

    @DeleteMapping("/games/{gameId}/echoes/{index}")
    CycleSnapshot removeEcho(@PathVariable UUID gameId, @PathVariable int index) {
        return game.removeEcho(gameId, index);
    }

    record NewGame(UUID id, CycleSnapshot cycle) {
    }
}
