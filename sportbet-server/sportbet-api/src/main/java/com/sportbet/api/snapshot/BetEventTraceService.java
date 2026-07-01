package com.sportbet.api.snapshot;

import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.wallet.domain.vo.LedgerVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Builds ordered bet lifecycle trace from authoritative bet + ledger records.
 */
@Service
public class BetEventTraceService {

    public List<BetLifecycleEventVO> buildTrace(List<BetOrderVO> bets, List<LedgerVO> ledger) {
        List<BetLifecycleEventVO> events = new ArrayList<>();

        for (BetOrderVO bet : bets) {
            if (bet == null || bet.getOrderNo() == null) {
                continue;
            }
            BetLifecycleEventVO placed = new BetLifecycleEventVO();
            placed.setEventId(UUID.randomUUID().toString());
            placed.setTraceId(bet.getOrderNo());
            placed.setPhase(resolveBetPhase(bet));
            placed.setOrderNo(bet.getOrderNo());
            placed.setAmount(bet.getTotalStake());
            placed.setBetStatus(bet.getStatus());
            placed.setOccurredAt(bet.getCreatedAt());
            placed.setSource("sportsbook");
            events.add(placed);

            if (bet.getSettledAt() != null) {
                BetLifecycleEventVO settled = new BetLifecycleEventVO();
                settled.setEventId(UUID.randomUUID().toString());
                settled.setTraceId(bet.getOrderNo());
                settled.setPhase("SETTLED");
                settled.setOrderNo(bet.getOrderNo());
                settled.setAmount(bet.getActualWin());
                settled.setBetStatus(bet.getStatus());
                settled.setOccurredAt(bet.getSettledAt());
                settled.setSource("sportsbook");
                events.add(settled);
            }
        }

        for (LedgerVO entry : ledger) {
            if (entry == null || !isBetRelatedLedger(entry)) {
                continue;
            }
            BetLifecycleEventVO debit = new BetLifecycleEventVO();
            debit.setEventId(UUID.randomUUID().toString());
            debit.setTraceId(entry.getBizOrderNo());
            debit.setPhase("WALLET_DEBIT");
            debit.setOrderNo(entry.getBizOrderNo());
            debit.setBizType(entry.getBizType());
            debit.setAmount(entry.getAmount());
            debit.setDirection(entry.getDirection());
            debit.setOccurredAt(entry.getCreatedAt());
            debit.setSource("wallet");
            events.add(debit);
        }

        events.sort(Comparator
                .comparing(BetLifecycleEventVO::getOccurredAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(BetLifecycleEventVO::getPhase, Comparator.nullsLast(String::compareTo)));
        return events;
    }

    public List<BetLifecycleEventVO> traceForOrder(List<BetLifecycleEventVO> all, String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            return List.of();
        }
        return all.stream()
                .filter(e -> orderNo.equals(e.getOrderNo()) || orderNo.equals(e.getTraceId()))
                .toList();
    }

    private static String resolveBetPhase(BetOrderVO bet) {
        if (bet.getStatus() != null && bet.getStatus() >= 2) {
            return "SETTLED";
        }
        return "BET_PLACED";
    }

    private static boolean isBetRelatedLedger(LedgerVO entry) {
        String biz = entry.getBizType();
        if (biz == null) {
            return false;
        }
        return biz.contains("SPORT") || biz.contains("BET");
    }
}
