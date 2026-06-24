package com.churchmanager.service;

import com.churchmanager.dto.PageResponse;
import com.churchmanager.dto.member.*;
import com.churchmanager.entity.Tenant;
import com.churchmanager.entity.Customer;
import com.churchmanager.entity.SmallGroupMember;
import com.churchmanager.entity.enums.*;
import com.churchmanager.exception.DuplicateMemberException;
import com.churchmanager.exception.MemberNotFoundException;
import com.churchmanager.exception.InvalidMemberStatusException;
import com.churchmanager.repository.MemberRepository;
import com.churchmanager.repository.SmallGroupMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock private MemberRepository memberRepository;
    @Mock private SmallGroupMemberRepository smallGroupMemberRepository;
    @Mock private FileStorageService fileStorageService;

    @InjectMocks private MemberService memberService;

    private UUID tenantId;
    private UUID memberId;
    private Tenant church;
    private Customer member;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        memberId = UUID.randomUUID();

        church = new Tenant();
        church.setId(tenantId);

        member = Customer.builder()
                .tenant(church)
                .fullName("João Silva")
                .email("joao@email.com")
                .phone("11999999999")
                .cpf("123.456.789-00")
                .birthDate(LocalDate.of(1990, 5, 15))
                .memberType(MemberType.MEMBER)
                .status(MemberStatus.ACTIVE)
                .maritalStatus(MaritalStatus.MARRIED)
                .baptismDate(LocalDate.of(2010, 3, 20))
                .ministryRole("Diácono")
                .notes("Membro fiel")
                .build();
        member.setId(memberId);
        member.setCreatedAt(LocalDateTime.now());
        member.setUpdatedAt(LocalDateTime.now());
    }

    // ==================== CREATE ====================

    @Nested
    @DisplayName("Criar membro")
    class CreateMember {

        @Test
        @DisplayName("Deve criar membro com sucesso")
        void shouldCreateMemberSuccessfully() {
            MemberRequestDTO request = MemberRequestDTO.builder()
                    .fullName("Maria Santos")
                    .email("maria@email.com")
                    .phone("11888888888")
                    .memberType("member")
                    .build();

            when(memberRepository.findByEmailAndTenantId("maria@email.com", tenantId)).thenReturn(Optional.empty());
            when(memberRepository.save(any(Customer.class))).thenAnswer(invocation -> {
                Customer saved = invocation.getArgument(0);
                saved.setId(UUID.randomUUID());
                saved.setCreatedAt(LocalDateTime.now());
                saved.setUpdatedAt(LocalDateTime.now());
                // Set church reference
                Tenant c = new Tenant();
                c.setId(tenantId);
                saved.setTenant(c);
                return saved;
            });

            MemberResponseDTO result = memberService.createMember(request, tenantId);

            assertThat(result).isNotNull();
            assertThat(result.getFullName()).isEqualTo("Maria Santos");
            assertThat(result.getEmail()).isEqualTo("maria@email.com");
            verify(memberRepository).save(any(Customer.class));
        }

        @Test
        @DisplayName("Deve lançar exceção ao criar membro com email duplicado")
        void shouldThrowWhenDuplicateEmail() {
            MemberRequestDTO request = MemberRequestDTO.builder()
                    .fullName("Maria Santos")
                    .email("joao@email.com")
                    .build();

            when(memberRepository.findByEmailAndTenantId("joao@email.com", tenantId))
                    .thenReturn(Optional.of(member));

            assertThatThrownBy(() -> memberService.createMember(request, tenantId))
                    .isInstanceOf(DuplicateMemberException.class)
                    .hasMessageContaining("email");
        }

        @Test
        @DisplayName("Deve lançar exceção ao criar membro com CPF duplicado")
        void shouldThrowWhenDuplicateCpf() {
            MemberRequestDTO request = MemberRequestDTO.builder()
                    .fullName("Maria Santos")
                    .cpf("123.456.789-00")
                    .build();

            when(memberRepository.findByCpfAndTenantId("123.456.789-00", tenantId))
                    .thenReturn(Optional.of(member));

            assertThatThrownBy(() -> memberService.createMember(request, tenantId))
                    .isInstanceOf(DuplicateMemberException.class)
                    .hasMessageContaining("CPF");
        }
    }

    // ==================== GET ====================

    @Nested
    @DisplayName("Obter membro")
    class GetMember {

        @Test
        @DisplayName("Deve retornar membro existente")
        void shouldReturnExistingMember() {
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            MemberResponseDTO result = memberService.getMember(memberId, tenantId);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(memberId);
            assertThat(result.getFullName()).isEqualTo("João Silva");
            assertThat(result.getAge()).isNotNull();
        }

        @Test
        @DisplayName("Deve lançar exceção quando membro não encontrado")
        void shouldThrowWhenMemberNotFound() {
            UUID unknownId = UUID.randomUUID();
            when(memberRepository.findByIdAndTenantId(unknownId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.getMember(unknownId, tenantId))
                    .isInstanceOf(MemberNotFoundException.class);
        }

        @Test
        @DisplayName("Deve calcular idade corretamente")
        void shouldCalculateAgeCorrectly() {
            member.setBirthDate(LocalDate.of(2000, 1, 1));
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            MemberResponseDTO result = memberService.getMember(memberId, tenantId);

            assertThat(result.getAge()).isGreaterThanOrEqualTo(25);
        }
    }

    // ==================== UPDATE ====================

    @Nested
    @DisplayName("Atualizar membro")
    class UpdateMember {

        @Test
        @DisplayName("Deve atualizar membro com sucesso")
        void shouldUpdateMemberSuccessfully() {
            MemberRequestDTO request = MemberRequestDTO.builder()
                    .fullName("João Silva Atualizado")
                    .email("joao.novo@email.com")
                    .build();

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(memberRepository.findByEmailAndTenantId("joao.novo@email.com", tenantId)).thenReturn(Optional.empty());
            when(memberRepository.save(any(Customer.class))).thenReturn(member);
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            MemberResponseDTO result = memberService.updateMember(memberId, request, tenantId);

            assertThat(result).isNotNull();
            verify(memberRepository).save(any(Customer.class));
        }

        @Test
        @DisplayName("Deve lançar exceção ao atualizar com email duplicado de outro membro")
        void shouldThrowWhenUpdatingWithDuplicateEmail() {
            Customer otherMember = Customer.builder().build();
            otherMember.setId(UUID.randomUUID());

            MemberRequestDTO request = MemberRequestDTO.builder()
                    .fullName("João Silva")
                    .email("outro@email.com")
                    .build();

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(memberRepository.findByEmailAndTenantId("outro@email.com", tenantId))
                    .thenReturn(Optional.of(otherMember));

            assertThatThrownBy(() -> memberService.updateMember(memberId, request, tenantId))
                    .isInstanceOf(DuplicateMemberException.class);
        }
    }

    // ==================== DELETE (soft) ====================

    @Nested
    @DisplayName("Deletar membro")
    class DeleteMember {

        @Test
        @DisplayName("Deve desativar membro (soft delete)")
        void shouldSoftDeleteMember() {
            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(memberRepository.save(any(Customer.class))).thenReturn(member);

            memberService.deleteMember(memberId, tenantId);

            assertThat(member.getStatus()).isEqualTo(MemberStatus.INACTIVE);
            verify(memberRepository).save(member);
        }

        @Test
        @DisplayName("Deve lançar exceção ao deletar membro inexistente")
        void shouldThrowWhenDeletingNonExistentMember() {
            UUID unknownId = UUID.randomUUID();
            when(memberRepository.findByIdAndTenantId(unknownId, tenantId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.deleteMember(unknownId, tenantId))
                    .isInstanceOf(MemberNotFoundException.class);
        }
    }

    // ==================== LIST ====================

    @Nested
    @DisplayName("Listar membros")
    class ListMembers {

        @Test
        @DisplayName("Deve listar membros com paginação")
        void shouldListMembersWithPagination() {
            MemberFilterDTO filter = MemberFilterDTO.builder().build();
            Page<Customer> page = new PageImpl<>(List.of(member), PageRequest.of(0, 20), 1);

            when(memberRepository.findAllByTenantIdWithFilters(
                    eq(tenantId), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                    .thenReturn(page);

            PageResponse<MemberListResponseDTO> result = memberService.listMembers(filter, tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getTotalElements()).isEqualTo(1);
            assertThat(result.getContent().get(0).getFullName()).isEqualTo("João Silva");
        }

        @Test
        @DisplayName("Deve filtrar por tipo de membro")
        void shouldFilterByMemberType() {
            MemberFilterDTO filter = MemberFilterDTO.builder().memberType("member").build();
            Page<Customer> page = new PageImpl<>(List.of(member), PageRequest.of(0, 20), 1);

            when(memberRepository.findAllByTenantIdWithFilters(
                    eq(tenantId), eq(MemberType.MEMBER), isNull(), isNull(), isNull(), any(Pageable.class)))
                    .thenReturn(page);

            PageResponse<MemberListResponseDTO> result = memberService.listMembers(filter, tenantId, 0, 20);

            assertThat(result.getContent()).hasSize(1);
        }
    }

    // ==================== STATISTICS ====================

    @Nested
    @DisplayName("Estatísticas")
    class Statistics {

        @Test
        @DisplayName("Deve retornar estatísticas completas")
        void shouldReturnCompleteStatistics() {
            when(memberRepository.countByTenantId(tenantId)).thenReturn(100L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.ACTIVE)).thenReturn(80L);
            when(memberRepository.countByTenantIdAndStatus(tenantId, MemberStatus.INACTIVE)).thenReturn(20L);
            when(memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.VISITOR)).thenReturn(15L);
            when(memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.CONGREGANT)).thenReturn(25L);
            when(memberRepository.countByTenantIdAndMemberType(tenantId, MemberType.MEMBER)).thenReturn(60L);
            when(memberRepository.countByTenantIdAndBaptismDateIsNotNull(tenantId)).thenReturn(55L);
            when(memberRepository.countBirthdaysByMonth(eq(tenantId), anyInt())).thenReturn(8L);
            when(smallGroupMemberRepository.countMembersWithGroup(tenantId)).thenReturn(50L);
            when(memberRepository.countByTenantIdGroupByType(tenantId)).thenReturn(List.of(
                    new Object[]{MemberType.MEMBER, 60L},
                    new Object[]{MemberType.VISITOR, 15L}
            ));
            when(memberRepository.countByTenantIdGroupByMaritalStatus(tenantId)).thenReturn(List.of(
                    new Object[]{MaritalStatus.MARRIED, 40L},
                    new Object[]{MaritalStatus.SINGLE, 35L}
            ));

            MemberStatisticsDTO result = memberService.getStatistics(tenantId);

            assertThat(result.getTotalMembers()).isEqualTo(100);
            assertThat(result.getActiveMembers()).isEqualTo(80);
            assertThat(result.getInactiveMembers()).isEqualTo(20);
            assertThat(result.getVisitors()).isEqualTo(15);
            assertThat(result.getCongregants()).isEqualTo(25);
            assertThat(result.getFullMembers()).isEqualTo(60);
            assertThat(result.getMembersWithBaptism()).isEqualTo(55);
            assertThat(result.getMembersWithoutGroup()).isEqualTo(30); // 80 - 50
            assertThat(result.getBirthdaysThisMonth()).isEqualTo(8);
            assertThat(result.getByType()).hasSize(2);
            assertThat(result.getByMaritalStatus()).hasSize(2);
        }
    }

    // ==================== BIRTHDAYS ====================

    @Nested
    @DisplayName("Aniversariantes")
    class Birthdays {

        @Test
        @DisplayName("Deve retornar aniversariantes do mês")
        void shouldReturnBirthdayMembers() {
            member.setBirthDate(LocalDate.of(1990, 6, 15));
            when(memberRepository.findBirthdaysByMonth(tenantId, 6)).thenReturn(List.of(member));

            List<MemberListResponseDTO> result = memberService.getBirthdays(tenantId, 6);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getFullName()).isEqualTo("João Silva");
        }

        @Test
        @DisplayName("Deve lançar exceção para mês inválido")
        void shouldThrowForInvalidMonth() {
            assertThatThrownBy(() -> memberService.getBirthdays(tenantId, 13))
                    .isInstanceOf(com.churchmanager.exception.BadRequestException.class)
                    .hasMessageContaining("Mês inválido");
        }
    }

    // ==================== PHOTO UPLOAD ====================

    @Nested
    @DisplayName("Upload de foto")
    class PhotoUpload {

        @Test
        @DisplayName("Deve fazer upload da foto com sucesso")
        void shouldUploadPhotoSuccessfully() {
            MultipartFile file = mock(MultipartFile.class);

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(fileStorageService.storeFile(file)).thenReturn("/uploads/photos/uuid-test.jpg");
            when(memberRepository.save(any(Customer.class))).thenReturn(member);
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            MemberResponseDTO result = memberService.uploadPhoto(memberId, tenantId, file);

            assertThat(result).isNotNull();
            verify(fileStorageService).storeFile(file);
            verify(memberRepository).save(any(Customer.class));
        }

        @Test
        @DisplayName("Deve deletar foto anterior ao fazer novo upload")
        void shouldDeletePreviousPhotoOnNewUpload() {
            member.setPhotoUrl("/uploads/photos/old-photo.jpg");
            MultipartFile file = mock(MultipartFile.class);

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(fileStorageService.storeFile(file)).thenReturn("/uploads/photos/new-photo.jpg");
            when(memberRepository.save(any(Customer.class))).thenReturn(member);
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            memberService.uploadPhoto(memberId, tenantId, file);

            verify(fileStorageService).deleteFile("/uploads/photos/old-photo.jpg");
            verify(fileStorageService).storeFile(file);
        }
    }

    // ==================== STATUS UPDATE ====================

    @Nested
    @DisplayName("Atualizar status")
    class UpdateStatus {

        @Test
        @DisplayName("Deve atualizar status com sucesso")
        void shouldUpdateStatusSuccessfully() {
            MemberStatusUpdateDTO request = new MemberStatusUpdateDTO("inactive");

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));
            when(memberRepository.save(any(Customer.class))).thenReturn(member);
            when(smallGroupMemberRepository.findActiveByMemberId(memberId)).thenReturn(Collections.emptyList());

            MemberResponseDTO result = memberService.updateStatus(memberId, tenantId, request);

            assertThat(result).isNotNull();
            assertThat(member.getStatus()).isEqualTo(MemberStatus.INACTIVE);
        }

        @Test
        @DisplayName("Deve lançar exceção para status inválido")
        void shouldThrowForInvalidStatus() {
            MemberStatusUpdateDTO request = new MemberStatusUpdateDTO("invalid_status");

            when(memberRepository.findByIdAndTenantId(memberId, tenantId)).thenReturn(Optional.of(member));

            assertThatThrownBy(() -> memberService.updateStatus(memberId, tenantId, request))
                    .isInstanceOf(InvalidMemberStatusException.class);
        }
    }
}
