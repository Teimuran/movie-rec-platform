package com.movierec.platform.tracking;

/**
 * Personal system-list statuses. Display labels are Russian per the ru-RU policy.
 */
public enum MovieListStatus {
    WATCHED("Просмотрено"),
    WATCHING_LATER("Буду смотреть"),
    FAVORITE("Любимое");

    private final String displayLabel;

    MovieListStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String displayLabel() {
        return displayLabel;
    }
}
