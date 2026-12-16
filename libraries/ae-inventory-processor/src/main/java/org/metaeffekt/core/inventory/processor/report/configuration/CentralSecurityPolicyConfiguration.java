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
package org.metaeffekt.core.inventory.processor.report.configuration;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.csp.*;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Configuration class implementing {@link ProcessConfiguration}.<br>
 * Encapsulates parameters defining the way how data is handled, modified, filtered and displayed throughout the
 * inventory enrichment and finally the Vulnerability Assessment Dashboard and Inventory Report.<br>
 * Any filtering properties only apply at the last steps of the pipelines.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@Slf4j
public class CentralSecurityPolicyConfiguration extends ProcessConfiguration {

    public final static String LATEST_VERSION = CspMigration.VERSION_2;

    public final static JsonSchemaValidationErrorsHandling JSON_SCHEMA_VALIDATION_ERRORS_DEFAULT = JsonSchemaValidationErrorsHandling.STRICT;

    /**
     * The structure version of this policy.<br>
     * In policy files, the version can be provided on the configuration itself or on a surrounding container.
     * Without either, the version is derived from the structure of the configuration.
     * Older versions are migrated to the latest structure when they are loaded.
     * Stored with the policy, so that a serialized policy can be recognized and migrated later.<p>
     * Format: must be {@link #LATEST_VERSION}.<br>
     * Default: {@link #LATEST_VERSION}
     *
     * @see CspMigration#migrate(JSONObject, String)
     */
    private String version = LATEST_VERSION;

    /**
     * How vulnerabilities are scored and how scores are mapped to severity categories.
     *
     * @see CspScoringConfiguration
     */
    private CspScoringConfiguration scoring = new CspScoringConfiguration();

    /**
     * How assessments are derived and reviewed.
     *
     * @see CspAssessmentConfiguration
     */
    private CspAssessmentConfiguration assessment = new CspAssessmentConfiguration();

    /**
     * Which content is queried from the data sources.
     *
     * @see CspEnrichmentConfiguration
     */
    private CspEnrichmentConfiguration enrichment = new CspEnrichmentConfiguration();

    /**
     * Which vulnerabilities and advisories are removed from an inventory.
     *
     * @see CspFilterConfiguration
     */
    private CspFilterConfiguration filter = new CspFilterConfiguration();

    /**
     * How content is presented in reports and dashboards.
     *
     * @see CspReportConfiguration
     */
    private CspReportConfiguration report = new CspReportConfiguration();

    /**
     * Configures how the process handles JSON Schema validation errors.<br>
     * If set to {@link JsonSchemaValidationErrorsHandling#LENIENT}, certain known validation errors will be logged only, and the process will continue instead of failing.<p>
     * This currently includes the following validation errors:
     * <ul>
     *     <li><code>ValidatorTypeCode.ADDITIONAL_PROPERTIES</code> - <code>additionalProperties</code> - <code>1001</code></li>
     * </ul>
     * Reasons for setting this to {@link JsonSchemaValidationErrorsHandling#LENIENT} could be:
     * <ul>
     *     <li>The JSON files are used by multiple versions of the processes, where older versions did not know certain properties.</li>
     *     <li>New versions of the input files removed or moved properties that the schema still expects.</li>
     * </ul>
     * Default: {@link JsonSchemaValidationErrorsHandling#STRICT} (from {@link CentralSecurityPolicyConfiguration#JSON_SCHEMA_VALIDATION_ERRORS_DEFAULT})
     */
    private JsonSchemaValidationErrorsHandling jsonSchemaValidationErrorsHandling = JSON_SCHEMA_VALIDATION_ERRORS_DEFAULT;

    public enum JsonSchemaValidationErrorsHandling {
        STRICT, LENIENT
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        misconfigurations.addAll(this.scoring.collectMisconfigurations());
        misconfigurations.addAll(this.assessment.collectMisconfigurations());
        misconfigurations.addAll(this.enrichment.collectMisconfigurations());
        misconfigurations.addAll(this.filter.collectMisconfigurations());
        misconfigurations.addAll(this.report.collectMisconfigurations());

        final CspFilterVulnerabilityConfiguration vulnerabilityFilter = this.filter.getVulnerability();
        validateRangeCriterion(this.scoring.getCvss()::getSeverityRanges, vulnerabilityFilter::getCvssScoreCriterion, misconfigurations);
        validateRangeCriterion(this.scoring.getPriority()::getSeverityRanges, vulnerabilityFilter::getPriorityScoreCriterion, misconfigurations);
        validateRangeCriterion(this.scoring.getEpss()::getSeverityRanges, vulnerabilityFilter::getEpssScoreCriterion, misconfigurations);

        if (!LATEST_VERSION.equals(this.version)) {
            misconfigurations.add(new ProcessMisconfiguration("version", "Must be [" + LATEST_VERSION + "], was [" + this.version + "]"));
        }

        if (this.jsonSchemaValidationErrorsHandling == null) {
            misconfigurations.add(new ProcessMisconfiguration("jsonSchemaValidationErrorsHandling", "Must not be null"));
        }
    }

    private static void validateRangeCriterion(Supplier<CvssSeverityRanges> ranges,
                                               Function<CvssSeverityRanges, FilterCriterion<Double>> criterion,
                                               List<ProcessMisconfiguration> misconfigurations) {
        final CvssSeverityRanges parsedRanges;
        try {
            parsedRanges = ranges.get();
        } catch (RuntimeException e) {
            return;
        }
        FilterCriterion.validate(() -> criterion.apply(parsedRanges), misconfigurations);
    }

    /**
     * Parses and validates a security policy configuration that is known to be in the structure of the latest version.<br>
     * Does not migrate older versions, use {@link CspLoader} to construct a policy from configuration data of any version.
     *
     * @param jsonObject the configuration in the structure of the latest version
     * @param origin     a readable description of where the configuration comes from, used in error messages
     * @return the parsed policy
     * @throws IOException if the configuration contains misconfigurations
     */
    public static CentralSecurityPolicyConfiguration fromJson(JSONObject jsonObject, String origin) throws IOException {
        final CentralSecurityPolicyConfiguration configuration = new CentralSecurityPolicyConfiguration();
        configuration.setProperties(new LinkedHashMap<>(jsonObject.toMap()));

        final List<ProcessMisconfiguration> misconfigurations = new ArrayList<>();
        configuration.collectMisconfigurations(misconfigurations);
        if (!misconfigurations.isEmpty()) {
            throw new IOException(
                    "Security policy configuration " + origin + " contains a misconfiguration" +
                            "\nWith content: " + jsonObject +
                            "\nWith misconfigurations: " + misconfigurations.stream().map(ProcessMisconfiguration::toString).collect(Collectors.joining("\n"))
            );
        }
        return configuration;
    }

    /**
     * Shared default instance returned wherever no more specific policy is available.
     * Must not be mutated, callers needing a modifiable policy should construct their own instance instead.
     */
    public final static CentralSecurityPolicyConfiguration DEFAULT = new CentralSecurityPolicyConfiguration();
}
