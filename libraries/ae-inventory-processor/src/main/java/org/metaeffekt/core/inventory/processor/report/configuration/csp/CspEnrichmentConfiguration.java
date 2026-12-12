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
 * Node <code>enrichment</code> of the {@link CentralSecurityPolicyConfiguration}, deciding which content is queried from the data sources.<br>
 * Unlike the <code>filter</code> node, these parameters select what is added to an inventory, they do not remove anything from it.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspEnrichmentConfiguration extends ProcessConfiguration {

    /**
     * Selection of the advisories that are queried.
     *
     * @see CspEnrichmentAdvisoryConfiguration
     */
    private CspEnrichmentAdvisoryConfiguration advisory = new CspEnrichmentAdvisoryConfiguration();

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        misconfigurations.addAll(this.advisory.collectMisconfigurations());
    }
}
