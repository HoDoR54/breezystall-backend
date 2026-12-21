-- Audit descriptions append exception class + message on failure, which can
-- far exceed VARCHAR(255) (e.g. DataIntegrityViolationException SQL text).
ALTER TABLE platform_audit_logs
    ALTER COLUMN description TYPE TEXT;
