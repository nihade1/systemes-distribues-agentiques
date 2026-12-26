package ma.enset.bankaccount.service;

import ma.enset.bankaccount.dto.BankAccountRequestDTO;
import ma.enset.bankaccount.dto.BankAccountResponseDTO;

import java.util.List;

public interface AccountService {
    BankAccountResponseDTO addAccount(BankAccountRequestDTO requestDTO);
    BankAccountResponseDTO updateAccount(String id, BankAccountRequestDTO requestDTO);
    BankAccountResponseDTO getAccount(String id);
    List<BankAccountResponseDTO> listAccounts();
    void deleteAccount(String id);
}
