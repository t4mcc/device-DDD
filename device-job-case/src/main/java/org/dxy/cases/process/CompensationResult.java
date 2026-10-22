package org.dxy.cases.process;

import java.util.List;

/**
 * 补偿执行结果。
 */
public record CompensationResult(boolean success, List<String> failures, String message) {

    public static CompensationResult ok() {
        return new CompensationResult(true, List.of(), null);
    }

    public static CompensationResult failed(List<String> failures) {
        return new CompensationResult(false, List.copyOf(failures),
                failures.isEmpty() ? "compensation failed" : String.join("; ", failures));
    }
}
