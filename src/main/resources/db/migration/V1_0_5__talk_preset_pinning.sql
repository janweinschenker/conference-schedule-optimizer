-- Add optional pinning fields to talk presets: a pinned start time and an
-- optional pinned room. When a matching timeslot exists the solver locks the
-- talk to it; otherwise the preset is ignored. The same fields are carried onto
-- the planned talk so a persisted solution faithfully records any pins.

ALTER TABLE [conference].talk_preset
    ADD time_preset TIME NULL,
        room_preset VARCHAR(255) NULL
GO

ALTER TABLE [conference].talk
    ADD time_preset TIME NULL,
        room_preset VARCHAR(255) NULL
GO
