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
package org.metaeffekt.core.inventory.processor.report;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;

import java.util.*;
import java.util.stream.Collectors;

@Setter
@Getter
@Slf4j
public class StatisticsOverviewTable extends AbstractStatisticsOverviewTable<StatisticsOverviewTable.SeverityToStatusRow> {

    private boolean includeAssessedColumn = true;

    public StatisticsOverviewTable(boolean usesEffectiveSeverity) {
        super(usesEffectiveSeverity);
    }

    public List<SeverityToStatusRow> getRows() {
        return rows;
    }

    public boolean isUsesEffectiveSeverity() {
        return usesEffectiveSeverity;
    }

    @Override
    public SeverityToStatusRow findOrCreateRowBySeverity(CentralSecurityPolicyConfiguration securityPolicy, String severity) {
        final String normalizedSeverity = normalize(severity);
        return rows.stream()
                .filter(row -> row.isSeverity(normalizedSeverity))
                .findFirst()
                .orElseGet(() -> {
                    final SeverityToStatusRow row = new SeverityToStatusRow(securityPolicy, normalizedSeverity);
                    this.rows.add(row);
                    return row;
                });
    }

    @Override
    public SeverityToStatusRow findRowBySeverity(String severity) {
        return super.findRowBySeverity(severity);
    }

    public void removeColumnIfEmpty(String columnName) {
        if (columnName == null) return;
        final String normalizedColumnName = normalize(columnName);
        boolean isEmpty = true;
        for (SeverityToStatusRow row : rows) {
            if (row.getCount(normalizedColumnName) > 0) {
                isEmpty = false;
                break;
            }
        }
        if (isEmpty) {
            for (SeverityToStatusRow row : rows) {
                row.getStatusCountMap().remove(normalizedColumnName);
            }
        }
    }

    @Override
    public List<String> getHeaders() {
        final List<String> headers = new ArrayList<>();
        headers.add("severity");

        final Set<String> severityHeadersFromRows = new LinkedHashSet<>();
        for (SeverityToStatusRow row : rows) {
            severityHeadersFromRows.addAll(row.keySet());
        }
        headers.addAll(severityHeadersFromRows);

        headers.add("total");
        if (includeAssessedColumn) {
            headers.add("assessed");
        }

        return headers.stream().map(AbstractStatisticsOverviewTable::capitalizeWords).collect(Collectors.toList());
    }

    @Override
    public List<String> getTableRowValues(String severity) {
        final SeverityToStatusRow row = findRowBySeverity(severity);
        if (row == null) return Collections.emptyList();
        final List<String> values = new ArrayList<>();
        values.add(row.getCapitalizedSeverity());
        for (String status : row.keySet()) {
            values.add(String.valueOf(row.getCount(status)));
        }
        values.add(String.valueOf(row.getTotal()));
        values.add(row.getAssessed());
        return values;
    }

    /**
     * Checks if the table is empty.<br>
     * The table is considered empty if all cells have the value "0".
     *
     * @return true if the table is empty, false otherwise.
     */
    public boolean isEmpty() {
        return rows.stream()
                .allMatch(row -> row.getTotal() == 0);
    }

    protected static String normalize(String s) {
        return s.toLowerCase();
    }

