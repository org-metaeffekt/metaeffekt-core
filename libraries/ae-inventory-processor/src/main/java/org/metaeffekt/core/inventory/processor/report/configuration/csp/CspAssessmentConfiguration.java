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

import java.util.List;

/**
 * Node <code>assessment</code> of the {@link CentralSecurityPolicyConfiguration}, defining how assessments are derived and reviewed.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspAssessmentConfiguration extends ProcessConfiguration {

    /**
     * Sets the threshold below which a vulnerability is considered insignificant.<br>
     * If a vulnerability has no manually assigned status, and its effective CVSS score is lower than this value, it is assigned the status <code>insignificant</code>, otherwise <code>in review</code>.
     * A value of <code>-1.0</code> considers every vulnerability without a manually assigned status insignificant.<p>
     * Format: a number between <code>0.0</code> and <code>10.0</code>, or <code>-1.0</code>.<br>
     * Default: <code>7.0</code>
     */
    private double insignificantThreshold = 7.0;

    /**
     * Specifies a time period after which a vulnerability assessment is considered outdated and requires a re-review.<br>
     * If not set, no re-review based on time is triggered.<p>
     * Format: a duration such as <code>3 months, 5 hours</code>.<br>
     * Default: not set
     */
    private String reviewPeriod;

    /**
     * Assessment dashboard exclusive parameter.<br>
     * Specifies a pattern to identify whether assessments have been created for the current context or for a foreign one (e.g. project or asset scope).
     * The string constructed from this pattern is written into <code>CreationContext.sourceAssessmentContext</code> of assessments and assessment events created in a dashboard.
     * Loaded assessments are compared against the local string.<p>
     * Format: a string exposing variables using the <code>$[varname]</code> sequence, following the same rules as some properties of the dashboard API configuration.<p>
     * Example: <code>$[asset.current.Asset Id]/$[asset.current.Version]</code><br>
     * Default: not set
     */
    private String sourceContextPattern;

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        if ((this.insignificantThreshold < 0.0 && this.insignificantThreshold != -1.0) || this.insignificantThreshold > 10.0) {
            misconfigurations.add(new ProcessMisconfiguration("assessment.insignificantThreshold", "Must be between 0.0 and 10.0 or be -1.0"));
        }
    }
}
