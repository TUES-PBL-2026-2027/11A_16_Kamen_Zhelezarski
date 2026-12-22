package bg.tues.echo12.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import bg.tues.echo12.game.RoomRepository;
import bg.tues.echo12.game.RoomSummary;

@RestController
@RequestMapping("/api/rooms")
class RoomController {

    private final RoomRepository rooms;

    RoomController(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @GetMapping
    List<RoomSummary> list() {
        return rooms.findAll();
    }
}
