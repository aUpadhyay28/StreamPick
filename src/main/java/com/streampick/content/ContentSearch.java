package com.streampick.content;

/** Optional catalog filters; any of them may be null. */
public record ContentSearch(String q, Genre genre, ContentType type, Integer yearFrom, Integer yearTo) {
}
