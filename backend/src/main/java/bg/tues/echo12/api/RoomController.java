package bg.tues.echo12.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import bg.tues.echo12.game.GameService;
import bg.tues.echo12.game.NotFoundException;
import bg.tues.echo12.game.RoomSummary;

@RestController
@RequestMapping("/api/rooms")
class RoomController {

    private final GameService game;

    RoomController(GameService game) {
        this.game = game;
    }

    @GetMapping
    List<RoomSummary> list() {
        return game.rooms();
    }

    @GetMapping("/{roomId}")
    RoomView room(@PathVariable int roomId) {
        return RoomView.of(game.room(roomId));
    }

    /** Hints are counted from 1 and sent one by one, so that the browser never holds an unopened hint. */
    @GetMapping("/{roomId}/hints/{number}")
    HintView hint(@PathVariable int roomId, @PathVariable int number) {
        List<String> hints = game.room(roomId).hints();
        if (number < 1 || number > hints.size()) {
            throw new NotFoundException("Room %d has no hint %d".formatted(roomId, number));
        }
        return new HintView(hints.get(number - 1));
    }

    record HintView(String text) {
    }
}
