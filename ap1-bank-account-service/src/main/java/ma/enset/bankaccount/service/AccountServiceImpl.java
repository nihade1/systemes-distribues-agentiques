package ma.enset.bankaccount.service;

import lombok.RequiredArgsConstructor;
import ma.enset.bankaccount.dto.BankAccountRequestDTO;
import ma.enset.bankaccount.dto.BankAccountResponseDTO;
import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.exceptions.AccountNotFoundException;
import ma.enset.bankaccount.mappers.AccountMapper;
import ma.enset.bankaccount.repositories.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final BankAccountRepository bankAccountRepository;
    private final AccountMapper accountMapper;

    @Override
    public BankAccountResponseDTO addAccount(BankAccountRequestDTO requestDTO) {
        BankAccount bankAccount = accountMapper.fromRequestDTO(requestDTO);
        bankAccount.setId(UUID.randomUUID().toString());
        bankAccount.setCreatedAt(Instant.now());
        return accountMapper.fromBankAccount(bankAccountRepository.save(bankAccount));
    }

    @Override
    public BankAccountResponseDTO updateAccount(String id, BankAccountRequestDTO requestDTO) {
        BankAccount bankAccount = findOrThrow(id);
        // Mise à jour partielle : seuls les champs fournis sont modifiés
        if (requestDTO.getBalance() != null) bankAccount.setBalance(requestDTO.getBalance());
        if (requestDTO.getCurrency() != null) bankAccount.setCurrency(requestDTO.getCurrency());
        if (requestDTO.getType() != null) bankAccount.setType(requestDTO.getType());
        return accountMapper.fromBankAccount(bankAccountRepository.save(bankAccount));
    }

    @Override
    @Transactional(readOnly = true)
    public BankAccountResponseDTO getAccount(String id) {
        return accountMapper.fromBankAccount(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BankAccountResponseDTO> listAccounts() {
        return bankAccountRepository.findAll().stream().map(accountMapper::fromBankAccount).toList();
    }

    @Override
    public void deleteAccount(String id) {
        bankAccountRepository.delete(findOrThrow(id));
    }

    private BankAccount findOrThrow(String id) {
        return bankAccountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
