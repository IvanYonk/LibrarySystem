package bg.tuvarna.library.domain.catalog;

/** Състояние на екземпляра в инвентара. */
public enum CopyState {
    /** В основния фонд – може да се изнася и да се ползва в читалня. */
    AVAILABLE,
    /** Архивиран (старо издание) – само в читалня. */
    ARCHIVED,
    /** Бракуван – окончателно изваден от употреба. */
    DISCARDED
}
