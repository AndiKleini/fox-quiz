package com.quizzler.api.session.dto;

import java.util.List;

/**
 * One slice of the dashboard's question list, served for the endless scrolling of REQ_5.
 *
 * The order is the one defined by the session's specification and therefore stable across
 * loads: the slice with index {@code page} holds the questions at the specification
 * positions {@code page * size} to {@code page * size + size - 1}.
 */
public class DashboardQuestionPageDto {

    private final int page;
    private final int size;
    private final int totalElements;
    private final boolean last;
    private final List<DashboardQuestionDto> content;
    public DashboardQuestionPageDto(int page,
                                    int size,
                                    int totalElements,
                                    boolean last,
                                    List<DashboardQuestionDto> content) {
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.last = last;
        this.content = content == null ? List.of() : List.copyOf(content);
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    /** Number of questions of the session's specification, not the size of this slice. */
    public int getTotalElements() {
        return totalElements;
    }

    /** Whether this slice ends the list — the client stops requesting further pages then. */
    public boolean isLast() {
        return last;
    }

    public List<DashboardQuestionDto> getContent() {
        return content;
    }
}
