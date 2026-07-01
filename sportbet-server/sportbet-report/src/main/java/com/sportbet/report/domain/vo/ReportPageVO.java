package com.sportbet.report.domain.vo;

import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class ReportPageVO<T, S> {

    private long total;
    private List<T> records;
    private S summary;

    public static <T, S> ReportPageVO<T, S> of(long total, List<T> records, S summary) {
        ReportPageVO<T, S> vo = new ReportPageVO<>();
        vo.setTotal(total);
        vo.setRecords(records == null ? Collections.emptyList() : records);
        vo.setSummary(summary);
        return vo;
    }
}
