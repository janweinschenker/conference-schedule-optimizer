-- The [conference] schema is created and owned by Flyway (spring.flyway.schemas),
-- which also places its flyway_schema_history table there.

CREATE SEQUENCE [conference].planning_solution_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE SEQUENCE [conference].talk_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE SEQUENCE [conference].timeslot_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE TABLE [conference].planning_solution
(
    id         BIGINT NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].planning_solution_seq),

    created    DATETIMEOFFSET(6),
    updated    DATETIMEOFFSET(6),
    created_by VARCHAR(255),
    updated_by VARCHAR(255),

    CONSTRAINT PK_planning_solution_id PRIMARY KEY (id)
)
GO

CREATE TABLE [conference].timeslot
(
    id                  BIGINT       NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].timeslot_seq),

    created             DATETIMEOFFSET(6),
    updated             DATETIMEOFFSET(6),
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),

    room                VARCHAR(255) NOT NULL,
    start_time          TIME,
    end_time            TIME,
    seats               INT          NOT NULL DEFAULT 0,
    beamer_available    BIT          NOT NULL DEFAULT 0,
    flipchart_available BIT          NOT NULL DEFAULT 0,

    CONSTRAINT PK_timeslot_id PRIMARY KEY (id)
)
GO

CREATE TABLE [conference].talk
(
    id                 BIGINT       NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].talk_seq),

    created            DATETIMEOFFSET(6),
    updated            DATETIMEOFFSET(6),
    created_by         VARCHAR(255),
    updated_by         VARCHAR(255),

    duration           BIGINT,
    title              VARCHAR(255) NOT NULL,
    speaker            VARCHAR(255),
    beamer_required    BIT          NOT NULL DEFAULT 0,
    flipchart_required BIT          NOT NULL DEFAULT 0,
    favorites          INT          NOT NULL DEFAULT 0,
    timeslot_id        BIGINT,
    planning_solution_id BIGINT,

    CONSTRAINT PK_talk_id PRIMARY KEY (id),
    CONSTRAINT UQ_talk_timeslot_id UNIQUE (timeslot_id),
    CONSTRAINT fk_talk_timeslot FOREIGN KEY (timeslot_id)
        REFERENCES [conference].timeslot (id),
    CONSTRAINT fk_talk_planning_solution FOREIGN KEY (planning_solution_id)
        REFERENCES [conference].planning_solution (id)
)
GO

