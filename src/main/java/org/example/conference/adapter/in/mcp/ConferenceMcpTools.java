package org.example.conference.adapter.in.mcp;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.in.mcp.mapper.McpViewMapper;
import org.example.conference.adapter.in.mcp.view.ConstraintView;
import org.example.conference.adapter.in.mcp.view.ScenarioView;
import org.example.conference.adapter.in.mcp.view.SolutionView;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.PinTalkUsecaseInPort;
import org.example.conference.application.port.in.ScenarioUsecaseInPort;
import org.example.conference.application.port.out.ConstraintCatalogOutPort;
import org.example.conference.application.workflow.PlanningSolutionWorkflow;
import org.example.conference.domain.ExplanationQuery;
import org.example.conference.domain.PinFailureReason;
import org.example.conference.domain.PinResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MCP inbound adapter: exposes the conference planner as composable tools that an external GenAI
 * agent (e.g. Copilot CLI) can call over the Model Context Protocol.
 * <p>
 * Each tool delegates to an existing application in-port and maps the result to a cycle-free view.
 * Unlike the explain feature (where this app owns the reasoning loop and returns prose), here the
 * agent owns the loop and orchestrates these tools to inspect the schedule, explain placements and
 * try out scenarios.
 */
@Component
@Slf4j
public class ConferenceMcpTools {

    /**
     * Appended to every tool that returns a schedule. Both ids are already part of the payload, but
     * a model rendering a table tends to drop them as "technical" columns - while they are exactly
     * what the user needs to cross-reference a row with the UI and what every follow-up tool call
     * ({@code whatIfMove}, {@code explainTalkPlacement}) takes as its argument.
     */
    private static final String TABLE_HINT =
            "When you present the talks as a table or list, always include the talkId and the "
                    + "timeslotId of each talk as columns; they identify the talk and its slot in "
                    + "all other tools and in the schedule UI.";

    private final PersistenceInPort persistenceInPort;
    private final ExplainUsecaseInPort explainUsecaseInPort;
    private final ScenarioUsecaseInPort scenarioUsecaseInPort;
    private final ConstraintCatalogOutPort constraintCatalogOutPort;
    private final PinTalkUsecaseInPort pinTalkUsecaseInPort;
    private final PlanningSolutionWorkflow planningSolutionWorkflow;

    /**
     * {@code explainUsecaseInPort} is injected {@link Lazy} to break a bean cycle: Spring AI's
     * tool-calling infrastructure aggregates every {@code ToolCallbackProvider} (including this
     * adapter's), while the explain use case transitively depends on the OpenAI chat model that
     * builds on that same infrastructure. Deferring only the explain dependency keeps the real
     * tools object available for {@code @Tool} scanning.
     */
    public ConferenceMcpTools(final PersistenceInPort persistenceInPort,
                              @Lazy final ExplainUsecaseInPort explainUsecaseInPort,
                              final ScenarioUsecaseInPort scenarioUsecaseInPort,
                              final ConstraintCatalogOutPort constraintCatalogOutPort,
                              final PinTalkUsecaseInPort pinTalkUsecaseInPort,
                              final PlanningSolutionWorkflow planningSolutionWorkflow) {
        this.persistenceInPort = persistenceInPort;
        this.explainUsecaseInPort = explainUsecaseInPort;
        this.scenarioUsecaseInPort = scenarioUsecaseInPort;
        this.constraintCatalogOutPort = constraintCatalogOutPort;
        this.pinTalkUsecaseInPort = pinTalkUsecaseInPort;
        this.planningSolutionWorkflow = planningSolutionWorkflow;
    }

    @Tool(name = "getLatestSolution",
            description = "Returns the most recent conference schedule: its overall score, the "
                    + "available timeslots (rooms + times) and every talk with its assigned timeslot. "
                    + "Use this first to see the current plan. " + TABLE_HINT)
    public SolutionView getLatestSolution() {
        log.info("MCP getLatestSolution");
        return persistenceInPort.getLatest()
                .map(McpViewMapper::toView)
                .orElse(null);
    }

    @Tool(name = "getSolution",
            description = "Returns a specific conference schedule by its id, with score, timeslots "
                    + "and talk assignments. Returns null if no solution with that id exists. "
                    + TABLE_HINT)
    public SolutionView getSolution(
            @ToolParam(description = "The planning solution id") final long solutionId) {
        log.info("MCP getSolution id={}", solutionId);
        return persistenceInPort.getById(solutionId)
                .map(McpViewMapper::toView)
                .orElse(null);
    }

    @Tool(name = "listConstraints",
            description = "Lists the rules the planner optimizes for. HARD constraints must never be "
                    + "violated; SOFT constraints are preferences the solver minimizes. Use this to "
                    + "explain or reason about why the schedule looks the way it does.")
    public List<ConstraintView> listConstraints() {
        log.info("MCP listConstraints");
        return constraintCatalogOutPort.listConstraints().stream()
                .map(McpViewMapper::toView)
                .toList();
    }

    @Tool(name = "getConstraintSource",
            description = "Returns the Java source code of the Timefold constraint implementation, "
                    + "the ground truth for how every penalty is computed. Use this when a question "
                    + "depends on the exact mechanics of a rule and the constraint list is not "
                    + "specific enough.")
    public String getConstraintSource() {
        log.info("MCP getConstraintSource");
        final String source = constraintCatalogOutPort.getConstraintSource();
        return source.isEmpty() ? "The constraint source is not available on the classpath." : source;
    }

