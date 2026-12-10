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
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfigurationProperty;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.configuration.converter.JsonArrayConverter;
import org.metaeffekt.core.inventory.processor.model.VulnerabilityMetaData;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Node <code>report</code> of the {@link CentralSecurityPolicyConfiguration}, defining how content is presented in reports and dashboards.<br>
 * These parameters never remove content, see <code>filter</code> for that.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspReportConfiguration extends ProcessConfiguration {

    /**
     * The mapper used to display vulnerability statuses.<br>
     * The mapper is only used in selected places, elsewhere the <code>unmodified</code> mapper is used, which only displays unreviewed vulnerabilities without status as <code>in review</code>.<p>
     * Entries: <code>default</code> (uses <code>unmodified</code>), <code>unmodified</code>, <code>abstracted</code>, <code>review state</code> (groups applicable and not applicable into <code>reviewed</code>).
     * See {@link VulnerabilityStatusMapper} for the mapping of each.<br>
     * Default: <code>default</code>
     */
    private String vulnerabilityStatusMapper = VULNERABILITY_STATUS_DISPLAY_MAPPER_DEFAULT.getName();

    /**
     * Orders the providers of equivalent vulnerability representations, such as a CVE from the NVD, an entry from the EUVD, or a custom vulnerability, by preference.<br>
     * The first entry a representation matches is its priority, the earliest match across all representations of a vulnerability is preferred for display.
     * A representation that matches no entry has the lowest priority.
     * <code>ContentRef</code> entries are matched against the identifier carried by the data.<p>
     * Entries: <code>ContentRef</code> instances, in order of preference.<p>
     * Example: <code>[{"src": "NVD", "impl": "CVE", "st": "vu"}, {"src": "EUVD", "impl": "EUVD", "st": "vu"}]</code><br>
     * Default: the NVD, then the EUVD, as in the example
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String vulnerabilityRepresentationProviderPriority = new JSONArray()
            .put(new JSONObject().put("src", "NVD").put("impl", "CVE").put("st", "vu"))
            .put(new JSONObject().put("src", "EUVD").put("impl", "EUVD").put("st", "vu"))
            .toString();

    /**
     * Generates an additional overview table in the vulnerability reports for every listed advisory provider, only evaluating the vulnerabilities that reference that provider through an advisory or directly.<br>
     * The entries are resolved through the registered advisory providers, since a table needs their display information.
     * Entries that do not resolve to a registered provider are skipped.
     * <code>[]</code> generates no additional table.<p>
     * Entries: <code>ContentRef</code> instances.<p>
     * Example: <code>[{"src": "CERT_FR", "impl": "*", "st": "sa"}, {"src": "RHSA", "impl": "CSAF", "st": "sa"}]</code><br>
     * Default: <code>[]</code>
     */
    @ProcessConfigurationProperty(converter = JsonArrayConverter.class)
    private String overviewTablesForAdvisories = FilterCriterion.INACTIVE;

    public VulnerabilityStatusMapper getVulnerabilityStatusMapper() {
        return accessCachedProperty("vulnerabilityStatusMapper", vulnerabilityStatusMapper, CspReportConfiguration::getStatusMapperByName);
    }

    public CspReportConfiguration setVulnerabilityStatusMapper(VulnerabilityStatusMapper vulnerabilityStatusMapper) {
        this.vulnerabilityStatusMapper = vulnerabilityStatusMapper.getName();
        return this;
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        try {
            this.getVulnerabilityStatusMapper();
        } catch (IllegalArgumentException e) {
            misconfigurations.add(new ProcessMisconfiguration("report.vulnerabilityStatusMapper", "Unknown status mapper: " + this.vulnerabilityStatusMapper));
        }

        validateObjectArray("report.vulnerabilityRepresentationProviderPriority", this.vulnerabilityRepresentationProviderPriority, misconfigurations);
        validateObjectArray("report.overviewTablesForAdvisories", this.overviewTablesForAdvisories, misconfigurations);
    }

    private static void validateObjectArray(String field, String rawJson, List<ProcessMisconfiguration> misconfigurations) {
        if (rawJson == null) {
            misconfigurations.add(new ProcessMisconfiguration(field, "Must not be null"));
            return;
        }

        final JSONArray array;
        try {
            array = new JSONArray(rawJson);
        } catch (Exception e) {
            misconfigurations.add(new ProcessMisconfiguration(field, "Must be a JSON array: " + rawJson));
            return;
        }

        for (int i = 0; i < array.length(); i++) {
            if (array.optJSONObject(i) == null) {
                misconfigurations.add(new ProcessMisconfiguration(field, "Entry must be a JSON object: " + array.get(i)));
            }
        }
    }

    /**
     * Defines a java mapper {@link Function} and a string that represents the mapper function as a JavaScript
     * function.<br>
     * As of writing this entry, there are three distinct supported official mappers used for different purposes in the
     * reporting stage. Even if configured differently in the {@link CentralSecurityPolicyConfiguration}, some display
     * elements will still force a certain display mapper for consistency.
     * <table>
     *     <caption>Mapper overview</caption>
     *     <tr>
     *         <th>Initial Status</th>
     *         <th>unmodified / default</th>
     *         <th>abstracted</th>
     *         <th>review state</th>
     *     </tr>
     *     <tr>
     *         <td>null / empty</td>
     *         <td><code>in review</code></td>
     *         <td><code>potentially affected</code></td>
     *         <td><code>in review</code></td>
     *     </tr>
     *     <tr>
     *         <td>in review</td>
     *         <td><code>in review</code></td>
     *         <td><code>potentially affected</code></td>
     *         <td><code>in review</code></td>
     *     </tr>
     *     <tr>
     *         <td>applicable</td>
     *         <td><code>applicable</code></td>
     *         <td><code>affected</code></td>
     *         <td><code>reviewed</code></td>
     *     </tr>
     *     <tr>
     *         <td>not applicable</td>
     *         <td><code>not applicable</code></td>
     *         <td><code>not affected</code></td>
     *         <td><code>reviewed</code></td>
     *     </tr>
     *     <tr>
     *         <td>insignificant</td>
     *         <td><code>insignificant</code></td>
     *         <td><code>potentially affected</code></td>
     *         <td><code>insignificant</code></td>
     *     </tr>
     *     <tr>
     *         <td>void</td>
     *         <td><code>void</code></td>
     *         <td><code>not affected</code></td>
     *         <td><code>void</code></td>
     *     </tr>
     *     <tr>
     *         <td>other</td>
     *         <td><code>other</code></td>
     *         <td><code>other</code></td>
     *         <td><code>other</code></td>
     *     </tr>
     *     <tr>
     *         <td>Usage</td>
     *         <td>
     *             The VAD uses this mapper at almost all places and is not configurable otherwise.<br>
     *             Is the default mapper for the status chapters in the Report and the Report overview table.
     *         </td>
     *         <td>
     *             Is intended to be used in the Report, but never used as default, except for the summary report title page summary.
     *         </td>
     *         <td>
     *             Is currently only used for the overview chart in the VAD.
     *         </td>
     *     </tr>
     * </table>
     */
    public static class VulnerabilityStatusMapper {
        private final String name;
        private final Function<String, String> mapper;
        private final List<String> statusNames;
        private final List<String> assessedStatusNames;
        private final String jsMappingFunction;

        public VulnerabilityStatusMapper(String name, List<String> statusNames, List<String> assessedStatusNames, Function<String, String> mapper, String jsMappingFunction) {
            this.name = name;
            this.mapper = mapper;
            this.statusNames = statusNames;
            this.assessedStatusNames = assessedStatusNames;
            this.jsMappingFunction = jsMappingFunction;
        }

        public String getName() {
            return name;
        }

        public Function<String, String> getMapper() {
            return mapper;
        }

        public List<String> getStatusNames() {
            return statusNames;
        }

        public List<String> getAssessedStatusNames() {
            return assessedStatusNames;
        }

        public String getJsMappingFunction(String name) {
            return "function " + name + "(status) { " + jsMappingFunction + " }";
        }

        public VulnerabilityStatusMapper withName(String name) {
            return new VulnerabilityStatusMapper(name, statusNames, assessedStatusNames, mapper, jsMappingFunction);
        }
    }

    public final static VulnerabilityStatusMapper VULNERABILITY_STATUS_DISPLAY_MAPPER_UNMODIFIED = new VulnerabilityStatusMapper(
            "unmodified",
            Arrays.asList(VulnerabilityMetaData.STATUS_VALUE_APPLICABLE, VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW,
                    VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE, VulnerabilityMetaData.STATUS_VALUE_INSIGNIFICANT,
                    VulnerabilityMetaData.STATUS_VALUE_VOID),
            Arrays.asList(VulnerabilityMetaData.STATUS_VALUE_APPLICABLE, VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE,
                    VulnerabilityMetaData.STATUS_VALUE_VOID),
            name -> {
                if (StringUtils.isEmpty(name)) {
                    return VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW;
                }

                if (VulnerabilityMetaData.STATUS_VALUE_APPLICABLE.equalsIgnoreCase(name)) {
                    return VulnerabilityMetaData.STATUS_VALUE_APPLICABLE;
                }

                // FIXME: when would the status be "Potential Vulnerability"?
                if ("potential vulnerability".equalsIgnoreCase(name)) {
                    return VulnerabilityMetaData.STATUS_VALUE_APPLICABLE;
                }

                return name;
            },
            "if (status === null || status === '') { " +
                    "return '" + VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW + "'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_APPLICABLE + "') { " +
                    "return '" + VulnerabilityMetaData.STATUS_VALUE_APPLICABLE + "'; " +
                    "} else if (status === 'potential vulnerability') { " +
                    "return '" + VulnerabilityMetaData.STATUS_VALUE_APPLICABLE + "'; " +
                    "} else { " +
                    "return status; " +
                    "}");

    public final static VulnerabilityStatusMapper VULNERABILITY_STATUS_DISPLAY_MAPPER_DEFAULT = VULNERABILITY_STATUS_DISPLAY_MAPPER_UNMODIFIED.withName("default");

    public final static VulnerabilityStatusMapper VULNERABILITY_STATUS_DISPLAY_MAPPER_ABSTRACTED = new VulnerabilityStatusMapper(
            "abstracted",
            Arrays.asList("affected", "potentially affected", "not affected"),
            Arrays.asList("affected", "not affected"),
            name -> {
                if (StringUtils.isEmpty(name)) { // in review (implicit)
                    return "potentially affected";
                }

                switch (name) {
                    case VulnerabilityMetaData.STATUS_VALUE_APPLICABLE:
                        return "affected";

                    case VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE:
                    case VulnerabilityMetaData.STATUS_VALUE_VOID:
                        return "not affected";

                    case VulnerabilityMetaData.STATUS_VALUE_INSIGNIFICANT:
                    case VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW:
                        return "potentially affected";

                    default:
                        return name;
                }
            },
            "if (status === null || status === '') { " +
                    "return 'potentially affected'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_APPLICABLE + "') { " +
                    "return 'affected'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE + "') { " +
                    "return 'not affected'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_VOID + "') { " +
                    "return 'not affected'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_INSIGNIFICANT + "') { " +
                    "return 'potentially affected'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW + "') { " +
                    "return 'potentially affected'; " +
                    "} else { " +
                    "return status; " +
                    "}");

    public final static VulnerabilityStatusMapper VULNERABILITY_STATUS_DISPLAY_MAPPER_REVIEW_STATE = new VulnerabilityStatusMapper(
            "review state",
            Arrays.asList("reviewed", VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW, VulnerabilityMetaData.STATUS_VALUE_INSIGNIFICANT, VulnerabilityMetaData.STATUS_VALUE_VOID),
            Arrays.asList("reviewed", VulnerabilityMetaData.STATUS_VALUE_VOID),
            name -> {
                final String baseMappedName = VULNERABILITY_STATUS_DISPLAY_MAPPER_UNMODIFIED.getMapper().apply(name);

                switch (baseMappedName) {
                    case VulnerabilityMetaData.STATUS_VALUE_APPLICABLE:
                    case VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE:
                        return "reviewed";
                    default:
                        return baseMappedName;
                }
            },
            VULNERABILITY_STATUS_DISPLAY_MAPPER_UNMODIFIED.getJsMappingFunction("internalUnmodifiedMapper") +
                    "status = internalUnmodifiedMapper(status);" +
                    "if (status === null || status === '') { " +
                    "return '" + VulnerabilityMetaData.STATUS_VALUE_IN_REVIEW + "'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_APPLICABLE + "') { " +
                    "return 'reviewed'; " +
                    "} else if (status === '" + VulnerabilityMetaData.STATUS_VALUE_NOTAPPLICABLE + "') { " +
                    "return 'reviewed'; " +
                    "} else { " +
                    "return status; " +
                    "}");

    private final static List<VulnerabilityStatusMapper> REGISTERED_VULNERABILITY_STATUS_DISPLAY_MAPPERS = Arrays.asList(
            VULNERABILITY_STATUS_DISPLAY_MAPPER_UNMODIFIED,
            VULNERABILITY_STATUS_DISPLAY_MAPPER_DEFAULT,
            VULNERABILITY_STATUS_DISPLAY_MAPPER_ABSTRACTED,
            VULNERABILITY_STATUS_DISPLAY_MAPPER_REVIEW_STATE
    );

    public static List<VulnerabilityStatusMapper> getRegisteredVulnerabilityStatusDisplayMappers() {
        return Collections.unmodifiableList(REGISTERED_VULNERABILITY_STATUS_DISPLAY_MAPPERS);
    }

    public static VulnerabilityStatusMapper getStatusMapperByName(String name) {
        return REGISTERED_VULNERABILITY_STATUS_DISPLAY_MAPPERS.stream()
                .filter(m -> m.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown status mapper: " + name));
    }
}
