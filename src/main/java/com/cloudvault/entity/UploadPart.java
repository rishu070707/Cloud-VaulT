package com.cloudvault.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "upload_parts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_upload_parts_upload_part_number", columnNames = {"multipart_upload_id", "part_number"})
        },
        indexes = {
                @Index(name = "idx_upload_parts_upload_id", columnList = "multipart_upload_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadPart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "multipart_upload_id", nullable = false)
    private MultipartUpload multipartUpload;

    @Column(name = "part_number", nullable = false)
    private Integer partNumber;

    @Column(nullable = false)
    private String etag;

    @Column(nullable = false)
    private Long size;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;
}
