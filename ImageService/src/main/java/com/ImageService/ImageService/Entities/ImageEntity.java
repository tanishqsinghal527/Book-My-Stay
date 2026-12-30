package com.ImageService.ImageService.Entities;

import com.ImageService.ImageService.Enums.ImageStatusEnum;
import com.ImageService.ImageService.Enums.UploadTypeEnum;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "ImageEntity", uniqueConstraints = {
        @UniqueConstraint(name = "uk_image_public_id", columnNames = "publicId"),
        @UniqueConstraint(name = "uk_image_hash_upload_type", columnNames = {"fileHash", "uploadId", "uploadType"})
})
public class ImageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private UUID id;

    @Column(nullable = false)
    private String fileHash;

    @Column(nullable = false)
    private String uploadId;

    @Column(nullable = false)
    private UploadTypeEnum uploadType;

    @Column(nullable = false)
    private String publicId;

    @Column(nullable = false)
    private String imageUrl;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImageStatusEnum status = ImageStatusEnum.ACTIVE;

    @CreatedDate
    @Column(nullable = false,updatable = false)
    private LocalDate createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDate updatedAt;

    @PrePersist
    public void onCreate(){
        this.createdAt=LocalDate.now();
        this.updatedAt=LocalDate.now();
    }

    @PreUpdate
    public void onUpdate(){
        this.updatedAt=LocalDate.now();
    }
}
