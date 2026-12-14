package dev.aboubacar.bankaccountservice.mapper;

import dev.aboubacar.bankaccountservice.dto.BankAccountCreateRequest;
import dev.aboubacar.bankaccountservice.dto.BankAccountResponse;
import dev.aboubacar.bankaccountservice.dto.BankAccountUpdateRequest;
import dev.aboubacar.bankaccountservice.entite.BankAccount;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BankAccountMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    BankAccount toEntity(BankAccountCreateRequest request);

    BankAccountResponse toResponse(BankAccount account);

    List<BankAccountResponse> toResponses(List<BankAccount> accounts);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void updateEntity(BankAccountUpdateRequest request, @MappingTarget BankAccount account);
}
