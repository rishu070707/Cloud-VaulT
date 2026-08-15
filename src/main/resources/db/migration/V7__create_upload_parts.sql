CREATE TABLE upload_parts (
    id BIGSERIAL PRIMARY KEY,
    multipart_upload_id BIGINT NOT NULL,
    part_number INTEGER NOT NULL,
    etag VARCHAR(255) NOT NULL,
    size BIGINT NOT NULL,
    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_upload_parts_upload FOREIGN KEY (multipart_upload_id) REFERENCES multipart_uploads(id) ON DELETE CASCADE,
    CONSTRAINT uk_upload_parts_upload_part_number UNIQUE (multipart_upload_id, part_number)
);

CREATE INDEX idx_upload_parts_upload_id ON upload_parts(multipart_upload_id);
CREATE INDEX idx_upload_parts_part_number ON upload_parts(part_number);
