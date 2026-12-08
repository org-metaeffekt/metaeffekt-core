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
 * Node <code>scoring</code> of the {@link CentralSecurityPolicyConfiguration}, defining how vulnerabilities are scored and how scores are mapped to severity categories.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspScoringConfiguration extends ProcessConfiguration {

    /**
     * CVSS vector selection and severity categories.
     *
     * @see CspScoringCvssConfiguration
     */
    private CspScoringCvssConfiguration cvss = new CspScoringCvssConfiguration();

    /**
     * EPSS severity categories.
     *
     * @see CspScoringEpssConfiguration
     */
    private CspScoringEpssConfiguration epss = new CspScoringEpssConfiguration();

    /**
     * Priority score calculation and severity categories.
     *
     * @see CspScoringPriorityConfiguration
     */
    private CspScoringPriorityConfiguration priority = new CspScoringPriorityConfiguration();

    /**
     * Exploitability label rules and severity categories.
     *
     * @see CspScoringExploitabilityConfiguration
     */
    private CspScoringExploitabilityConfiguration exploitability = new CspScoringExploitabilityConfiguration();

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        misconfigurations.addAll(this.cvss.collectMisconfigurations());
        misconfigurations.addAll(this.epss.collectMisconfigurations());
        misconfigurations.addAll(this.priority.collectMisconfigurations());
        misconfigurations.addAll(this.exploitability.collectMisconfigurations());
    }
}
