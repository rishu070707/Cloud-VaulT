CREATE TABLE multipart_uploads (
    id BIGSERIAL PRIMARY KEY,
    upload_id VARCHAR(255) NOT NULL UNIQUE,
    file_name VARCHAR(255) NOT NULL,
    owner_id BIGINT NOT NULL,
    folder_id BIGINT,
    total_size BIGINT NOT NULL,
    total_parts INTEGER NOT NULL,
    uploaded_parts INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    storage_key VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_multipart_uploads_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_multipart_uploads_folder FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE SET NULL
);

CREATE INDEX idx_multipart_uploads_owner_id ON multipart_uploads(owner_id);
CREATE INDEX idx_multipart_uploads_status ON multipart_uploads(status);
