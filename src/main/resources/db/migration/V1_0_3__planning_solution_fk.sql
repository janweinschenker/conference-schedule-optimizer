-- Adds the planning_solution foreign key to the timeslot table.

ALTER TABLE [conference].timeslot
    ADD planning_solution_id BIGINT
GO

ALTER TABLE [conference].timeslot
    ADD CONSTRAINT fk_timeslot_planning_solution FOREIGN KEY (planning_solution_id)
        REFERENCES [conference].planning_solution (id)
GO