    @Tool(name = "explainTalkPlacement",
            description = "Explains in natural language why a given talk sits in its current timeslot, "
                    + "grounded in the schedule and the solver constraints. Uses the latest schedule.")
    public String explainTalkPlacement(
            @ToolParam(description = "The id of the talk to explain") final long talkId) {
        log.info("MCP explainTalkPlacement talkId={}", talkId);
        final String question = ("Why is talk #%d placed in its current timeslot? "
                + "Explain the placement using the constraints, and note if it is pinned.").formatted(talkId);
        return explainUsecaseInPort.explain(new ExplanationQuery(question, null, null))
                .map(explanation -> explanation.answer())
                .orElse("No planning solution is available yet.");
    }

    @Tool(name = "whatIfMove",
            description = "Explores moving a talk to a different timeslot: pins the talk there, "
                    + "re-solves the whole schedule and reports the resulting score against the current "
                    + "plan (with hard/soft deltas and whether it improved). Does not change the saved "
                    + "plan. Returns null if the talk or timeslot does not exist.")
    public ScenarioView whatIfMove(
            @ToolParam(description = "The id of the talk to move") final long talkId,
            @ToolParam(description = "The id of the timeslot to move the talk to") final long timeslotId) {
        log.info("MCP whatIfMove talkId={} timeslotId={}", talkId, timeslotId);
        return scenarioUsecaseInPort.whatIfMove(null, talkId, timeslotId)
                .map(McpViewMapper::toView)
                .orElse(null);
    }

    @Tool(name = "pinTalkToTimeslot",
            description = "Pins a talk to a specific timeslot and CHANGES the saved plan (unlike "
                    + "whatIfMove, which only simulates). The talk keeps this slot on later planning "
                    + "runs. Pinning immediately RE-SCORES the plan against all constraints and may "
                    + "make it infeasible (for example if the room is too small for the talk's "
                    + "audience) - the returned schedule reports the honest, recomputed score. The "
                    + "timeslot must belong to the current schedule. Fails with an error naming the "
                    + "cause if the talk or timeslot does not exist, or they belong to different "
                    + "schedules. Returns the updated schedule. " + TABLE_HINT)
    public SolutionView pinTalkToTimeslot(
            @ToolParam(description = "The id of the talk to pin") final long talkId,
            @ToolParam(description = "The id of the timeslot to pin the talk to") final long timeslotId) {
        log.info("MCP pinTalkToTimeslot talkId={} timeslotId={}", talkId, timeslotId);
        final PinResult result = pinTalkUsecaseInPort.pin(talkId, timeslotId);
        if (!result.isSuccess()) {
            throw new IllegalArgumentException(describeFailure(result.reason(), talkId, timeslotId));
        }
        return McpViewMapper.toView(result.solution());
    }

    @Tool(name = "unpinTalk",
            description = "Removes a talk's pin and immediately RE-SCORES the saved plan. The talk is "
                    + "left UNSCHEDULED right away: it is not moved to another slot now, it simply "
                    + "loses its slot and shows up as a medium penalty (talkNotScheduled) in the "
                    + "returned score, which therefore gets worse. Only the next startPlanning run "
                    + "will place it into a slot again. Unpinning also clears the talk's requested "
                    + "room and time - note that request may originally have come from the master "
                    + "data, and unpinning drops it too. Fails with an error naming the cause if the "
                    + "talk does not exist. Returns the updated schedule. " + TABLE_HINT)
    public SolutionView unpinTalk(
            @ToolParam(description = "The id of the talk to unpin") final long talkId) {
        log.info("MCP unpinTalk talkId={}", talkId);
        final PinResult result = pinTalkUsecaseInPort.unpin(talkId);
        if (!result.isSuccess()) {
            throw new IllegalArgumentException(describeFailure(result.reason(), talkId, null));
        }
        return McpViewMapper.toView(result.solution());
    }

    /**
     * Turns a {@link PinFailureReason} into a message the agent can act on, so a failed pin surfaces
     * to Spring AI as a real tool error naming the cause instead of the literal string {@code "null"}.
     * The {@code DIFFERENT_SOLUTIONS} message points the agent at re-reading the ids, because that
     * failure almost always means it reused ids from before a {@code startPlanning} run (which changes
     * every id).
     */
    private String describeFailure(final PinFailureReason reason, final long talkId, final Long timeslotId) {
        return switch (reason) {
            case TALK_NOT_FOUND -> "No talk exists with id %d in the current schedule.".formatted(talkId);
            case TIMESLOT_NOT_FOUND ->
                    "No timeslot exists with id %d in the current schedule.".formatted(timeslotId);
            case DIFFERENT_SOLUTIONS -> ("Talk %d and timeslot %d belong to different schedules, so the "
                    + "talk cannot be pinned there. Every talkId and timeslotId changes after a "
                    + "startPlanning run, so re-read the ids from the latest schedule and try again.")
                    .formatted(talkId, timeslotId);
        };
    }

    @Tool(name = "startPlanning",
            description = "Re-plans the current schedule (keeping any pins) and saves the result as a "
                    + "NEW schedule. Because a new schedule is created, every talkId and timeslotId "
                    + "changes, so re-read the ids from the returned view before pinning again. "
                    + "Returns the newly planned schedule. " + TABLE_HINT)
    public SolutionView startPlanning() {
        log.info("MCP startPlanning");
        return McpViewMapper.toView(planningSolutionWorkflow.replanCurrentSolution());
    }
}
