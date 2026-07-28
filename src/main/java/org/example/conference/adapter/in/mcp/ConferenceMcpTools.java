package org.example.conference.adapter.in.mcp;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.in.mcp.mapper.McpViewMapper;
import org.example.conference.adapter.in.mcp.view.ConstraintView;
import org.example.conference.adapter.in.mcp.view.ScenarioView;
import org.example.conference.adapter.in.mcp.view.SolutionView;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.ScenarioUsecaseInPort;
import org.example.conference.domain.ExplanationQuery;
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

    private final PersistenceInPort persistenceInPort;
    private final ExplainUsecaseInPort explainUsecaseInPort;
    private final ScenarioUsecaseInPort scenarioUsecaseInPort;

    /**
     * {@code explainUsecaseInPort} is injected {@link Lazy} to break a bean cycle: Spring AI's
     * tool-calling infrastructure aggregates every {@code ToolCallbackProvider} (including this
     * adapter's), while the explain use case transitively depends on the OpenAI chat model that
     * builds on that same infrastructure. Deferring only the explain dependency keeps the real
     * tools object available for {@code @Tool} scanning.
     */
    public ConferenceMcpTools(final PersistenceInPort persistenceInPort,
                              @Lazy final ExplainUsecaseInPort explainUsecaseInPort,
                              final ScenarioUsecaseInPort scenarioUsecaseInPort) {
        this.persistenceInPort = persistenceInPort;
        this.explainUsecaseInPort = explainUsecaseInPort;
        this.scenarioUsecaseInPort = scenarioUsecaseInPort;
    }

    @Tool(name = "getLatestSolution",
            description = "Returns the most recent conference schedule: its overall score, the "
                    + "available timeslots (rooms + times) and every talk with its assigned timeslot. "
                    + "Use this first to see the current plan.")
    public SolutionView getLatestSolution() {
        log.info("MCP getLatestSolution");
        return persistenceInPort.getLatest()
                .map(McpViewMapper::toView)
                .orElse(null);
    }

    @Tool(name = "getSolution",
            description = "Returns a specific conference schedule by its id, with score, timeslots "
                    + "and talk assignments. Returns null if no solution with that id exists.")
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
        return CONSTRAINTS;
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

    /**
     * Hand-maintained constraint catalogue mirroring {@code ConferenceConstraintProvider}. Kept in
     * sync manually (same decision as the explain-prompt constraint list).
     */
    private static final List<ConstraintView> CONSTRAINTS = List.of(
            new ConstraintView("Beamer required but not available", "HARD",
                    "A talk that needs a beamer must be in a room that has one."),
            new ConstraintView("Flipchart required but not available", "HARD",
                    "A talk that needs a flipchart must be in a room that has one."),
            new ConstraintView("Room capacity exceeded", "HARD",
                    "A room must seat at least as many attendees as favorited the talk; "
                            + "the penalty grows with the number of missing seats."),
            new ConstraintView("Two talks in the same timeslot", "HARD",
                    "No two talks may share the same timeslot (room + time)."),
            new ConstraintView("Minimize wasted seats", "SOFT",
            "Prefer rooms that fit the audience closely; the penalty grows with the "
                    + "number of empty seats."));
}
