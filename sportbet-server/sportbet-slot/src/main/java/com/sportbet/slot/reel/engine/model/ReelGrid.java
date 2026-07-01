package com.sportbet.slot.reel.engine.model;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
public class ReelGrid {

    private final int reelCount;
    private final int rowCount;
    private final String[][] cells;

    public ReelGrid(int reelCount, int rowCount) {
        this.reelCount = reelCount;
        this.rowCount = rowCount;
        this.cells = new String[reelCount][rowCount];
    }

    public void set(int reel, int row, String symbol) {
        cells[reel][row] = symbol;
    }

    public String get(int reel, int row) {
        return cells[reel][row];
    }

    public List<List<String>> toView() {
        List<List<String>> view = new ArrayList<>();
        for (int row = 0; row < rowCount; row++) {
            List<String> line = new ArrayList<>();
            for (int reel = 0; reel < reelCount; reel++) {
                line.add(cells[reel][row]);
            }
            view.add(line);
        }
        return view;
    }

    public List<List<String>> toColumns() {
        List<List<String>> columns = new ArrayList<>();
        for (int reel = 0; reel < reelCount; reel++) {
            columns.add(List.of(cells[reel]));
        }
        return Collections.unmodifiableList(columns);
    }
}
