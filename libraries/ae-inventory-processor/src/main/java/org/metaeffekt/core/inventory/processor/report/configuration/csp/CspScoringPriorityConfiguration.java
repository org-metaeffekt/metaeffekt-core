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
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.VulnerabilityPriorityScoreConfiguration;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;

import java.util.List;

/**
 * Node <code>scoring.priority</code> of the {@link CentralSecurityPolicyConfiguration}, defining how the priority score of a vulnerability is calculated and categorized.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspScoringPriorityConfiguration extends ProcessConfiguration {

    /**
     * The contributors to the priority score (CVSS, EPSS, KEV, EOL, exploitability, vulnerability status, keywords, threat), each with its own weights and active flag.<br>
     * When security policies are merged, this parameter is always replaced as a whole.<p>
     * Default: see {@link VulnerabilityPriorityScoreConfiguration}
     */
    private VulnerabilityPriorityScoreConfiguration contributors = new VulnerabilityPriorityScoreConfiguration();

    /**
     * Used to convert a priority score (usually between 0.0 and 20.0, depending on <code>contributors</code>) into a priority label (e.g. none, elevated, due, escalate) for display in reports and dashboards.<br>
     * The syntax defines ranges using a format like <code>Label:color:min:max</code>, both bounds inclusive.
     * The category names can be used as entries in <code>filter.vulnerability.priorityScore</code>.<p>
     * Default: string value of {@link CvssSeverityRanges#PRIORITY_SCORE_SEVERITY_RANGES}
     */
    private String severityRanges = CvssSeverityRanges.PRIORITY_SCORE_SEVERITY_RANGES.toString();

    public CvssSeverityRanges getSeverityRanges() {
        return accessCachedProperty("severityRanges", severityRanges, CvssSeverityRanges::new);
    }

    public CspScoringPriorityConfiguration setSeverityRanges(CvssSeverityRanges severityRanges) {
        this.severityRanges = severityRanges.toString();
        return this;
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        if (this.contributors == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.priority.contributors", "Must not be null"));
        } else {
            misconfigurations.addAll(this.contributors.collectMisconfigurations());
        }

        if (this.severityRanges == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.priority.severityRanges", "Must not be null"));
        } else {
            try {
                this.getSeverityRanges();
            } catch (IllegalArgumentException e) {
                misconfigurations.add(new ProcessMisconfiguration("scoring.priority.severityRanges", "Invalid severity ranges syntax: " + this.severityRanges));
            }
        }
    }
}
