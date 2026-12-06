-- APPLICATION_SUBMITTED and APPLICATION_ACCEPTED exceed the original 20 characters.
ALTER TABLE notification ALTER COLUMN notification_type TYPE varchar(32);
