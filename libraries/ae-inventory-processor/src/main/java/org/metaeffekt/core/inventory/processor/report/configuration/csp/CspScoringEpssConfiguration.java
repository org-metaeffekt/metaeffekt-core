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

import lombok.experimental.Accessors;
import org.metaeffekt.core.inventory.processor.configuration.ProcessConfiguration;
import org.metaeffekt.core.inventory.processor.configuration.ProcessMisconfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.security.cvss.CvssSeverityRanges;

import java.util.List;

/**
 * Node <code>scoring.epss</code> of the {@link CentralSecurityPolicyConfiguration}, defining how EPSS probabilities are categorized.
 */
@Accessors(chain = true)
public class CspScoringEpssConfiguration extends ProcessConfiguration {

    /**
     * Used to convert an EPSS probability (0.0 to 1.0) into a severity category for display in reports.<br>
     * The syntax defines ranges using a format like <code>Label:color:min:max</code>, both bounds inclusive.
     * The category names can be used as entries in <code>filter.vulnerability.epssScore</code>.<p>
     * Default: string value of {@link CvssSeverityRanges#EPSS_SCORE_SEVERITY_RANGES}
     */
    private String severityRanges = CvssSeverityRanges.EPSS_SCORE_SEVERITY_RANGES.toString();

    public CvssSeverityRanges getSeverityRanges() {
        return accessCachedProperty("severityRanges", severityRanges, CvssSeverityRanges::new);
    }

    public CspScoringEpssConfiguration setSeverityRanges(CvssSeverityRanges severityRanges) {
        this.severityRanges = severityRanges.toString();
        return this;
    }

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        if (this.severityRanges == null) {
            misconfigurations.add(new ProcessMisconfiguration("scoring.epss.severityRanges", "Must not be null"));
        } else {
            try {
                this.getSeverityRanges();
            } catch (IllegalArgumentException e) {
                misconfigurations.add(new ProcessMisconfiguration("scoring.epss.severityRanges", "Invalid severity ranges syntax: " + this.severityRanges));
            }
        }
    }
}
