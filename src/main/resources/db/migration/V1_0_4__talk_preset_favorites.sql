-- Add the attendee-favorites count to talk presets so it can be carried into planned Talks.

ALTER TABLE [conference].talk_preset
    ADD favorites INT NOT NULL DEFAULT 0
GO
