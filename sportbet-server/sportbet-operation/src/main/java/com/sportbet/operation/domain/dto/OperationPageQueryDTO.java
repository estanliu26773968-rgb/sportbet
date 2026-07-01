package com.sportbet.operation.domain.dto;

import lombok.Data;

@Data
public class OperationPageQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    public int resolvePage() {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    public int resolveSize() {
        if (pageSize == null || pageSize < 1) {
            return 20;
        }
        return Math.min(pageSize, 200);
    }

    public long getOffset() {
        return (long) (resolvePage() - 1) * resolveSize();
    }
}
