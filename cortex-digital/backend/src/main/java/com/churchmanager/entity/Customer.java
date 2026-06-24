package com.churchmanager.entity;

import com.churchmanager.entity.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Customer · entidade central do domínio Cortex Digital.
 *
 * Anteriormente chamada de {@code Member} (igreja). Agora representa qualquer
 * cliente/paciente/parceiro de um tenant em qualquer nicho de negócio.
 *
 * Campos fixos: dados pessoais e contato.
 * Campo dinâmico: {@code customData} (JSONB) acomoda atributos específicos por nicho
 * (placa de veículo para WORKSHOP, pet info para PETSHOP, procedimento para CLINIC, etc).
 *
 * Os campos {@code maritalStatus}, {@code baptismDate}, {@code ministryRole},
 * {@code memberType} são mantidos para retrocompatibilidade com módulos legacy.church.
 */
@Entity
@Table(name = "customers", indexes = {
    @Index(name = "idx_customers_tenant_id", columnList = "tenant_id"),
    @Index(name = "idx_customers_status",    columnList = "status"),
    @Index(name = "idx_customers_member_type", columnList = "member_type")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Customer extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Builder.Default private String cpf = "";
    @Builder.Default private String phone = "";
    @Builder.Default private String whatsapp = "";
    @Builder.Default private String email = "";
    @Builder.Default private String address = "";
    @Builder.Default private String city = "";
    @Builder.Default private String state = "";
    @Column(name = "zip_code") @Builder.Default private String zipCode = "";

    @Column(name = "birth_date") private LocalDate birthDate;

    @Builder.Default private String notes = "";
    @Column(name = "photo_url") private String photoUrl;

    /**
     * Atributos dinâmicos específicos por nicho de negócio.
     * Persistido como JSONB no PostgreSQL.
     * Ex CLINIC:  { "procedimento":"Botox", "alergias":"Nenhuma" }
     * Ex WORKSHOP:{ "placa":"ABC1234", "modelo":"Gol", "ano":2022 }
     * Ex PETSHOP: { "petNome":"Thor", "raca":"Labrador" }
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_data", columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, Object> customData = new HashMap<>();

    // ============ Campos legados (mantidos para módulos legacy.church) ============

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status")
    @Builder.Default
    private MaritalStatus maritalStatus = MaritalStatus.SINGLE;

    @Column(name = "baptism_date") private LocalDate baptismDate;

    @Column(name = "ministry_role") @Builder.Default private String ministryRole = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "member_type", nullable = false)
    @Builder.Default
    private MemberType memberType = MemberType.VISITOR;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MemberStatus status = MemberStatus.ACTIVE;
}
