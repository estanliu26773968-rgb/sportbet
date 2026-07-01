package com.sportbet.lottery.util;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SsqCompoundUtil {

    private SsqCompoundUtil() {
    }

    @Getter
    public static class ExpandResult {
        private final int betCount;
        private final List<String> lines;

        public ExpandResult(int betCount, List<String> lines) {
            this.betCount = betCount;
            this.lines = lines;
        }
    }

    public static ExpandResult expand(String betNumbers, boolean compound, int maxCompoundLines) {
        if (!compound) {
            SsqNumberUtil.validateBetNumbers(betNumbers);
            return new ExpandResult(1, List.of(betNumbers));
        }
        if (betNumbers == null || !betNumbers.contains("|")) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "复式号码格式错误");
        }
        String[] parts = betNumbers.split("\\|");
        if (parts.length != 2) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "复式号码格式错误");
        }
        List<Integer> reds = parseBalls(parts[0], 1, 33, "红球", true);
        List<Integer> blues = parseBalls(parts[1], 1, 16, "蓝球", false);
        if (reds.size() < 6) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "复式红球至少6个");
        }
        if (reds.size() == 6 && blues.size() == 1) {
            SsqNumberUtil.validateBetNumbers(betNumbers);
            return new ExpandResult(1, List.of(formatLine(reds, blues.get(0))));
        }
        List<String> lines = new ArrayList<>();
        combineReds(reds, 0, new ArrayList<>(), 6, selected -> {
            for (Integer blue : blues) {
                lines.add(formatLine(selected, blue));
            }
        });
        if (lines.isEmpty()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "复式展开失败");
        }
        if (lines.size() > maxCompoundLines) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "复式注数超限");
        }
        return new ExpandResult(lines.size(), lines);
    }

    private static void combineReds(List<Integer> reds, int index, List<Integer> selected, int pick,
                                    java.util.function.Consumer<List<Integer>> consumer) {
        if (selected.size() == pick) {
            consumer.accept(new ArrayList<>(selected));
            return;
        }
        if (index >= reds.size()) {
            return;
        }
        selected.add(reds.get(index));
        combineReds(reds, index + 1, selected, pick, consumer);
        selected.remove(selected.size() - 1);
        combineReds(reds, index + 1, selected, pick, consumer);
    }

    private static List<Integer> parseBalls(String part, int min, int max, String label, boolean unique) {
        String[] tokens = part.split(",");
        if (tokens.length == 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "不能为空");
        }
        Set<Integer> seen = new HashSet<>();
        List<Integer> values = new ArrayList<>();
        for (String token : tokens) {
            int num = parseBall(token.trim(), min, max, label);
            if (unique && !seen.add(num)) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "不能重复");
            }
            values.add(num);
        }
        return values;
    }

    private static int parseBall(String value, int min, int max, String label) {
        try {
            int num = Integer.parseInt(value);
            if (num < min || num > max) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "号码超出范围");
            }
            return num;
        } catch (NumberFormatException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "号码格式错误");
        }
    }

    private static String formatLine(List<Integer> reds, int blue) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < reds.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(String.format("%02d", reds.get(i)));
        }
        sb.append('|').append(String.format("%02d", blue));
        return sb.toString();
    }
}
