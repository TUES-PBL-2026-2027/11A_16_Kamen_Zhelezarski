package bg.tues.echo12.game;

import java.util.ArrayList;
import java.util.List;

/** One visit to a room: the current cycle and the echoes kept from earlier cycles. */
public class GameSession {

    public static final int CYCLE_SECONDS = 12;
    public static final int STEPS_PER_CYCLE = CYCLE_SECONDS * 4;

    private final Room room;
    private final List<List<GameCommand>> echoes = new ArrayList<>();
    private RoomState state;
    private LiveInput player;
    private List<CommandSource> heroes;
    private int step;

    public GameSession(Room room) {
        this.room = room;
        startCycle();
    }

    /** Returns the room to its beginning. The kept echoes start again together with the player. */
    public final void startCycle() {
        player = new LiveInput();
        heroes = new ArrayList<>();
        echoes.forEach(recording -> heroes.add(new RecordedInput(recording)));
        heroes.add(player);
        state = new RoomState(room, heroes.size());
        step = 0;
    }

    public void step(GameCommand command) {
        if (isCycleOver()) {
            throw new NotAllowedException("The cycle is over");
        }
        player.press(command);
        state.step(heroes.stream().map(CommandSource::next).toList());
        step++;
    }

    public void keepAsEcho() {
        if (echoes.size() == room.echoLimit()) {
            throw new NotAllowedException("The room allows %d echoes".formatted(room.echoLimit()));
        }
        echoes.add(finishRecording());
        startCycle();
    }

    public void replaceEcho(int index) {
        requireEcho(index);
        echoes.set(index, finishRecording());
        startCycle();
    }

    public void removeEcho(int index) {
        requireEcho(index);
        echoes.remove(index);
        startCycle();
    }

    public boolean isSolved() {
        return state.isAtExit(heroes.size() - 1);
    }

    public int roomId() {
        return room.id();
    }

    public CycleSnapshot snapshot() {
        return new CycleSnapshot(step, isSolved(), isCycleOver(), state.heroes(), state.objects());
    }

    private boolean isCycleOver() {
        return isSolved() || step == STEPS_PER_CYCLE;
    }

    private List<GameCommand> finishRecording() {
        if (step == 0) {
            throw new NotAllowedException("There is nothing recorded in this cycle yet");
        }
        return player.recording();
    }

    private void requireEcho(int index) {
        if (index < 0 || index >= echoes.size()) {
            throw new NotFoundException("There is no echo " + index);
        }
    }
}
