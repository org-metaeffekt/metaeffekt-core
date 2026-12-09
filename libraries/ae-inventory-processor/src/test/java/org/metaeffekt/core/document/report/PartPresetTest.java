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
package org.metaeffekt.core.document.report;

import org.apache.velocity.VelocityContext;
import org.junit.jupiter.api.Test;
import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.DocumentPartType;
import org.metaeffekt.core.document.model.DocumentType;
import org.metaeffekt.core.document.model.PartPresetRegistry;
import org.metaeffekt.core.inventory.processor.model.AssetMetaData;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;
import org.metaeffekt.core.inventory.processor.report.ReportUtils;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PartPresetTest {

    private DocumentDescriptor createDescriptor(
            DocumentType documentType,
            Map<String, String> documentParams,
            DocumentPart... parts) {
        DocumentDescriptor descriptor = new DocumentDescriptor();
        descriptor.setIdentifier("preset-test");
        descriptor.setDocumentType(documentType);
        descriptor.setLanguage("en");
        descriptor.setTargetDocumentDir(new File("target/test-part-presets"));
        descriptor.setParams(documentParams);
        descriptor.setDocumentParts(Arrays.asList(parts));
        return descriptor;
    }

    private List<InventoryContext> createInventoryContexts() {
        Inventory inventory = new Inventory();
        InventoryContext ctx = new InventoryContext(inventory, "inv", "inv", null, null);
        ctx.setAssetName("TestAsset");
        ctx.setAssetVersion("1.0.0");
        return Collections.singletonList(ctx);
    }

    @Test
    public void testContextMinimalDefaultsWhenNoPresetProvided() {
        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT, Collections.emptyMap());
        DocumentDescriptor descriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, new HashMap<>(), contextPart);

        Map<String, String> resolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(contextPart, descriptor);
        assertEquals("document.context.intro.default", resolved.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));
    }

    @Test
    public void testContextPresetsDecoupledFromDocumentType() {
        DocumentDescriptor descriptor = createDescriptor(DocumentType.ANNEX, new HashMap<>());

        // vulnerability
        DocumentPart vulnPart = new DocumentPart("ctx-v", null, DocumentPartType.CONTEXT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vuln = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnPart, descriptor);
        assertEquals("document.context.intro.vulnerability", vuln.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", vuln.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // exploitability
        DocumentPart explPart = new DocumentPart("ctx-e", null, DocumentPartType.CONTEXT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_EXPLOITABILITY);
        Map<String, String> expl = DocumentDescriptorReportGenerator.resolveEffectiveParams(explPart, descriptor);
        assertEquals("document.context.intro.exploitability", expl.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("false", expl.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("false", expl.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // summary
        DocumentPart sumPart = new DocumentPart("ctx-s", null, DocumentPartType.CONTEXT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_SUMMARY);
        Map<String, String> sum = DocumentDescriptorReportGenerator.resolveEffectiveParams(sumPart, descriptor);
        assertEquals("document.context.intro.summary", sum.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", sum.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // periodic
        DocumentPart perPart = new DocumentPart("ctx-p", null, DocumentPartType.CONTEXT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_PERIODIC);
        Map<String, String> per = DocumentDescriptorReportGenerator.resolveEffectiveParams(perPart, descriptor);
        assertEquals("document.context.intro.periodic", per.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("true", per.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", per.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));
    }

    @Test
    public void testContextGranularPartOverridesOnPreset() {
        Map<String, String> overrides = new HashMap<>();
        overrides.put(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED, "false");
        overrides.put(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED, "true");
        overrides.put(PartPresetRegistry.CONTEXT_INTRO, "Custom context intro override.");

        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT, overrides, null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        DocumentDescriptor descriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, new HashMap<>(), contextPart);

        Map<String, String> resolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(contextPart, descriptor);
        assertEquals("Custom context intro override.", resolved.get(PartPresetRegistry.CONTEXT_INTRO));
        assertEquals("false", resolved.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", resolved.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("true", resolved.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", resolved.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));
    }

    @Test
    public void testPurposeEffectiveParamResolutionForBaseDefaultsPresetsAndOverrides() {
        Map<String, String> docParams = new HashMap<>();
        docParams.put("document.purpose.note", "Document-level note still allowed.");
        DocumentDescriptor descriptor = createDescriptor(DocumentType.ANNEX, docParams);

        // Base defaults (no preset)
        DocumentPart basePurpose = new DocumentPart("p-base", createInventoryContexts(), DocumentPartType.PURPOSE, Collections.emptyMap());
        Map<String, String> baseResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(basePurpose, descriptor);
        assertEquals("document.purpose.intro.default", baseResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));
        assertEquals("Document-level note still allowed.", baseResolved.get("document.purpose.note"));

        // Vulnerability preset
        DocumentPart vulnPurpose = new DocumentPart("p-vuln", createInventoryContexts(), DocumentPartType.PURPOSE, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vulnResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnPurpose, descriptor);
        assertEquals("document.purpose.intro.vulnerability", vulnResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("true", vulnResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", vulnResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("true", vulnResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));

        // Exploitability preset
        DocumentPart explPurpose = new DocumentPart("p-expl", createInventoryContexts(), DocumentPartType.PURPOSE, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_EXPLOITABILITY);
        Map<String, String> explResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(explPurpose, descriptor);
        assertEquals("document.purpose.intro.exploitability", explResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("true", explResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", explResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("true", explResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));

        // Summary preset
        DocumentPart sumPurpose = new DocumentPart("p-sum", createInventoryContexts(), DocumentPartType.PURPOSE, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_SUMMARY);
        Map<String, String> sumResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(sumPurpose, descriptor);
        assertEquals("document.purpose.intro.summary", sumResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("false", sumResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", sumResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("false", sumResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));

        // Periodic preset + granular part-level overrides
        Map<String, String> overrides = new HashMap<>();
        overrides.put(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED, "false");
        overrides.put(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED, "true");
        overrides.put(PartPresetRegistry.PURPOSE_INTRO, "Custom periodic intro.");
        DocumentPart periodicPurpose = new DocumentPart("p-per", createInventoryContexts(), DocumentPartType.PURPOSE, overrides, null, null, PartPresetRegistry.PRESET_PERIODIC);
        Map<String, String> periodicResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(periodicPurpose, descriptor);
        assertEquals("document.purpose.intro.periodic", periodicResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("Custom periodic intro.", periodicResolved.get(PartPresetRegistry.PURPOSE_INTRO));
        assertEquals("true", periodicResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("true", periodicResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", periodicResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));
    }

    @Test
    public void testDeriveAssetsPropagatesPresetToSplitParts() {
        Inventory inv1 = new Inventory();
        AssetMetaData asset1 = new AssetMetaData();
        asset1.set(AssetMetaData.Attribute.ASSET_ID, "asset-1");
        asset1.set(AssetMetaData.Attribute.NAME, "Asset One");
        asset1.set(AssetMetaData.Attribute.VERSION, "1.0");
        asset1.set("Primary", "x");
        inv1.getAssetMetaData().add(asset1);

        Inventory inv2 = new Inventory();
        AssetMetaData asset2 = new AssetMetaData();
        asset2.set(AssetMetaData.Attribute.ASSET_ID, "asset-2");
        asset2.set(AssetMetaData.Attribute.NAME, "Asset Two");
        asset2.set(AssetMetaData.Attribute.VERSION, "2.0");
        asset2.set("Primary", "x");
        inv2.getAssetMetaData().add(asset2);

        InventoryContext ctx1 = new InventoryContext(inv1, "inv1", "inv1", null, null);
        ctx1.setAssetName("Asset One");
        ctx1.setAssetVersion("1.0");
        InventoryContext ctx2 = new InventoryContext(inv2, "inv2", "inv2", null, null);
        ctx2.setAssetName("Asset Two");
        ctx2.setAssetVersion("2.0");

        DocumentPart purposePart = new DocumentPart(
                "purp",
                Arrays.asList(ctx1, ctx2),
                DocumentPartType.PURPOSE,
                Collections.emptyMap(),
                null,
                null,
                PartPresetRegistry.PRESET_PERIODIC
        );
        DocumentDescriptor descriptor = createDescriptor(DocumentType.PERIODIC_VULNERABILITY_REPORT, new HashMap<>(), purposePart);

        DocumentDescriptorReportGenerator.deriveAssets(descriptor);
        assertEquals(2, descriptor.getDocumentParts().size());
        for (DocumentPart splitPart : descriptor.getDocumentParts()) {
            assertEquals(PartPresetRegistry.PRESET_PERIODIC, splitPart.getPreset());
        }
    }

    @Test
    public void testLocalizationKeysExistInEnglishAndGerman() {
        ReportUtils en = new ReportUtils();
        en.setLang("en");
        en.setContext(new VelocityContext());
        ReportUtils de = new ReportUtils();
        de.setLang("de");
        de.setContext(new VelocityContext());

        assertEquals(en.getText("document.context.intro.vulnerability"), en.getText("document.context.intro.default"));
        assertEquals(en.getText("document.purpose.intro.vulnerability"), en.getText("document.purpose.intro.default"));
        assertTrue(en.getText("document.context.intro.periodic").contains("period of interest"));
        assertTrue(en.getText("document.context.intro.summary").contains("period of interest"));
        assertTrue(en.getText("document.context.intro.exploitability").contains("context-specific evaluation metrics"));

        assertEquals(de.getText("document.context.intro.vulnerability"), de.getText("document.context.intro.default"));
        assertEquals(de.getText("document.purpose.intro.vulnerability"), de.getText("document.purpose.intro.default"));
        assertTrue(de.getText("document.context.intro.default").contains("Unterstützung der vermittelten Bewertungsergebnisse"));
        assertTrue(de.getText("document.purpose.intro.default").contains("aktuell verfügbaren Bewertungsinformationen"));
    }

    @Test
    public void testDocumentLevelPartScopedParamThrows() {
        Map<String, String> invalidDocParams = new HashMap<>();
        invalidDocParams.put(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED, "true");

        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT, Collections.emptyMap());
        DocumentDescriptor descriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, invalidDocParams, contextPart);

        IllegalStateException ex = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(ex.getMessage().contains(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));

        Map<String, String> invalidIntroDocParams = new HashMap<>();
        invalidIntroDocParams.put(PartPresetRegistry.PURPOSE_INTRO, "Not allowed on document");
        descriptor.setParams(invalidIntroDocParams);
        IllegalStateException exIntro = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(exIntro.getMessage().contains(PartPresetRegistry.PURPOSE_INTRO));
    }

    @Test
    public void testPresetValidationRejectsInvalidAndUnsupportedPresets() {
        DocumentPart unknownPreset = new DocumentPart("ctx", null, DocumentPartType.CONTEXT, Collections.emptyMap(), null, null, "nonexistent");
        IllegalStateException exUnknown = assertThrows(IllegalStateException.class, unknownPreset::validate);
        assertTrue(exUnknown.getMessage().contains("Unsupported preset 'nonexistent'"));

        DocumentPart blankPreset = new DocumentPart("purp", createInventoryContexts(), DocumentPartType.PURPOSE, Collections.emptyMap(), null, null, "   ");
        assertThrows(IllegalStateException.class, blankPreset::validate);

        DocumentPart unsupportedPartType = new DocumentPart("annex", createInventoryContexts(), DocumentPartType.ANNEX, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        IllegalStateException exUnsupported = assertThrows(IllegalStateException.class, unsupportedPartType::validate);
        assertTrue(exUnsupported.getMessage().contains("does not support presets"));

        DocumentPart unsupportedExploitStats = new DocumentPart("expl-stats", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        IllegalStateException exExplStats = assertThrows(IllegalStateException.class, unsupportedExploitStats::validate);
        assertTrue(exExplStats.getMessage().contains("does not support presets"));

        DocumentPart unknownStatsPreset = new DocumentPart("vuln-stats", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap(), null, null, "exploitability");
        IllegalStateException exUnknownStats = assertThrows(IllegalStateException.class, unknownStatsPreset::validate);
        assertTrue(exUnknownStats.getMessage().contains("Unsupported preset 'exploitability'"));
    }

    @Test
    public void testVulnerabilityStatisticsBaseDefaultsPresetsAndOverrides() {
        DocumentDescriptor descriptor = createDescriptor(DocumentType.ANNEX, new HashMap<>());

        // Base defaults (no preset): aligns with vulnerability preset until preset becomes required
        DocumentPart baseStats = new DocumentPart("s-base", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap());
        Map<String, String> base = DocumentDescriptorReportGenerator.resolveEffectiveParams(baseStats, descriptor);
        assertEquals("vulnerability-overview.title.default", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.none.text.default", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_NONE_TEXT_KEY));
        assertEquals("vulnerability-overview.report.derived-info.default", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY));
        assertEquals("vulnerability-overview.report.derived-status.default", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS_KEY));
        assertEquals("true", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED));
        assertEquals("true", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
        assertEquals("true", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("true", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));
        assertEquals("true", base.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TABLES_ENABLED));

        // vulnerability preset
        DocumentPart vulnStats = new DocumentPart("s-vuln", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vuln = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnStats, descriptor);
        assertEquals("vulnerability-overview.title.vulnerability", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.report.derived-info", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TABLES_ENABLED));

        // summary preset
        DocumentPart sumStats = new DocumentPart("s-sum", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_SUMMARY);
        Map<String, String> sum = DocumentDescriptorReportGenerator.resolveEffectiveParams(sumStats, descriptor);
        assertEquals("vulnerability-overview.title.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.none.text.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_NONE_TEXT_KEY));
        assertEquals("vulnerability-overview.initial.charts-intro.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO_KEY));
        assertEquals("true", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("true", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));

        // periodic preset
        DocumentPart perStats = new DocumentPart("s-per", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap(), null, null, PartPresetRegistry.PRESET_PERIODIC);
        Map<String, String> per = DocumentDescriptorReportGenerator.resolveEffectiveParams(perStats, descriptor);
        assertEquals("vulnerability-overview.title.periodic", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.report.charts-intro.periodic", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_CHARTS_INTRO_KEY));
        assertEquals("vulnerability-overview.report.derived-status.periodic", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_DERIVED_STATUS_KEY));
        assertEquals("true", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
        assertEquals("false", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("false", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));
        assertEquals("true", per.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TABLES_ENABLED));

        // periodic-overall preset + granular overrides
        Map<String, String> overrides = new HashMap<>();
        overrides.put(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED, "false");
        overrides.put(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE, "Custom Overall Title");
        DocumentPart overallStats = new DocumentPart("s-ov", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, overrides, null, null, PartPresetRegistry.PRESET_PERIODIC_OVERALL);
        Map<String, String> ov = DocumentDescriptorReportGenerator.resolveEffectiveParams(overallStats, descriptor);
        assertEquals("vulnerability-overview.title.periodic-overall", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("Custom Overall Title", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE));
        assertEquals("false", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
        assertEquals("false", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("false", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));
        assertEquals("true", ov.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TABLES_ENABLED));
    }

    @Test
    public void testVulnerabilityOverviewLocalizationKeysAndDocumentLevelRejection() {
        ReportUtils en = new ReportUtils();
        en.setLang("en");
        en.setContext(new VelocityContext());
        ReportUtils de = new ReportUtils();
        de.setLang("de");
        de.setContext(new VelocityContext());

        assertEquals(en.getText("vulnerability-overview.title.vulnerability"), en.getText("vulnerability-overview.title.default"));
        assertEquals("Periodic CERT Vulnerability Report", en.getText("vulnerability-overview.title.periodic"));
        assertEquals("Overall Vulnerability Report", en.getText("vulnerability-overview.title.periodic-overall"));
        assertEquals(en.getText("vulnerability-overview.report.derived-info"), en.getText("vulnerability-overview.report.derived-info.default"));
        assertEquals(en.getText("vulnerability-overview.report.derived-status.vulnerability"), en.getText("vulnerability-overview.report.derived-status.default"));

        assertEquals(de.getText("vulnerability-overview.title.vulnerability"), de.getText("vulnerability-overview.title.default"));
        assertTrue(de.getText("vulnerability-overview.title.periodic-overall").contains("Gesamt"));
        assertEquals("Initiale Schwachstellen Severity", de.getText("vulnerability-overview.initial.chart.title"));

        Map<String, String> invalidDocParams = new HashMap<>();
        invalidDocParams.put(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED, "true");
        DocumentPart statsPart = new DocumentPart("stats", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT, Collections.emptyMap());
        DocumentDescriptor descriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, invalidDocParams, statsPart);
        IllegalStateException ex = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(ex.getMessage().contains(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
    }
}
