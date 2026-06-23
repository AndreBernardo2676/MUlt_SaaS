package com.churchmanager.entity;

import com.churchmanager.entity.enums.CheckinStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "children_checkins", indexes = {
    @Index(name = "idx_children_checkins_church_id", columnList = "church_id"),
    @Index(name = "idx_children_checkins_date", columnList = "checked_in_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChildrenCheckin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "church_id", nullable = false)
    private Tenant church;

    @Column(name = "child_name", nullable = false)
    private String childName;

    @Column(name = "child_age")
    private Integer childAge;

    @Column(name = "parent_name", nullable = false)
    private String parentName;

    @Column(name = "parent_phone", nullable = false)
    private String parentPhone;

    @Column(name = "guardian_name") @Builder.Default private String guardianName = "";

    @Column(name = "security_code", nullable = false)
    private String securityCode;

    @Builder.Default private String classroom = "Berçário";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @CreationTimestamp
    @Column(name = "checked_in_at", nullable = false)
    private LocalDateTime checkedInAt;

    @Column(name = "checked_out_at")
    private LocalDateTime checkedOutAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checked_in_by")
    private UserProfile checkedInBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checked_out_by")
    private UserProfile checkedOutBy;

    @Builder.Default private String notes = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private CheckinStatus status = CheckinStatus.CHECKED_IN;
}
