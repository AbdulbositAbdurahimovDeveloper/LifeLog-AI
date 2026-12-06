package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.AttachmentKind;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "attachment")
@FieldNameConstants
public class Attachment extends AbsLongEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttachmentKind kind;

    @Column(nullable = false, length = 512)
    private String s3Key;

    private String mimeType;

    private Long sizeBytes;

    private String telegramFileId;

    private String telegramFileUniqueId;

    private String mediaGroupId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private AppUser uploadedBy;
}
