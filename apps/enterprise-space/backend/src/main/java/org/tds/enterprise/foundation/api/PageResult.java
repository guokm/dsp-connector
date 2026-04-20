package org.tds.enterprise.foundation.api;

import java.util.List;

/**
 * 通用分页返回体。
 */
public record PageResult<T>(
        List<T> records,
        long total,
        long size,
        long current,
        long pages) {

    public static <T> PageResult<T> of(List<T> records, long total, long current, long size) {
        var pages = size <= 0 ? 0 : (long) Math.ceil((double) total / size);
        return new PageResult<>(records, total, size, current, pages);
    }
}