    public static String capitalizeWords(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return Arrays.stream(s.split(" "))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    @Override
    public String toString() {
        final List<SeverityToStatusRow> severityToStatusRows = getRows();
        final List<String> headers = getHeaders();

        final String[][] cells = new String[severityToStatusRows.size() + 1][headers.size()];

        // fill header
        for (int i = 0; i < headers.size(); i++) {
            cells[0][i] = headers.get(i);
        }

        // fill cells
        for (int i = 1; i < severityToStatusRows.size() + 1; i++) {
            final SeverityToStatusRow row = severityToStatusRows.get(i - 1);
            cells[i][0] = row.getCapitalizedSeverity();
            for (int j = 1; j < headers.size() - 2; j++) {
                cells[i][j] = String.valueOf(row.getCount(headers.get(j)));
            }
            if (includeAssessedColumn) {
                cells[i][cells[i].length - 2] = String.valueOf(row.getTotal());
                cells[i][cells[i].length - 1] = row.getAssessed();
            } else {
                cells[i][cells[i].length - 1] = String.valueOf(row.getTotal());
            }
        }

        // calculate column widths
        final int[] columnWidths = new int[headers.size()];
        for (int i = 0; i < cells.length; i++) {
            for (int j = 0; j < columnWidths.length; j++) {
                columnWidths[j] = Math.max(columnWidths[j], cells[i][j] == null ? 4 : cells[i][j].length());
            }
        }

        // build table
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            final String[] row = cells[i];
            for (int j = 0; j < row.length; j++) {
                sb.append(String.format("%" + columnWidths[j] + "s", row[j]));
                if (j < row.length - 1) {
                    sb.append(" │ ");
                }
            }
            sb.append("\n");

            if (i == 0) {
                for (int j = 0; j < columnWidths.length; j++) {
                    sb.append(String.join("", Collections.nCopies(columnWidths[j], "─")));
                    if (j < columnWidths.length - 1) {
                        sb.append("─┼─");
                    }
                }
                sb.append("\n");
            }
        }

        return sb.toString();
    }

    @Override
    public String getColumnWidth(int index) {
        if (index <= 0) return "1*";
        if (index == 1) return "12*"; // Severity
        if (index == getHeaders().size()) return "10*"; // Assessed
        int width = 88 / (getHeaders().size() - 2);
        return String.format("%d*", width);
    }

    @Override
    public String getHeaderAlignment(int index) {
        if (index <= 0) return "left";
        if (index == 1) return "center";
        if (index == getHeaders().size()) return "right";
        return "center";
    }

    @Override
    public String getAlignment(int index) {
        if (index <= 0) return "left";
        if (index == 1) return "center";
        if (index == getHeaders().size()) return "right";
        return "right";
    }

    public static class SeverityToStatusRow extends AbstractStatisticsOverviewTable.AbstractSeverityToStatusRow {
        private int assessedCount = 0;
        private String assessed = "undefined";

        public SeverityToStatusRow(CentralSecurityPolicyConfiguration securityPolicy, String severity) {
            super(severity);
            for (String requiredCategories : securityPolicy.getReport().getVulnerabilityStatusMapper().getStatusNames()) {
                this.statusCountMap.put(requiredCategories, 0);
            }
        }

        public int getAssessedCount() {
            return assessedCount;
        }

        public String getAssessed() {
            return this.assessed;
        }

        @Override
        public void updateCalculatedColumns(CentralSecurityPolicyConfiguration securityPolicy) {
            this.assessed = calculateAssessed(securityPolicy);
            this.assessedCount = getExactAssessedCount(securityPolicy);
            this.total = calculateTotal();
        }

        protected String calculateAssessed(CentralSecurityPolicyConfiguration securityPolicy) {
            int total = 0;
            for (String totalName : securityPolicy.getReport().getVulnerabilityStatusMapper().getStatusNames()) {
                total += this.statusCountMap.getOrDefault(totalName, 0);
            }

            final int assessed = getExactAssessedCount(securityPolicy);

            if (total == 0) {
                return "n/a";
            } else {
                final double ratio = ((double) assessed) / total;
                return String.format(Locale.GERMANY, "%.1f %%", ratio * 100);
            }
        }

        protected int getExactAssessedCount(CentralSecurityPolicyConfiguration securityPolicy) {
            int assessed = 0;
            for (String assessedName : securityPolicy.getReport().getVulnerabilityStatusMapper().getAssessedStatusNames()) {
                assessed += this.statusCountMap.getOrDefault(assessedName, 0);
            }
            return assessed;
        }

        @Override
        public List<String> getTableRowValues() {
            final List<String> values = new ArrayList<>();
            values.add(getCapitalizedSeverity());
            for (String status : keySet()) {
                values.add(String.valueOf(getCount(status)));
            }
            values.add(String.valueOf(getTotal()));
            values.add(getAssessed());
            return values;
        }
    }
}
