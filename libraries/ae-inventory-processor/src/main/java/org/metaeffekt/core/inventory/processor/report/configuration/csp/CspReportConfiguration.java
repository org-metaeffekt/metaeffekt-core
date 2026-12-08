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
import org.json.JSONArray;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfigurationProperty;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.configuration.converter.JsonArrayConverter;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration.VulnerabilityStatusMapper;

import java.util.List;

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
    private String vulnerabilityStatusMapper = CentralSecurityPolicyConfiguration.VULNERABILITY_STATUS_DISPLAY_MAPPER_DEFAULT.getName();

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
        return accessCachedProperty("vulnerabilityStatusMapper", vulnerabilityStatusMapper, CentralSecurityPolicyConfiguration::getStatusMapperByName);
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
}
