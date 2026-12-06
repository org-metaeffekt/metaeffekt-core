/*
 * Copyright 2009-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.metaeffekt.core.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TableFormattingUtil {

    /**
     * Formats the given rows as a horizontal markdown table, keeping the columns in the order they first appear.
     *
     * @param rows the rows to format, each mapping column names to values.
     * @return the table lines, or an empty list if no rows are given.
     * @see #formatHorizontalTable(List, List)
     */
    public static List<String> formatHorizontalTable(List<Map<String, String>> rows) {
        return formatHorizontalTable(rows, Collections.emptyList());
    }

    /**
     * Formats the given rows as a horizontal markdown table.
     * <p>
     * Each map is one row and each key is one column, the header contains the names of all columns.
     * Column widths adjust to the longest string in each column, either the column name or one of its values.
     * Columns listed in {@code columnOrder} come first in that order, all others follow in the order they first appear.
     * Line breaks in values are replaced with {@code <br>} and missing values are left empty.
     * <h4>Example Output:</h4>
     * <pre>
     * | Name   | Type  | Other  |
     * |--------|-------|--------|
     * | Model1 | Type1 | Value1 |
     * | Model2 | Type2 |        |
     * </pre>
     *
     * @param rows        the rows to format, each mapping column names to values.
     * @param columnOrder the column names to place first, in this order.
     * @return the table lines, or an empty list if no rows are given.
     */
    public static List<String> formatHorizontalTable(List<Map<String, String>> rows, List<String> columnOrder) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }

        // collecting all unique attribute names and determining max width for each column
        final Map<String, Integer> attributeWidths = new LinkedHashMap<>();
        for (Map<String, String> row : rows) {
            for (Map.Entry<String, String> entry : row.entrySet()) {
                final int maxAttributeLength = Math.max(entry.getKey().length(), normalizeValue(entry.getValue()).length());
                attributeWidths.put(entry.getKey(), Math.max(attributeWidths.getOrDefault(entry.getKey(), 0), maxAttributeLength));
            }
        }

        final Map<String, Integer> orderedAttributeWidths = orderColumns(attributeWidths, columnOrder);
        // header and separator
        final String header = orderedAttributeWidths.entrySet().stream()
                .map(entry -> StringUtils.rightPad(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(" | ", "| ", " |"));
        final String separator = orderedAttributeWidths.values().stream()
                .map(width -> StringUtils.repeat("-", width + 2))
                .collect(Collectors.joining("|", "|", "|"));

        final List<String> table = new ArrayList<>();
        table.add(header);
        table.add(separator);

        // one line per row
        for (Map<String, String> row : rows) {
            table.add(orderedAttributeWidths.entrySet().stream()
                    .map(entry -> StringUtils.rightPad(normalizeValue(row.get(entry.getKey())), entry.getValue()))
                    .collect(Collectors.joining(" | ", "| ", " |")));
        }

        return table;
    }

    /**
     * Formats the given entries as a vertical list of attribute-value pairs, keeping the attributes in the order they appear.
     *
     * @param entries the entries to format, each mapping attribute names to values.
     * @return the list lines, or an empty list if no entries are given.
     * @see #formatVerticalList(List, List)
     */
    public static List<String> formatVerticalList(List<Map<String, String>> entries) {
        return formatVerticalList(entries, Collections.emptyList());
    }

    /**
     * Formats the given entries as a vertical list of attribute-value pairs.
     * <p>
     * Each attribute is one line and entries are separated by an empty line.
     * Attributes listed in {@code attributeOrder} come first in that order, all others follow in the order they appear.
     * Attribute names are padded to the longest name across all entries, values are not padded.
     * Line breaks in values are replaced with {@code <br>}.
     * <h4>Example Output:</h4>
     * <pre>
     * | name  | Model1
     * | type  | Type1
     * | value | Value1
     *
     * | name  | Model2
     * | type  | Type2
     * | value | Value2
     * </pre>
     *
     * @param entries        the entries to format, each mapping attribute names to values.
     * @param attributeOrder the attribute names to place first, in this order.
     * @return the list lines, or an empty list if no entries are given.
     */
    public static List<String> formatVerticalList(List<Map<String, String>> entries, List<String> attributeOrder) {
        if (entries == null || entries.isEmpty()) {
            return new ArrayList<>();
        }

        final int maxKeyLength = entries.stream()
                .mapToInt(entry -> entry.keySet().stream().mapToInt(String::length).max().orElse(0))
                .max().orElse(0);

        final List<String> lines = new ArrayList<>();
        for (Iterator<Map<String, String>> iterator = entries.iterator(); iterator.hasNext(); ) {
            for (Map.Entry<String, String> attribute : orderColumns(iterator.next(), attributeOrder).entrySet()) {
                lines.add("| " + StringUtils.rightPad(attribute.getKey(), maxKeyLength) + " | " + normalizeValue(attribute.getValue()));
            }
            if (iterator.hasNext()) {
                lines.add("");
            }
        }

        return lines;
    }

    private static String normalizeValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r\n", "<br>").replace("\n", "<br>");
    }

    private static <V> Map<String, V> orderColumns(Map<String, V> columns, List<String> columnOrder) {
        return columns.entrySet().stream()
                .sorted(Comparator.comparing(entry -> {
                    final int index = columnOrder.indexOf(entry.getKey());
                    return index == -1 ? Integer.MAX_VALUE : index;
                }))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
    }
}
