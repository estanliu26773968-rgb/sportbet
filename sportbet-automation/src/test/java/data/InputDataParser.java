package data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InputDataParser {

    private static final Pattern KV = Pattern.compile("([\\w.]+)\\s*=\\s*([^;]+)");
    private static final Pattern AREA = Pattern.compile("area\\s*:\\s*(\\w+)\\s*,\\s*amount\\s*:\\s*([\\d.]+)");

    private InputDataParser() {
    }

    public static ParsedInput parse(String raw) {
        ParsedInput input = new ParsedInput();
        if (raw == null || raw.isBlank()) {
            return input;
        }
        Matcher areaMatcher = AREA.matcher(raw);
        while (areaMatcher.find()) {
            input.betAreas.add(new BetAreaSpec(areaMatcher.group(1), new BigDecimal(areaMatcher.group(2))));
        }
        Matcher kvMatcher = KV.matcher(raw);
        while (kvMatcher.find()) {
            String key = kvMatcher.group(1).trim();
            String value = kvMatcher.group(2).trim();
            input.rawFields.put(key, value);
            switch (key) {
                case "tableId" -> input.tableId = Long.parseLong(value);
                case "debugSeed" -> input.debugSeed = parseLong(value);
                case "idempotentKey" -> input.idempotentKeyTemplate = value;
                case "totalStake" -> input.totalStakeHint = new BigDecimal(value.replaceAll("[^\\d.]", ""));
                case "orderNo" -> input.orderNoHint = value;
                case "amount" -> {
                    if (input.betAreas.isEmpty()) {
                        input.betAreas.add(new BetAreaSpec("BANKER", new BigDecimal(value.replaceAll("[^\\d.]", ""))));
                    }
                }
                default -> {
                }
            }
        }
        if (raw.contains("庄赢") || raw.contains("debugSeed庄赢") || raw.contains("庄7点闲5点")) {
            input.requiredRoundResult = "BANKER";
        } else if (raw.contains("闲赢") || raw.contains("闲8点庄3点")) {
            input.requiredRoundResult = "PLAYER";
        } else if (raw.contains("和局")) {
            input.requiredRoundResult = "TIE";
        }
        if (raw.contains("Lucky6") || raw.contains("LUCKY_6")) {
            input.requiresLuckySix = true;
        }
        if (raw.contains("庄对")) {
            input.requiresBankerPair = true;
        }
        if (raw.contains("闲对")) {
            input.requiresPlayerPair = true;
        }
        if (raw.contains("双对")) {
            input.requiresBankerPair = true;
            input.requiresPlayerPair = true;
        }
        if (raw.contains("无对") || raw.contains("无庄对") || raw.contains("无闲对")) {
            input.requiresNoPair = true;
        }
        return input;
    }

    private static Long parseLong(String value) {
        String digits = value.replaceAll("[^\\d]", "");
        return digits.isBlank() ? null : Long.parseLong(digits);
    }

    public static class ParsedInput {
        public Long tableId;
        public Long debugSeed;
        public String idempotentKeyTemplate;
        public BigDecimal totalStakeHint;
        public String orderNoHint;
        public String requiredRoundResult;
        public boolean requiresLuckySix;
        public boolean requiresBankerPair;
        public boolean requiresPlayerPair;
        public boolean requiresNoPair;
        public final List<BetAreaSpec> betAreas = new ArrayList<>();
        public final Map<String, String> rawFields = new LinkedHashMap<>();

        public Optional<Long> debugSeedOptional() {
            return Optional.ofNullable(debugSeed);
        }
    }

    public record BetAreaSpec(String area, BigDecimal amount) {
    }
}
