-- MessageSent used to carry the text of the message, which kept a second copy of it here, out of
-- reach of the anonymization (ADR 0017). Cutting the text out leaves the rest as it was written,
-- since the registry can look a publication up by its serialized event.
update event_publication
set serialized_event = regexp_replace(serialized_event, ',"body":"([^"\\]|\\.)*"', '')
where event_type = 'app.shiftboard.messaging.MessageSent';
