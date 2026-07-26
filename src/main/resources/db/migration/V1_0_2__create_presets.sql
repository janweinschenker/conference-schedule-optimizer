-- User-maintained presets from which Talk / Timeslot instances are created before a planning run.

CREATE SEQUENCE [conference].timeslot_preset_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE SEQUENCE [conference].talk_preset_seq
    START WITH 1
    INCREMENT BY 50
GO

CREATE TABLE [conference].timeslot_preset
(
    id                  BIGINT       NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].timeslot_preset_seq),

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

    CONSTRAINT PK_timeslot_preset_id PRIMARY KEY (id)
)
GO

CREATE TABLE [conference].talk_preset
(
    id                 BIGINT       NOT NULL
        DEFAULT (NEXT VALUE FOR [conference].talk_preset_seq),

    created            DATETIMEOFFSET(6),
    updated            DATETIMEOFFSET(6),
    created_by         VARCHAR(255),
    updated_by         VARCHAR(255),

    duration           BIGINT,
    title              VARCHAR(255) NOT NULL,
    speaker            VARCHAR(255),
    beamer_required    BIT          NOT NULL DEFAULT 0,
    flipchart_required BIT          NOT NULL DEFAULT 0,

    CONSTRAINT PK_talk_preset_id PRIMARY KEY (id)
)
GO
