package com.churchmanager.dto.member;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MemberRequestDTO {

    @NotBlank(message = "Nome completo é obrigatório")
    @Size(min = 3, max = 200, message = "Nome deve ter entre 3 e 200 caracteres")
    private String fullName;

    @Size(max = 14, message = "CPF deve ter no máximo 14 caracteres")
    private String cpf;

    @Size(max = 20, message = "Telefone deve ter no máximo 20 caracteres")
    private String phone;

    @Size(max = 20, message = "WhatsApp deve ter no máximo 20 caracteres")
    private String whatsapp;

    @Email(message = "Email deve ser válido")
    @Size(max = 200, message = "Email deve ter no máximo 200 caracteres")
    private String email;

    @Size(max = 300, message = "Endereço deve ter no máximo 300 caracteres")
    private String address;

    @Size(max = 100, message = "Cidade deve ter no máximo 100 caracteres")
    private String city;

    @Size(max = 2, message = "Estado deve ter no máximo 2 caracteres (sigla)")
    private String state;

    @Size(max = 10, message = "CEP deve ter no máximo 10 caracteres")
    private String zipCode;

    @Past(message = "Data de nascimento deve ser no passado")
    private java.time.LocalDate birthDate;

    private String maritalStatus;

    @PastOrPresent(message = "Data de batismo deve ser no passado ou hoje")
    private java.time.LocalDate baptismDate;

    @Size(max = 100, message = "Cargo ministerial deve ter no máximo 100 caracteres")
    private String ministryRole;

    private String memberType;

    private String status;

    @Size(max = 1000, message = "Observações devem ter no máximo 1000 caracteres")
    private String notes;

    /**
     * Atributos dinâmicos específicos por nicho de negócio (BusinessType).
     * Ex CLINIC:   { "procedimento": "Botox", "alergias": "Nenhuma" }
     * Ex WORKSHOP: { "placa": "ABC1234", "modelo": "Gol", "ano": 2022 }
     * Ex PETSHOP:  { "petNome": "Thor", "raca": "Labrador" }
     */
    private java.util.Map<String, Object> customData;
}
