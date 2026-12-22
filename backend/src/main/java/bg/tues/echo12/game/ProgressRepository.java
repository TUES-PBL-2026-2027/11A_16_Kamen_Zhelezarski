package bg.tues.echo12.game;

public interface ProgressRepository {

    /** Marks the room as completed. The date of the first solution stays if it is solved again. */
    void markCompleted(int roomId);
}
