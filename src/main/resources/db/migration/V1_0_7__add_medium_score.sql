-- Add the medium score level introduced when the score type changed from HardSoft to
-- HardMediumSoft.
--
-- "Schedule every talk that fits" is now its own lexicographic level, sitting between the hard
-- (physically impossible) and soft (wasted-seat preference) levels: a talk is only ever left
-- unscheduled under genuine over-booking, never merely to tidy up room sizes. That level is scored
-- as `medium_score` and, like `hard_score`/`soft_score`, is flattened onto the talk and
-- planning_solution rows and broken out per match in constraint_match, so a stored solution stays
-- fully explainable (which talk was dropped, and why).
--
-- planning_solution/talk keep the score columns NULLABLE (an as-yet-unsolved row has no score);
-- constraint_match mirrors its sibling score columns as NOT NULL DEFAULT 0.

ALTER TABLE [conference].planning_solution
    ADD medium_score INT NULL
GO

ALTER TABLE [conference].talk
    ADD medium_score INT NULL
GO

ALTER TABLE [conference].constraint_match
    ADD medium_score INT NOT NULL DEFAULT 0
GO
