-- W3C traceparent of the request that stored the event, sent as a Kafka header so the trace continues (Zipkin).
ALTER TABLE outbox_events ADD COLUMN trace_parent VARCHAR(55);
