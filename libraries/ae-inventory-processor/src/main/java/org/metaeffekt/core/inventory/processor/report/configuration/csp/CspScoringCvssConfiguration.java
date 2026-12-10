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
import org.json.JSONObject;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfigurationProperty;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.configuration.converter.FieldConverter;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;
import org.metaeffekt.core.security.cvss.CvssSource.CvssIssuingEntityRole;
import org.metaeffekt.core.security.cvss.KnownCvssEntities;
import org.metaeffekt.core.security.cvss.processor.CvssSelectionResult.CvssScoreVersionSelectionPolicy;
import org.metaeffekt.core.security.cvss.processor.CvssSelector;
import org.metaeffekt.core.security.cvss.processor.CvssSelector.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Node <code>scoring.cvss</code> of the {@link CentralSecurityPolicyConfiguration}, defining which CVSS vectors are selected for a vulnerability and how their scores are categorized.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspScoringCvssConfiguration extends ProcessConfiguration {

    public final static CvssSelector CVSS_SELECTOR_INITIAL = new CvssSelector(Collections.singletonList(
            new CvssRule(MergingMethod.ALL,
                    // NIST NVD
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.NVD),
                    // ENISA EUVD
                    new SourceSelectorEntry(KnownCvssEntities.EUVD, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // MSRC
                    new SourceSelectorEntry(KnownCvssEntities.MSRC, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.MSRC),

                    // GHSA
                    new SourceSelectorEntry(KnownCvssEntities.GHSA, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.GHSA),

                    // OSV
                    new SourceSelectorEntry(KnownCvssEntities.OSV, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.GHSA),
                    new SourceSelectorEntry(KnownCvssEntities.OSV, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // CSAF
                    new SourceSelectorEntry(KnownCvssEntities.CSAF, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // other NVD
                    new SourceSelectorEntry(KnownCvssEntities.NVD, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    // CERT-SEI
                    new SourceSelectorEntry(KnownCvssEntities.CERT_SEI, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    // any other, but not assessment
                    new SourceSelectorEntry(
                            Arrays.asList(new SourceSelectorEntryEntry<>(KnownCvssEntities.ASSESSMENT, true)),
                            Arrays.asList(new SourceSelectorEntryEntry<>(SourceSelectorEntry.ANY_ROLE)),
                            Arrays.asList(new SourceSelectorEntryEntry<>(SourceSelectorEntry.ANY_ENTITY))
                    )
            )
    ));

    public final static CvssSelector CVSS_SELECTOR_CONTEXT = new CvssSelector(Arrays.asList(
            new CvssRule(MergingMethod.ALL,
                    // NIST NVD
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.NVD),
                    // ENISA EUVD
                    new SourceSelectorEntry(KnownCvssEntities.EUVD, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // MSRC
                    new SourceSelectorEntry(KnownCvssEntities.MSRC, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.MSRC),

                    // GHSA
                    new SourceSelectorEntry(KnownCvssEntities.GHSA, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),
                    new SourceSelectorEntry(KnownCvssEntities.NVD, CvssIssuingEntityRole.CNA, KnownCvssEntities.GHSA),

                    // OSV
                    new SourceSelectorEntry(KnownCvssEntities.OSV, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.GHSA),
                    new SourceSelectorEntry(KnownCvssEntities.OSV, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // CSAF
                    new SourceSelectorEntry(KnownCvssEntities.CSAF, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // other NVD
                    new SourceSelectorEntry(KnownCvssEntities.NVD, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // CERT-SEI
                    new SourceSelectorEntry(KnownCvssEntities.CERT_SEI, SourceSelectorEntry.ANY_ROLE, SourceSelectorEntry.ANY_ENTITY),

                    // any other, but not assessment
                    new SourceSelectorEntry(
                            Arrays.asList(new SourceSelectorEntryEntry<>(KnownCvssEntities.ASSESSMENT, true)),
                            Arrays.asList(new SourceSelectorEntryEntry<>(SourceSelectorEntry.ANY_ROLE)),
                            Arrays.asList(new SourceSelectorEntryEntry<>(SourceSelectorEntry.ANY_ENTITY))
                    )
            ),
            // assessment
            new CvssRule(MergingMethod.ALL,
                    Collections.singletonList(new SelectorStatsCollector("assessment", CvssSelector.StatsCollectorProvider.PRESENCE, CvssSelector.StatsCollectorSetType.ADD)),
                    Collections.emptyList(),
                    new SourceSelectorEntry(KnownCvssEntities.ASSESSMENT, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.ASSESSMENT_ALL)),
            new CvssRule(MergingMethod.LOWER,
                    Collections.singletonList(new SelectorStatsCollector("assessment", CvssSelector.StatsCollectorProvider.PRESENCE, CvssSelector.StatsCollectorSetType.ADD)),
                    Collections.emptyList(),
                    new SourceSelectorEntry(KnownCvssEntities.ASSESSMENT, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.ASSESSMENT_LOWER)),
            new CvssRule(MergingMethod.HIGHER,
                    Collections.singletonList(new SelectorStatsCollector("assessment", CvssSelector.StatsCollectorProvider.PRESENCE, CvssSelector.StatsCollectorSetType.ADD)),
                    Collections.emptyList(),
                    new SourceSelectorEntry(KnownCvssEntities.ASSESSMENT, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.ASSESSMENT_HIGHER)),
            new CvssRule(MergingMethod.LOWER_METRIC,
                    Collections.singletonList(new SelectorStatsCollector("assessment", CvssSelector.StatsCollectorProvider.PRESENCE, CvssSelector.StatsCollectorSetType.ADD)),
                    Collections.emptyList(),
                    new SourceSelectorEntry(KnownCvssEntities.ASSESSMENT, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.ASSESSMENT_LOWER_METRIC)),
            new CvssRule(MergingMethod.HIGHER_METRIC,
                    Collections.singletonList(new SelectorStatsCollector("assessment", CvssSelector.StatsCollectorProvider.PRESENCE, CvssSelector.StatsCollectorSetType.ADD)),
                    Collections.emptyList(),
                    new SourceSelectorEntry(KnownCvssEntities.ASSESSMENT, SourceSelectorEntry.ANY_ROLE, KnownCvssEntities.ASSESSMENT_HIGHER_METRIC))
    ), Collections.singletonList(
            new SelectorStatsEvaluator("assessment", CvssSelector.StatsEvaluatorOperation.EQUAL, CvssSelector.EvaluatorAction.RETURN_NULL, 0)
    ), Collections.singletonList(
            new SelectorVectorEvaluator(CvssSelector.VectorEvaluatorOperation.IS_BASE_FULLY_DEFINED, true, CvssSelector.EvaluatorAction.RETURN_NULL)
    ));

    /**
     * Specifies rules that are applied step by step to overlay several selected vectors from different sources to calculate a resulting vector.
     * This selector provides the &ldquo;provided&rdquo; or &ldquo;initial&rdquo; vectors.<br>
     * By default, this excludes user assessment vectors, only selecting provided vectors from external data sources, starting with the NVD and working its way through several other providers.<br>
     * CVSS selectors are applied per CVSS version, meaning there will be multiple selected vectors (one per version).
     * See <code>versionSelectionPolicy</code> to change which vector version is then selected for display and calculations (severity, status, &hellip;).<p>
     * Default: JSON object value of {@link #CVSS_SELECTOR_INITIAL}
     */
    @ProcessConfigurationProperty(converter = CvssSelectorConverter.class)
    private String initialSelector = CVSS_SELECTOR_INITIAL.toJson().toString();

    /**
     * See <code>initialSelector</code> for more information.<br>
     * This selector provides the &ldquo;context&rdquo; vectors, including assessments.<br>
     * By default, it includes user-defined assessments that modify or override base vector metrics from external data sources.<p>
     * Default: JSON object value of {@link #CVSS_SELECTOR_CONTEXT}
     */
    @ProcessConfigurationProperty(converter = CvssSelectorConverter.class)
    private String contextSelector = CVSS_SELECTOR_CONTEXT.toJson().toString();

    /**
     * A list of {@link CvssScoreVersionSelectionPolicy} entries used to pick the final vector for display and calculation.<br>
     * The available options are: <code>HIGHEST</code>, <code>LOWEST</code>, <code>LATEST</code>, <code>OLDEST</code>, <code>V2</code>, <code>V3</code>, <code>V4</code>.<br>
     * This selection is applied to the results of both <code>initialSelector</code> and <code>contextSelector</code>, for each the first entry that finds a matching result is used.<br>
     * <b>Note:</b> The version-specific entries (<code>V2</code>, <code>V3</code>, <code>V4</code>) are the only ones that can return no result even if other vectors are available.
     * Therefore, if you use a version-specific entry, end the list with a fallback such as <code>LATEST</code> to ensure a score is always selected.<p>
     * Default: <code>[LATEST]</code>
     */
    private List<CvssScoreVersionSelectionPolicy> versionSelectionPolicy = Collections.singletonList(CvssScoreVersionSelectionPolicy.LATEST);

    /**
     * Used to convert a CVSS score into a severity category (e.g. None, Low, Medium, High, Critical) for display in reports and dashboards.<br>
     * The syntax defines ranges using a format like <code>Label:color:min:max</code>, both bounds inclusive.
     * The category names can be used as entries in <code>filter.vulnerability.cvssScore</code>.<p>
     * Default: string value of {@link CvssSeverityRanges#CVSS_3_SEVERITY_RANGES}
     */
    private String severityRanges = CvssSeverityRanges.CVSS_3_SEVERITY_RANGES.toString();

    public CvssSelector getInitialSelector() {
        return accessCachedProperty("initialSelector", initialSelector, CvssSelector::fromJson);
    }

    public CspScoringCvssConfiguration setInitialSelector(CvssSelector initialSelector) {
        this.initialSelector = initialSelector.toJson().toString();
        return this;
    }

    public CvssSelector getContextSelector() {
        return accessCachedProperty("contextSelector", contextSelector, CvssSelector::fromJson);
    }

    public CspScoringCvssConfiguration setContextSelector(CvssSelector contextSelector) {
        this.contextSelector = contextSelector.toJson().toString();
        return this;
    }

    public CvssSeverityRanges getSeverityRanges() {
        return accessCachedProperty("severityRanges", severityRanges, CvssSeverityRanges::new);
    }

    public CspScoringCvssConfiguration setSeverityRanges(CvssSeverityRanges severityRanges) {
        this.severityRanges = severityRanges.toString();
        return this;
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        if (this.initialSelector == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.initialSelector", "Must not be null"));
        } else {
            try {
                this.getInitialSelector();
            } catch (IllegalArgumentException e) {
                misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.initialSelector", "Invalid selector syntax: " + this.initialSelector));
            }
        }

        if (this.contextSelector == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.contextSelector", "Must not be null"));
        } else {
            try {
                this.getContextSelector();
            } catch (IllegalArgumentException e) {
                misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.contextSelector", "Invalid selector syntax: " + this.contextSelector));
            }
        }

        if (this.versionSelectionPolicy == null || this.versionSelectionPolicy.isEmpty()) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.versionSelectionPolicy", "Must not be null or empty"));
        }

        if (this.severityRanges == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.severityRanges", "Must not be null"));
        } else {
            try {
                this.getSeverityRanges();
            } catch (IllegalArgumentException e) {
                misconfigurations.add(new ProcessMisconfiguration("scoring.cvss.severityRanges", "Invalid severity ranges syntax: " + this.severityRanges));
            }
        }
    }

    private static class CvssSelectorConverter implements FieldConverter<String, Map<?, ?>> {
        @Override
        public Map<?, ?> serialize(String external) {
            return new JSONObject(external).toMap();
        }

        @Override
        public String deserialize(Map<?, ?> internal) {
            return new JSONObject(internal).toString();
        }
    }
}
