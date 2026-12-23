package ru.course.minesweeper.server.net;

import java.io.ObjectInputFilter;

/**
 * Фабрика фильтров десериализации для сетевого протокола.
 */
public final class SerializationFilters {

    public static final String PROTOCOL_FILTER_PATTERN =
            "ru.course.minesweeper.common.**;java.lang.*;java.util.*;!*";

    private SerializationFilters() {
    }

    /**
     * Создаёт {@link ObjectInputFilter}, разрешающий только классы из пакета common, java.lang и java.util.
     *
     * @return фильтр десериализации
     */
    public static ObjectInputFilter protocolFilter() {
        return ObjectInputFilter.Config.createFilter(PROTOCOL_FILTER_PATTERN);
    }
}
