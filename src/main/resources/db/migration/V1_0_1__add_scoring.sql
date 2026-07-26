-- Persist the Timefold score explanation: flattened score on talk / planning_solution
-- and a constraint_match table linking individual matches to a talk and/or a planning solution.

ALTER TABLE [conference].planning_solution
    ADD hard_score INT NULL,
        soft_score INT NULL,
        feasible   BIT NULL
GO

ALTER TABLE [conference].talk
    ADD hard_score INT NULL,
        soft_score INT NULL,
        feasible   BIT NULL
GO

CREATE SEQUENCE [conference].constraint_match_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE TABLE [conference].constraint_match
(
    id                   BIGINT       NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].constraint_match_seq),

    created              DATETIMEOFFSET(6),
    updated              DATETIMEOFFSET(6),
    created_by           VARCHAR(255),
    updated_by           VARCHAR(255),

    constraint_name      VARCHAR(255) NOT NULL,
    hard_score           INT          NOT NULL DEFAULT 0,
    soft_score           INT          NOT NULL DEFAULT 0,
    talk_id              BIGINT,
    planning_solution_id BIGINT,

    CONSTRAINT PK_constraint_match_id PRIMARY KEY (id),
    CONSTRAINT fk_constraint_match_talk FOREIGN KEY (talk_id)
        REFERENCES [conference].talk (id),
    CONSTRAINT fk_constraint_match_planning_solution FOREIGN KEY (planning_solution_id)
        REFERENCES [conference].planning_solution (id)
)
GO
