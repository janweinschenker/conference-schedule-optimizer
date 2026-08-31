package org.example.conference.domain;

/**
 * The outcome of a pin or unpin operation: either the updated {@link PlanningSolution} (success) or
 * a {@link PinFailureReason} (failure). Exactly one of the two fields is non-null.
 * <p>
 * This is a framework-free result type that crosses both the out-port and the in-port boundary and
 * is ultimately consumed by the MCP adapter, so it lives in {@code domain} alongside the other
 * result types ({@link ScenarioResult}, {@link Score}) rather than inside a single port package. It
 * replaces the previous bare {@code Optional<PlanningSolution>}, which could report <em>that</em> a
 * pin failed but never <em>which</em> of the three causes occurred.
 *
 * @param solution the updated solution on success, otherwise {@code null}
 * @param reason   the failure cause on failure, otherwise {@code null}
 */
public record PinResult(PlanningSolution solution, PinFailureReason reason) {

    /**
     * @param solution the updated solution (must be non-null)
     * @return a successful result carrying the updated solution
     */
    public static PinResult success(final PlanningSolution solution) {
        return new PinResult(solution, null);
    }

    /**
     * @param reason the specific failure cause (must be non-null)
     * @return a failed result carrying only the reason
     */
    public static PinResult failure(final PinFailureReason reason) {
        return new PinResult(null, reason);
    }

    /**
     * @return {@code true} when the operation succeeded and {@link #solution()} is present
     */
    public boolean isSuccess() {
        return solution != null;
    }
}
