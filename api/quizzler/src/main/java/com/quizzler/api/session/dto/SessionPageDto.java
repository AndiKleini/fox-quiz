package com.quizzler.api.session.dto;

import java.util.List;

/**
 * One slice of the trainer's session list, served for the endless scrolling of REQ_7.
 *
 * Mirrors {@link DashboardQuestionPageDto} so that both lists of this application scroll
 * against the same contract. While a search term is given, {@code totalElements} and
 * {@code last} refer to the <b>matching</b> sessions, not to all of them.
 */
public class SessionPageDto {

    private final int page;
    private final int size;
    private final int totalElements;
    private final boolean last;
    private final List<SessionListItemDto> content;

    public SessionPageDto(int page,
                          int size,
                          int totalElements,
                          boolean last,
                          List<SessionListItemDto> content) {
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.last = last;
        this.content = content == null ? List.of() : List.copyOf(content);
    }

    /** 0-based index of this slice. */
    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    /** Number of sessions matching the request, across all slices. */
    public int getTotalElements() {
        return totalElements;
    }

    /** Whether this slice ends the list — the endless scrolling stops here. */
    public boolean isLast() {
        return last;
    }

    public List<SessionListItemDto> getContent() {
        return content;
    }
}
