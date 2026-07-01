package com.sportbet.crypto.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.crypto")
public class CryptoProperties {

    private String apiKey = "sportbet-crypto-callback-secret";
    private BigDecimal hotWalletBalance = new BigDecimal("1000000.0000");
    private int trc20Confirmations = 20;
    private int erc20Confirmations = 12;
    private int bep20Confirmations = 15;
    private BigDecimal withdrawFeeTrc20 = new BigDecimal("1.0000");
    private BigDecimal withdrawFeeErc20 = new BigDecimal("5.0000");
    private BigDecimal withdrawFeeBep20 = new BigDecimal("0.5000");

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public BigDecimal getHotWalletBalance() {
        return hotWalletBalance;
    }

    public void setHotWalletBalance(BigDecimal hotWalletBalance) {
        this.hotWalletBalance = hotWalletBalance;
    }

    public int getTrc20Confirmations() {
        return trc20Confirmations;
    }

    public void setTrc20Confirmations(int trc20Confirmations) {
        this.trc20Confirmations = trc20Confirmations;
    }

    public int getErc20Confirmations() {
        return erc20Confirmations;
    }

    public void setErc20Confirmations(int erc20Confirmations) {
        this.erc20Confirmations = erc20Confirmations;
    }

    public int getBep20Confirmations() {
        return bep20Confirmations;
    }

    public void setBep20Confirmations(int bep20Confirmations) {
        this.bep20Confirmations = bep20Confirmations;
    }

    public BigDecimal getWithdrawFeeTrc20() {
        return withdrawFeeTrc20;
    }

    public void setWithdrawFeeTrc20(BigDecimal withdrawFeeTrc20) {
        this.withdrawFeeTrc20 = withdrawFeeTrc20;
    }

    public BigDecimal getWithdrawFeeErc20() {
        return withdrawFeeErc20;
    }

    public void setWithdrawFeeErc20(BigDecimal withdrawFeeErc20) {
        this.withdrawFeeErc20 = withdrawFeeErc20;
    }

    public BigDecimal getWithdrawFeeBep20() {
        return withdrawFeeBep20;
    }

    public void setWithdrawFeeBep20(BigDecimal withdrawFeeBep20) {
        this.withdrawFeeBep20 = withdrawFeeBep20;
    }
}
