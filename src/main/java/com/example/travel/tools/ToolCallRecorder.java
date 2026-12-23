package com.example.travel.tools;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Remembers which tools ran during one request so the UI can show them. Not needed for tool calling itself;
 * it only makes the demo easier to follow.
 *
 * <p>With a blocking {@code call()} Spring AI runs the tools on the request thread, so a {@link ThreadLocal}
 * is enough here.
 */
@Component
public class ToolCallRecorder {

    private final ThreadLocal<List<String>> calls = ThreadLocal.withInitial(ArrayList::new);

    public void record(String description) {
        calls.get().add(description);
    }

    /** Returns the calls recorded on this thread and clears them. */
    public List<String> drain() {
        List<String> result = List.copyOf(calls.get());
        calls.remove();
        return result;
    }
}
