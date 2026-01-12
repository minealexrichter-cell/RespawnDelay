import java.util.ArrayDeque;
import java.util.Queue;

public final class NextTickExecutor {

    private static final Queue<Runnable> QUEUE = new ArrayDeque<>();

    public static void schedule(Runnable task) {
        QUEUE.add(task);
    }

    public static void tick() {
        while (!QUEUE.isEmpty()) {
            QUEUE.poll().run();
        }
    }
}