package com.churchmanager.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

@Entity
@Table(name = "small_groups")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmallGroup extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leader_id")
    private Customer leader;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "co_leader_id")
    private Customer coLeader;

    @Column(name = "meeting_day") @Builder.Default private String meetingDay = "";
    @Column(name = "meeting_time") private LocalTime meetingTime;
    @Builder.Default private String address = "";
    @Builder.Default private String city = "";
    @Builder.Default private String neighborhood = "";
    @Builder.Default private Integer capacity = 15;
    @Builder.Default private String status = "active";
    @Builder.Default private String description = "";
}
