-- Drop UQ_talk_timeslot_id (UNIQUE on talk.timeslot_id).
--
-- "One talk per timeslot" is a *planning* rule, not a data-integrity invariant of a *recorded*
-- solution. It is already expressed and scored by the hard `timeslotConflict` constraint, and both
-- planning_solution.feasible and talk.feasible exist precisely so that an infeasible result can be
-- stored and inspected.
--
-- Enforcing it in the schema meant any solution containing a timeslot conflict could not be
-- persisted at all: the async solve died with a DataIntegrityViolationException, nothing was saved,
-- and no solution-changed event was published -- so the UI silently kept showing a stale schedule.
-- A conflicted solution must instead be storable, and shown to the user as infeasible.

ALTER TABLE [conference].talk
    DROP CONSTRAINT UQ_talk_timeslot_id
GO

-- The unique constraint was also backing lookups by timeslot_id; keep a plain (non-unique) index so
-- that query performance does not regress.
CREATE INDEX IX_talk_timeslot_id ON [conference].talk (timeslot_id)
GO
