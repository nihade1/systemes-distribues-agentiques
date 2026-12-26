package ma.enset.bankaccount.mappers;

import ma.enset.bankaccount.dto.BankAccountRequestDTO;
import ma.enset.bankaccount.dto.BankAccountResponseDTO;
import ma.enset.bankaccount.entities.BankAccount;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    public BankAccountResponseDTO fromBankAccount(BankAccount bankAccount) {
        BankAccountResponseDTO dto = new BankAccountResponseDTO();
        BeanUtils.copyProperties(bankAccount, dto);
        return dto;
    }

    public BankAccount fromRequestDTO(BankAccountRequestDTO requestDTO) {
        BankAccount bankAccount = new BankAccount();
        BeanUtils.copyProperties(requestDTO, bankAccount);
        return bankAccount;
    }
}
