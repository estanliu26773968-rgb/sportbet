package com.sportbet.wallet.mq;

import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import org.springframework.stereotype.Component;

@Component
public class WalletMessageConverter {

    public LedgerCommand toCommand(WalletLedgerMessage message) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(message.getIdempotentKey());
        command.setUserId(message.getUserId());
        command.setAccountId(message.getAccountId());
        command.setAccountType(message.getAccountType() != null ? message.getAccountType() : AccountType.FIAT);
        command.setCurrency(message.getCurrency() != null ? message.getCurrency() : "CNY");
        command.setChainType(message.getChainType());
        command.setBizType(message.getBizType());
        command.setBizOrderNo(message.getBizOrderNo());
        command.setAmount(message.getAmount());
        command.setWinAmount(message.getWinAmount());
        command.setSettleType(message.getSettleType());
        command.setRemark(message.getRemark());
        return command;
    }
}
