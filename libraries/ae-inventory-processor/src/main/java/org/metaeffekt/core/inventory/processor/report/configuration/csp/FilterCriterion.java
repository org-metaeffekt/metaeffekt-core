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
package org.metaeffekt.core.inventory.processor.report.configuration.csp;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.json.JSONArray;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.model.Constants;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Getter
@RequiredArgsConstructor
public class FilterCriterion<T> {

    public final static String WILDCARD = Constants.ASTERISK;
    public final static String INACTIVE = new JSONArray().toString();

    private final List<Entry<T>> entries;

    public FilterCriterion() {
        this.entries = List.of();
    }

    @SafeVarargs
    public static <T> FilterCriterion<T> of(Entry<T>... entries) {
        return new FilterCriterion<>(List.of(entries));
    }

    public boolean isActive() {
        return !entries.isEmpty();
    }

    public boolean matches(T value) {
        if (!this.isActive()) return true;
        if (value == null) return false;
        return entries.stream().anyMatch(entry -> entry.matches(value));
    }

    public boolean matchesAny(Collection<T> values) {
        if (!this.isActive()) return true;
        if (values == null) return false;
        return values.stream().filter(Objects::nonNull).anyMatch(value -> entries.stream().anyMatch(entry -> entry.matches(value)));
    }

    // SECTION: Entry definitions

    public interface Entry<T> {
        boolean matches(T value);
    }

    public static class Wildcard<T> implements Entry<T> {
        @Override
        public boolean matches(T value) {
            return value != null;
        }
    }

    @Getter
    @RequiredArgsConstructor
    public static class Literal implements Entry<String> {
        private final String value;

        @Override
        public boolean matches(String value) {
            return this.value.equalsIgnoreCase(value);
        }

        public static FilterCriterion<String> parse(String field, String rawJson, List<ProcessMisconfiguration> errors) {
            return FilterCriterion.parse(field, rawJson, element -> {
                if (element instanceof String string) {
                    return new Literal(string);
                }
                throw new IllegalArgumentException("Expected a string or \"" + WILDCARD + "\"");
            }, errors);
        }
    }

    @Getter
    @RequiredArgsConstructor
    public static class Range implements Entry<Double> {
        private final Double min;
        private final Double max;

        @Override
        public boolean matches(Double value) {
            if (value == null) return false;
            if (min != null && value < min) return false;
            if (max != null && value > max) return false;
            return true;
        }

        public static FilterCriterion<Double> parse(String field, String rawJson, CvssSeverityRanges ranges, List<ProcessMisconfiguration> errors) {
            return FilterCriterion.parse(field, rawJson, element -> {
                if (element instanceof String string) {
                    final CvssSeverityRanges.SeverityRange range = ranges.getRangeByNameInsensitive(string);
                    if (range == CvssSeverityRanges.UNDEFINED_SEVERITY_RANGE) {
                        throw new IllegalArgumentException("Unknown severity category, must be one of [" + ranges.getRangeNames() + "]");
                    }
                    return new Range(range.getFloor(), range.getCeil());
                }

                if (element instanceof JSONObject json) {
                    for (String key : json.keySet()) {
                        if (!"min".equals(key) && !"max".equals(key)) {
                            throw new IllegalArgumentException("Unknown key [" + key + "], expected [min] and/or [max]");
                        }
                    }
                    if (json.isEmpty()) {
                        throw new IllegalArgumentException("Range must define [min] and/or [max]");
                    }

                    final Double min = json.has("min") ? json.getDouble("min") : null;
                    final Double max = json.has("max") ? json.getDouble("max") : null;
                    if (min != null && max != null && min > max) {
                        throw new IllegalArgumentException("[min] must not be greater than [max]");
                    }

                    return new Range(min, max);
                }

                throw new IllegalArgumentException("Expected \"" + WILDCARD + "\", a severity category or a {\"min\", \"max\"} range");
            }, errors);
        }
    }

    // SECTION: Utilities

    /**
     * Intended calling structure:
     * <code>FilterCriterion.requireNoErrors(errors -> FilterCriterion.Literal.parse("prop", raw, errors))</code>
     *
     * @param parser The function to turn the raw input into a parsed {@link FilterCriterion} instance. Provides an error list to pass to the concrete parsing method.
     * @param <T>    The generic type contained in the {@link FilterCriterion}
     * @return A parsed {@link FilterCriterion}
     */
    public static <T> FilterCriterion<T> requireNoErrors(Function<List<ProcessMisconfiguration>, FilterCriterion<T>> parser) {
        final List<ProcessMisconfiguration> errors = new ArrayList<>();
        final FilterCriterion<T> criterion = parser.apply(errors);
        if (!errors.isEmpty()) {
            throw new InvalidCriterionException(errors);
        }
        return criterion;
    }

    public static void validate(Supplier<?> getter, List<ProcessMisconfiguration> misconfigurations) {
        try {
            getter.get();
        } catch (IllegalArgumentException e) {
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof InvalidCriterionException invalid) {
                    misconfigurations.addAll(invalid.getMisconfigurations());
                    return;
                }
            }
            throw e;
        }
    }

    @Getter
    public static class InvalidCriterionException extends IllegalArgumentException {
        private final List<ProcessMisconfiguration> misconfigurations;

        public InvalidCriterionException(List<ProcessMisconfiguration> misconfigurations) {
            super(misconfigurations.stream().map(ProcessMisconfiguration::toString).collect(Collectors.joining(", ")));
            this.misconfigurations = misconfigurations;
        }
    }

    public static <T> FilterCriterion<T> parse(String field, String rawJson, Function<Object, Entry<T>> entryParser, List<ProcessMisconfiguration> errors) {
        if (rawJson == null) {
            errors.add(new ProcessMisconfiguration(field, "Must not be null, use " + INACTIVE + " to disable the filter"));
            return new FilterCriterion<>();
        }

        final JSONArray array;
        try {
            array = new JSONArray(rawJson);
        } catch (Exception e) {
            errors.add(new ProcessMisconfiguration(field, "Must be a JSON array: " + rawJson));
            return new FilterCriterion<>();
        }

        final List<Entry<T>> entries = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            final Object element = array.get(i);

            if (WILDCARD.equals(element)) {
                entries.add(new Wildcard<>());
                continue;
            }

            try {
                entries.add(entryParser.apply(element));
            } catch (Exception e) {
                errors.add(new ProcessMisconfiguration(field, "Invalid entry [" + element + "]: " + e.getMessage()));
            }
        }

        return new FilterCriterion<>(Collections.unmodifiableList(entries));
    }
}
