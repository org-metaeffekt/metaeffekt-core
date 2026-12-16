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
import org.metaeffekt.core.inventory.processor.report.configuration.CspLoader;

import java.util.List;

/**
 * Configured in the <code>filter</code> of the {@link CentralSecurityPolicyConfiguration}, deciding which vulnerabilities and advisories are to be removed from an inventory.
 * <p>
 * Every parameter below this node is a criterion that checks one kind of data of an element, for example the CVSS score of a vulnerability or the type of an advisory.
 * Entries within a criterion are combined with OR, criteria are combined with AND.
 * An element is kept only if it passes every active criterion.
 * Configuring multiple criteria in nodes like the <code>vulnerability.advisory</code> may match different referenced advisories that only partially fulfill the criteria, as long as every criteria has one matching entry.
 * <p>
 * Each criterion is in one of three states:
 * <ol>
 *     <li>Off: the criterion has no effect, every element passes, including elements that do not have the checked data at all. This is the default state for all filter parameters.</li>
 *     <li>Any value: the element must have at least one value for the criterion, no matter what it is.</li>
 *     <li>Specific values: at least one value of the element must match at least one configured entry.</li>
 * </ol>
 * This means that an element without any value for a criterion only passes while that criterion is off.
 * Criterion values can be reset to the default in the {@link CentralSecurityPolicyConfiguration} / {@link CspLoader} by providing <code>null</code> as a value.
 * <p>
 * Most criteria are JSON arrays of entries, expressing the three states as follows:
 * <ol>
 *     <li><code>[]</code> turns the criterion off.</li>
 *     <li><code>["*"]</code> / <code>[{"src":"*","impl":"*"}]</code> requires any value.</li>
 *     <li><code>[..., ...]</code> lists the specific values, entries of different kinds may be mixed in one array.</li>
 * </ol>
 * Text entries and severity category names are compared case-insensitively, <code>ContentRef</code> entries are compared exactly.
 * <code>ContentRef</code> entries are matched against the provider identifier carried by the data, they are not resolved through the registered content identifiers.
 * Details for each parameter can be found in the Javadoc assigned to it.
 * <p>
 * Boolean criteria only know two states, <code>false</code> turns them off and <code>true</code> applies the check described on the parameter.
 */
@Getter
@Setter
@Accessors(chain = true)
public class CspFilterConfiguration extends ProcessConfiguration {

    /**
     * Criteria removing vulnerabilities.
     *
     * @see CspFilterVulnerabilityConfiguration
     */
    private CspFilterVulnerabilityConfiguration vulnerability = new CspFilterVulnerabilityConfiguration();

    /**
     * Criteria removing advisories.
     *
     * @see CspFilterAdvisoryConfiguration
     */
    private CspFilterAdvisoryConfiguration advisory = new CspFilterAdvisoryConfiguration();

    @Override
    protected void collectMisconfigurations(List<ProcessMisconfiguration> misconfigurations) {
        misconfigurations.addAll(this.vulnerability.collectMisconfigurations());
        misconfigurations.addAll(this.advisory.collectMisconfigurations());
    }
}
