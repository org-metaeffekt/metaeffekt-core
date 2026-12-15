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

import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.DocumentPartType;
import org.metaeffekt.core.document.model.DocumentType;
import org.metaeffekt.core.document.model.PartPresetRegistry;
import org.metaeffekt.core.inventory.processor.model.Artifact;
import org.metaeffekt.core.inventory.processor.model.AssetMetaData;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;
import org.metaeffekt.core.inventory.processor.report.InventoryReport;
import org.metaeffekt.core.inventory.processor.report.ReportContext;
import org.metaeffekt.core.inventory.processor.report.ReportUtils;
import org.metaeffekt.core.inventory.processor.report.adapter.InventoryReportAdapter;
import org.metaeffekt.core.inventory.processor.report.configuration.ReportConfigurationParameters;
import org.metaeffekt.core.util.FileUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap());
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
        DocumentPart vulnPart = new DocumentPart("ctx-v", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vuln = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnPart, descriptor);
        assertEquals("document.context.intro.vulnerability", vuln.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", vuln.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // exploitability
        DocumentPart explPart = new DocumentPart("ctx-e", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_EXPLOITABILITY);
        Map<String, String> expl = DocumentDescriptorReportGenerator.resolveEffectiveParams(explPart, descriptor);
        assertEquals("document.context.intro.exploitability", expl.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("false", expl.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("true", expl.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("false", expl.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // summary
        DocumentPart sumPart = new DocumentPart("ctx-s", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_SUMMARY);
        Map<String, String> sum = DocumentDescriptorReportGenerator.resolveEffectiveParams(sumPart, descriptor);
        assertEquals("document.context.intro.summary", sum.get(PartPresetRegistry.CONTEXT_INTRO_KEY));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_METRICS_EPSS_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_REMEDIATION_ENABLED));
        assertEquals("true", sum.get(PartPresetRegistry.CONTEXT_ASSESSMENT_STATUS_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_PRIORITIZATION_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_EXPLOITABILITY_ENABLED));
        assertEquals("false", sum.get(PartPresetRegistry.CONTEXT_THRESHOLD_ENABLED));

        // periodic
        DocumentPart perPart = new DocumentPart("ctx-p", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_PERIODIC);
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

        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT_1_0, overrides, null, PartPresetRegistry.PRESET_VULNERABILITY);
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
        DocumentPart basePurpose = new DocumentPart("p-base", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, Collections.emptyMap());
        Map<String, String> baseResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(basePurpose, descriptor);
        assertEquals("document.purpose.intro.default", baseResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("false", baseResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));
        assertEquals("Document-level note still allowed.", baseResolved.get("document.purpose.note"));

        // Vulnerability preset
        DocumentPart vulnPurpose = new DocumentPart("p-vuln", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vulnResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnPurpose, descriptor);
        assertEquals("document.purpose.intro.vulnerability", vulnResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("true", vulnResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", vulnResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("true", vulnResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));

        // Exploitability preset
        DocumentPart explPurpose = new DocumentPart("p-expl", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_EXPLOITABILITY);
        Map<String, String> explResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(explPurpose, descriptor);
        assertEquals("document.purpose.intro.exploitability", explResolved.get(PartPresetRegistry.PURPOSE_INTRO_KEY));
        assertEquals("true", explResolved.get(PartPresetRegistry.PURPOSE_SUBCOMPONENT_ENABLED));
        assertEquals("false", explResolved.get(PartPresetRegistry.PURPOSE_QUERY_PERIOD_ENABLED));
        assertEquals("true", explResolved.get(PartPresetRegistry.PURPOSE_EXTERNAL_DATA_ENABLED));

        // Summary preset
        DocumentPart sumPurpose = new DocumentPart("p-sum", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_SUMMARY);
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
        DocumentPart periodicPurpose = new DocumentPart("p-per", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, overrides, null, PartPresetRegistry.PRESET_PERIODIC);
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
                DocumentPartType.PURPOSE_1_0,
                Collections.emptyMap(),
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

        DocumentPart contextPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap());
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
        DocumentPart unknownPreset = new DocumentPart("ctx", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap(), null, "nonexistent");
        IllegalStateException exUnknown = assertThrows(IllegalStateException.class, unknownPreset::validate);
        assertTrue(exUnknown.getMessage().contains("Unsupported preset 'nonexistent'"));

        DocumentPart blankPreset = new DocumentPart("purp", createInventoryContexts(), DocumentPartType.PURPOSE_1_0, Collections.emptyMap(), null, "   ");
        assertThrows(IllegalStateException.class, blankPreset::validate);

        DocumentPart wrongAnnexPreset = new DocumentPart("annex", createInventoryContexts(), DocumentPartType.ANNEX_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        IllegalStateException exWrongAnnex = assertThrows(IllegalStateException.class, wrongAnnexPreset::validate);
        assertTrue(exWrongAnnex.getMessage().contains("Unsupported preset 'vulnerability'"));

        DocumentPart defaultPresetRejected = new DocumentPart("vuln-default", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap(), null, "default");
        IllegalStateException exDefault = assertThrows(IllegalStateException.class, defaultPresetRejected::validate);
        assertTrue(exDefault.getMessage().contains("Unsupported preset 'default'"));

        DocumentPart periodicVulnReportRejected = new DocumentPart("vuln-per", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_PERIODIC);
        IllegalStateException exPeriodicVuln = assertThrows(IllegalStateException.class, periodicVulnReportRejected::validate);
        assertTrue(exPeriodicVuln.getMessage().contains("Unsupported preset 'periodic'"));

        DocumentPart standardInitialLicenseRejected = new DocumentPart("init-lic", createInventoryContexts(), DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        IllegalStateException exInitLic = assertThrows(IllegalStateException.class, standardInitialLicenseRejected::validate);
        assertTrue(exInitLic.getMessage().contains("Unsupported preset 'standard'"));

        DocumentPart standardLicenseDocRejected = new DocumentPart("lic-doc", createInventoryContexts(), DocumentPartType.LICENSE_DOCUMENTATION_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        IllegalStateException exLicDoc = assertThrows(IllegalStateException.class, standardLicenseDocRejected::validate);
        assertTrue(exLicDoc.getMessage().contains("Unsupported preset 'standard'"));

        DocumentPart unsupportedExploitStats = new DocumentPart("expl-stats", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        IllegalStateException exExplStats = assertThrows(IllegalStateException.class, unsupportedExploitStats::validate);
        assertTrue(exExplStats.getMessage().contains("does not support presets"));

        DocumentPart unknownStatsPreset = new DocumentPart("vuln-stats", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, "exploitability");
        IllegalStateException exUnknownStats = assertThrows(IllegalStateException.class, unknownStatsPreset::validate);
        assertTrue(exUnknownStats.getMessage().contains("Unsupported preset 'exploitability'"));
    }

    @Test
    public void testVulnerabilityStatisticsBaseDefaultsPresetsAndOverrides() {
        DocumentDescriptor descriptor = createDescriptor(DocumentType.ANNEX, new HashMap<>());

        // Base defaults (no preset): aligns with vulnerability preset until preset becomes required
        DocumentPart baseStats = new DocumentPart("s-base", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap());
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
        DocumentPart vulnStats = new DocumentPart("s-vuln", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        Map<String, String> vuln = DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnStats, descriptor);
        assertEquals("vulnerability-overview.title.vulnerability", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.report.derived-info", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_REPORT_DERIVED_INFO_KEY));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_INTRO_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));
        assertEquals("true", vuln.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TABLES_ENABLED));

        // summary preset
        DocumentPart sumStats = new DocumentPart("s-sum", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_SUMMARY);
        Map<String, String> sum = DocumentDescriptorReportGenerator.resolveEffectiveParams(sumStats, descriptor);
        assertEquals("vulnerability-overview.title.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_TITLE_KEY));
        assertEquals("vulnerability-overview.none.text.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_NONE_TEXT_KEY));
        assertEquals("vulnerability-overview.initial.charts-intro.summary", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_INITIAL_CHARTS_INTRO_KEY));
        assertEquals("true", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_BASED_ON_ENABLED));
        assertEquals("true", sum.get(PartPresetRegistry.VULNERABILITY_OVERVIEW_DERIVED_INFO_ENABLED));

        // periodic preset
        DocumentPart perStats = new DocumentPart("s-per", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_PERIODIC);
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
        DocumentPart overallStats = new DocumentPart("s-ov", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, overrides, null, PartPresetRegistry.PRESET_PERIODIC_OVERALL);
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
        DocumentPart statsPart = new DocumentPart("stats", createInventoryContexts(), DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap());
        DocumentDescriptor descriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, invalidDocParams, statsPart);
        IllegalStateException ex = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(ex.getMessage().contains(PartPresetRegistry.VULNERABILITY_OVERVIEW_CHARTS_ENABLED));
    }

    private Document parseBookMapXml(File bookMapFile) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(bookMapFile);
    }

    private List<String> collectElementHrefs(Element root) {
        List<String> result = new ArrayList<>();
        collectElementHrefsRecursive(root, result);
        return result;
    }

    private void collectElementHrefsRecursive(Element element, List<String> out) {
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element) {
                Element child = (Element) node;
                String href = child.hasAttribute("href") ? child.getAttribute("href") : "";
                out.add(child.getTagName() + ":" + href);
                collectElementHrefsRecursive(child, out);
            }
        }
    }

    @Test
    public void testTopicSelectionPresetsForVulnerabilityExploitabilityAndSummary(@TempDir Path tempDir) throws Exception {
        for (String partId : Arrays.asList("vuln-none", "vuln-std", "vuln-cmp", "expl-none", "expl-std", "expl-cmp")) {
            Path partDir = tempDir.resolve("parts").resolve(partId);
            Files.createDirectories(partDir);
            Files.write(partDir.resolve("vulnerability-report.properties"), new byte[0]);
        }

        DocumentPart vulnNone = new DocumentPart("vuln-none", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap());
        DocumentPart vulnStandard = new DocumentPart("vuln-std", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart vulnComplete = new DocumentPart("vuln-cmp", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);

        DocumentPart explNone = new DocumentPart("expl-none", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_REPORT_1_0, Collections.emptyMap());
        DocumentPart explStandard = new DocumentPart("expl-std", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart explComplete = new DocumentPart("expl-cmp", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);

        DocumentPart sumNone = new DocumentPart("sum-none", createInventoryContexts(), DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0, Collections.emptyMap());
        DocumentPart sumStandard = new DocumentPart("sum-std", createInventoryContexts(), DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart sumComplete = new DocumentPart("sum-cmp", createInventoryContexts(), DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);

        DocumentDescriptor descriptor = createDescriptor(
                DocumentType.VULNERABILITY_REPORT,
                new HashMap<>(),
                vulnNone, vulnStandard, vulnComplete,
                explNone, explStandard, explComplete,
                sumNone, sumStandard, sumComplete
        );
        descriptor.setTargetDocumentDir(tempDir.toFile());

        DocumentDescriptorReport report = new DocumentDescriptorReport();
        report.setTargetReportDir(tempDir.toFile());
        report.createPartBookMap(descriptor);

        // VULNERABILITY_REPORT
        List<String> expectedVulnComplete = Arrays.asList(
                "chapter:tpc_inventory-vulnerability-header.dita",
                "topicref:tpc_inventory-vulnerability-report.dita",
                "topicref:tpc_inventory-vulnerability-assets.dita",
                "topicref:tpc_inventory-vulnerability-components.dita",
                "topicref:tpc_inventory-vulnerability-details.dita"
        );
        assertEquals(expectedVulnComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/vuln-none/map_vuln-none.ditamap").toFile()).getDocumentElement()));
        assertEquals(expectedVulnComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/vuln-cmp/map_vuln-cmp.ditamap").toFile()).getDocumentElement()));
        assertEquals(Arrays.asList(
                "chapter:tpc_inventory-vulnerability-header.dita",
                "topicref:tpc_inventory-vulnerability-report.dita",
                "topicref:tpc_inventory-vulnerability-details.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/vuln-std/map_vuln-std.ditamap").toFile()).getDocumentElement()));

        // EXPLOITABILITY_REPORT
        List<String> expectedExplComplete = Arrays.asList(
                "chapter:tpc_inventory-vulnerability-header.dita",
                "topicref:tpc_inventory-exploitability-report.dita",
                "topicref:tpc_inventory-vulnerability-assets.dita",
                "topicref:tpc_inventory-vulnerability-components.dita",
                "topicref:tpc_inventory-vulnerability-details.dita"
        );
        assertEquals(expectedExplComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/expl-none/map_expl-none.ditamap").toFile()).getDocumentElement()));
        assertEquals(expectedExplComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/expl-cmp/map_expl-cmp.ditamap").toFile()).getDocumentElement()));
        assertEquals(Arrays.asList(
                "chapter:tpc_inventory-vulnerability-header.dita",
                "topicref:tpc_inventory-exploitability-report.dita",
                "topicref:tpc_inventory-vulnerability-details.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/expl-std/map_expl-std.ditamap").toFile()).getDocumentElement()));

        // VULNERABILITY_SUMMARY_REPORT
        List<String> expectedSumComplete = Arrays.asList(
                "chapter:",
                "topicref:tpc_asset-assessment-overview-modified.dita",
                "topicref:tpc_asset-assessment-overview-unmodified.dita"
        );
        assertEquals(expectedSumComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/sum-none/map_sum-none.ditamap").toFile()).getDocumentElement()));
        assertEquals(expectedSumComplete, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/sum-cmp/map_sum-cmp.ditamap").toFile()).getDocumentElement()));
        assertEquals(Arrays.asList(
                "chapter:",
                "topicref:tpc_asset-assessment-overview-unmodified.dita",
                "topicref:tpc_asset-assessment-overview-modified.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/sum-std/map_sum-std.ditamap").toFile()).getDocumentElement()));
    }

    @Test
    public void testTopicSelectionPresetsForAnnexAndLicenseDocumentation(@TempDir Path tempDir) throws Exception {
        // Multi-artifact-type inventory
        Inventory multiTypeInventory = new Inventory();
        Artifact appArtifact = new Artifact();
        appArtifact.setId("app-1");
        appArtifact.set(Artifact.Attribute.TYPE, "application");
        Artifact modArtifact = new Artifact();
        modArtifact.setId("mod-1");
        modArtifact.set(Artifact.Attribute.TYPE, "module");
        multiTypeInventory.getArtifacts().add(appArtifact);
        multiTypeInventory.getArtifacts().add(modArtifact);
        assertFalse(multiTypeInventory.hasSingleArtifactType());
        InventoryContext multiCtx = new InventoryContext(multiTypeInventory, "multi", "multi", null, null);

        // Single-artifact-type inventory
        Inventory singleTypeInventory = new Inventory();
        Artifact singleApp = new Artifact();
        singleApp.setId("app-only");
        singleApp.set(Artifact.Attribute.TYPE, "application");
        singleTypeInventory.getArtifacts().add(singleApp);
        assertTrue(singleTypeInventory.hasSingleArtifactType());
        InventoryContext singleCtx = new InventoryContext(singleTypeInventory, "single", "single", null, null);

        // Write switch properties files for parts
        String inventoryProps = "ae.inventory.application.effective.switch=true\n"
                + "ae.inventory.module.effective.switch=true\n"
                + "ae.inventory.components.no.license-switch=true\n"
                + "ae.inventory.component.license.details.switch=false\n";
        for (String partId : Arrays.asList("annex-std-multi", "annex-cmp-multi", "annex-std-single", "lic-doc-cmp")) {
            Path partDir = tempDir.resolve("parts").resolve(partId);
            Files.createDirectories(partDir);
            Files.write(partDir.resolve("inventory-report.properties"), inventoryProps.getBytes(StandardCharsets.UTF_8));
        }

        Path initLicDir = tempDir.resolve("parts").resolve("init-lic-cmp");
        Files.createDirectories(initLicDir);
        Files.write(initLicDir.resolve("asset-report.properties"),
                "ae.inventory.components.no.license-switch=true\n".getBytes(StandardCharsets.UTF_8));

        DocumentPart annexStdMulti = new DocumentPart("annex-std-multi", Collections.singletonList(multiCtx), DocumentPartType.ANNEX_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart annexCmpMulti = new DocumentPart("annex-cmp-multi", Collections.singletonList(multiCtx), DocumentPartType.ANNEX_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);
        DocumentPart annexStdSingle = new DocumentPart("annex-std-single", Collections.singletonList(singleCtx), DocumentPartType.ANNEX_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart licDocCmp = new DocumentPart("lic-doc-cmp", Collections.singletonList(singleCtx), DocumentPartType.LICENSE_DOCUMENTATION_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);
        DocumentPart initLicCmp = new DocumentPart("init-lic-cmp", Collections.singletonList(singleCtx), DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_COMPLETE);

        DocumentDescriptor descriptor = createDescriptor(
                DocumentType.ANNEX,
                new HashMap<>(),
                annexStdMulti, annexCmpMulti, annexStdSingle, licDocCmp, initLicCmp
        );
        descriptor.setTargetDocumentDir(tempDir.toFile());

        DocumentDescriptorReport report = new DocumentDescriptorReport();
        report.setTargetReportDir(tempDir.toFile());
        report.createPartBookMap(descriptor);

        // ANNEX multi-artifact-type keeps BOM wrapper and obeys switches
        List<String> expectedAnnexMulti = Arrays.asList(
                "chapter:tpc_inventory-asset.dita",
                "topicref:tpc_inventory-bill-of-materials.dita",
                "topicref:tpc_inventory-application-report-effective.dita",
                "topicref:tpc_inventory-module-report-effective.dita",
                "topicref:tpc_inventory-licensing.dita",
                "topicref:tpc_inventory-components-no-license.dita",
                "topicref:tpc_inventory-licenses-effective.dita",
                "topicref:tpc_inventory-license-usage.dita"
        );
        assertEquals(expectedAnnexMulti, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/annex-std-multi/map_annex-std-multi.ditamap").toFile()).getDocumentElement()));
        assertEquals(expectedAnnexMulti, collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/annex-cmp-multi/map_annex-cmp-multi.ditamap").toFile()).getDocumentElement()));

        // ANNEX single-artifact-type unwraps BOM wrapper
        assertEquals(Arrays.asList(
                "chapter:tpc_inventory-asset.dita",
                "topicref:tpc_inventory-application-report-effective.dita",
                "topicref:tpc_inventory-module-report-effective.dita",
                "topicref:tpc_inventory-licensing.dita",
                "topicref:tpc_inventory-components-no-license.dita",
                "topicref:tpc_inventory-licenses-effective.dita",
                "topicref:tpc_inventory-license-usage.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/annex-std-single/map_annex-std-single.ditamap").toFile()).getDocumentElement()));

        // LICENSE_DOCUMENTATION puts license overview before BOM and does NOT unwrap BOM
        assertEquals(Arrays.asList(
                "chapter:tpc_inventory-asset.dita",
                "topicref:tpc_license-overview.dita",
                "topicref:tpc_inventory-components-no-license.dita",
                "topicref:tpc_inventory-licenses-effective.dita",
                "topicref:tpc_inventory-license-usage.dita",
                "topicref:tpc_inventory-bill-of-materials.dita",
                "topicref:tpc_inventory-application-report-effective.dita",
                "topicref:tpc_inventory-module-report-effective.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/lic-doc-cmp/map_lic-doc-cmp.ditamap").toFile()).getDocumentElement()));

        // INITIAL_LICENSE_DOCUMENTATION includes asset report, asset licenses, and conditional no-license topic
        assertEquals(Arrays.asList(
                "chapter:tpc_asset-report.dita",
                "chapter:tpc_asset-licenses.dita",
                "topicref:tpc_asset-no-license.dita"
        ), collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/init-lic-cmp/map_init-lic-cmp.ditamap").toFile()).getDocumentElement()));
    }

    @Test
    public void testChapterTitleAndBodyParamsScopedToPartsAndRejectedAtDocumentLevel() {
        List<DocumentPartType> chapterTitleSupportedTypes = Arrays.asList(
                DocumentPartType.CONTEXT_1_0,
                DocumentPartType.PURPOSE_1_0,
                DocumentPartType.ANNEX_1_0,
                DocumentPartType.LICENSE_DOCUMENTATION_1_0,
                DocumentPartType.VULNERABILITY_REPORT_1_0,
                DocumentPartType.EXPLOITABILITY_REPORT_1_0,
                DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0,
                DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0
        );

        DocumentDescriptor descriptor = createDescriptor(null, new HashMap<>());
        for (DocumentPartType type : chapterTitleSupportedTypes) {
            Map<String, String> params = new HashMap<>();
            params.put(PartPresetRegistry.CHAPTER_TITLE, "Custom Chapter for " + type.name());
            List<InventoryContext> ctxs = type == DocumentPartType.CONTEXT_1_0 ? null : createInventoryContexts();
            DocumentPart part = new DocumentPart("part-" + type.name(), ctxs, type, params);
            part.validate();
            Map<String, String> resolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(part, descriptor);
            assertEquals("Custom Chapter for " + type.name(), resolved.get(PartPresetRegistry.CHAPTER_TITLE));
        }

        // chapter.title must be rejected on non-chapter / ignored part types
        Map<String, String> customContentParams = new HashMap<>();
        customContentParams.put(PartPresetRegistry.CUSTOM_CONTENT_FILES, "[\"dita/custom.dita\"]");
        customContentParams.put(PartPresetRegistry.CHAPTER_TITLE, "Not allowed on custom content");
        DocumentPart customContentPart = new DocumentPart("custom", null, DocumentPartType.CUSTOM_CONTENT_1_0, customContentParams);
        IllegalStateException exCustom = assertThrows(IllegalStateException.class, customContentPart::validate);
        assertTrue(exCustom.getMessage().contains(PartPresetRegistry.CHAPTER_TITLE));

        for (DocumentPartType disallowedType : Arrays.asList(
                DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0,
                DocumentPartType.VULNERABILITY_SUMMARY_PART_1_0,
                DocumentPartType.NOTICE_1_0,
                DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0)) {
            DocumentPart disallowedPart = new DocumentPart("disallowed-" + disallowedType.name(), createInventoryContexts(), disallowedType,
                    Collections.singletonMap(PartPresetRegistry.CHAPTER_TITLE, "Not allowed"));
            IllegalStateException exDisallowed = assertThrows(IllegalStateException.class, disallowedPart::validate);
            assertTrue(exDisallowed.getMessage().contains(PartPresetRegistry.CHAPTER_TITLE));
        }

        // chapter.body allowed only on VULNERABILITY_REPORT and EXPLOITABILITY_REPORT
        Map<String, String> headerParams = new HashMap<>();
        headerParams.put(PartPresetRegistry.CHAPTER_TITLE, "Vulnerability Report");
        headerParams.put(PartPresetRegistry.CHAPTER_BODY, "<p>Paragraph 1.</p><p>Paragraph 2.</p>");

        DocumentPart vulnPart = new DocumentPart("vuln", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0, headerParams, null, PartPresetRegistry.PRESET_STANDARD);
        DocumentPart explPart = new DocumentPart("expl", createInventoryContexts(), DocumentPartType.EXPLOITABILITY_REPORT_1_0, headerParams, null, PartPresetRegistry.PRESET_STANDARD);
        vulnPart.validate();
        explPart.validate();
        assertEquals("<p>Paragraph 1.</p><p>Paragraph 2.</p>", DocumentDescriptorReportGenerator.resolveEffectiveParams(vulnPart, descriptor).get(PartPresetRegistry.CHAPTER_BODY));
        assertEquals("<p>Paragraph 1.</p><p>Paragraph 2.</p>", DocumentDescriptorReportGenerator.resolveEffectiveParams(explPart, descriptor).get(PartPresetRegistry.CHAPTER_BODY));

        DocumentPart annexWithBody = new DocumentPart("annex-body", createInventoryContexts(), DocumentPartType.ANNEX_1_0,
                Collections.singletonMap(PartPresetRegistry.CHAPTER_BODY, "<p>Not allowed on annex</p>"));
        IllegalStateException exAnnexBody = assertThrows(IllegalStateException.class, annexWithBody::validate);
        assertTrue(exAnnexBody.getMessage().contains(PartPresetRegistry.CHAPTER_BODY));

        // Rejected at document level
        DocumentDescriptor docDescriptor = createDescriptor(DocumentType.VULNERABILITY_REPORT, new HashMap<>(), vulnPart, explPart);
        docDescriptor.setParams(Collections.singletonMap(PartPresetRegistry.CHAPTER_TITLE, "Not allowed on document"));
        IllegalStateException exTitle = assertThrows(IllegalStateException.class, docDescriptor::validate);
        assertTrue(exTitle.getMessage().contains(PartPresetRegistry.CHAPTER_TITLE));

        docDescriptor.setParams(Collections.singletonMap(PartPresetRegistry.CHAPTER_BODY, "<p>Not allowed on document</p>"));
        IllegalStateException exBody = assertThrows(IllegalStateException.class, docDescriptor::validate);
        assertTrue(exBody.getMessage().contains(PartPresetRegistry.CHAPTER_BODY));
    }

    @Test
    public void testStatisticsBookMapsWrapOverviewTopicsInChapter(@TempDir Path tempDir) throws Exception {
        DocumentPart vulnStats = new DocumentPart("vuln-stats", createInventoryContexts(),
                DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_VULNERABILITY);
        DocumentPart explStats = new DocumentPart("expl-stats", createInventoryContexts(),
                DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0, Collections.emptyMap());

        DocumentDescriptor descriptor = createDescriptor(null, new HashMap<>(), vulnStats, explStats);
        descriptor.setTargetDocumentDir(tempDir.toFile());

        DocumentDescriptorReport report = new DocumentDescriptorReport();
        report.setTargetReportDir(tempDir.toFile());
        report.createPartBookMap(descriptor);

        assertEquals(Collections.singletonList("chapter:tpc_vulnerability-overview.dita"),
                collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/vuln-stats/map_vuln-stats.ditamap").toFile()).getDocumentElement()));
        assertEquals(Collections.singletonList("chapter:tpc_exploitability-overview.dita"),
                collectElementHrefs(parseBookMapXml(tempDir.resolve("parts/expl-stats/map_expl-stats.ditamap").toFile()).getDocumentElement()));
    }

    @Test
    public void testChapterTitleAndBodyTemplateRenderingWithXmlEscapingAndBlankFallback() {
        // 1. tpc_inventory-vulnerability-header.dita.vt (chapter.title + chapter.body + XML escaping + blank fallback)
        Map<String, String> customParams = new HashMap<>();
        customParams.put(PartPresetRegistry.CHAPTER_TITLE, "  Risks & <Details>  ");
        customParams.put(PartPresetRegistry.CHAPTER_BODY, "<p>Custom intro paragraph.</p>");
        String headerCustom = renderTemplate("/META-INF/templates/reports/vulnerability-report/tpc_inventory-vulnerability-header.dita.vt", customParams);
        assertTrue(headerCustom.contains("<title>Risks &amp; &lt;Details&gt;</title>"), headerCustom);
        assertTrue(headerCustom.contains("<p>Custom intro paragraph.</p>"), headerCustom);

        Map<String, String> blankParams = new HashMap<>();
        blankParams.put(PartPresetRegistry.CHAPTER_TITLE, "   ");
        blankParams.put(PartPresetRegistry.CHAPTER_BODY, "   ");
        String headerDefault = renderTemplate("/META-INF/templates/reports/vulnerability-report/tpc_inventory-vulnerability-header.dita.vt", blankParams);
        assertTrue(headerDefault.contains("<title>TestAsset Vulnerabilities</title>"), headerDefault);
        assertFalse(headerDefault.contains("Custom intro paragraph."), headerDefault);

        // 2. tpc_inventory-asset.dita.vt (ANNEX / LICENSE_DOCUMENTATION)
        String assetCustom = renderTemplate("/META-INF/templates/reports/annex-report/tpc_inventory-asset.dita.vt",
                Collections.singletonMap(PartPresetRegistry.CHAPTER_TITLE, "Software & Licenses"));
        assertTrue(assetCustom.contains("<title>Software &amp; Licenses</title>"), assetCustom);

        String assetDefault = renderTemplate("/META-INF/templates/reports/annex-report/tpc_inventory-asset.dita.vt",
                Collections.singletonMap(PartPresetRegistry.CHAPTER_TITLE, "  "));
        assertTrue(assetDefault.contains("<title>Asset TestAsset</title>"), assetDefault);

        // 3. tpc_context.dita.vt
        Map<String, String> contextParams = new HashMap<>(PartPresetRegistry.getBaseDefaults(DocumentPartType.CONTEXT_1_0));
        contextParams.put(PartPresetRegistry.CHAPTER_TITLE, "Scope & Methodology");
        String contextCustom = renderTemplate("/META-INF/templates/context/tpc_context.dita.vt", contextParams);
        assertTrue(contextCustom.contains("<title>Scope &amp; Methodology</title>"), contextCustom);

        contextParams.put(PartPresetRegistry.CHAPTER_TITLE, "  ");
        String contextDefault = renderTemplate("/META-INF/templates/context/tpc_context.dita.vt", contextParams);
        assertTrue(contextDefault.contains("<title>Context</title>"), contextDefault);
    }

    private String renderTemplate(String templatePath, Map<String, String> customParams) {
        Properties properties = new Properties();
        properties.put(Velocity.RESOURCE_LOADERS, "class");
        properties.put("resource.loader.class.class", ClasspathResourceLoader.class.getName());
        properties.put(Velocity.INPUT_ENCODING, FileUtils.ENCODING_UTF_8);
        properties.put("directive.set.null.allowed", true);

        VelocityEngine engine = new VelocityEngine(properties);
        Template template = engine.getTemplate(templatePath);

        ReportConfigurationParameters configParams = ReportConfigurationParameters.builder()
                .language("en")
                .customParams(customParams)
                .build();
        InventoryReport inventoryReport = new InventoryReport(configParams);
        ReportContext reportContext = new ReportContext("inv", "TestAsset", "TestAsset");
        Inventory inventory = new Inventory();

        VelocityContext context = new VelocityContext();
        ReportUtils utils = new ReportUtils();
        utils.setLang("en");
        utils.setContext(context);

        context.put("configParams", configParams);
        context.put("report", inventoryReport);
        context.put("reportContext", reportContext);
        context.put("inventoryReportAdapter", new InventoryReportAdapter(inventory));
        context.put("utils", utils);

        StringWriter sw = new StringWriter();
        template.merge(context, sw);
        return sw.toString();
    }

    @Test
    public void testCustomContentFilesParamParsingAndScoping() {
        // Valid relative and absolute paths
        DocumentPart validPart = new DocumentPart("custom-files", null, DocumentPartType.CUSTOM_CONTENT_1_0,
                Collections.singletonMap(PartPresetRegistry.CUSTOM_CONTENT_FILES, "[\"dita/intro.dita\", \"/abs/path/section.dita\"]"));
        validPart.validate();
        assertEquals(Arrays.asList("dita/intro.dita", "/abs/path/section.dita"), validPart.getCustomContentFiles());

        // Invalid JSON array inputs
        for (String invalidJson : Arrays.asList("", "   ", "not-json", "{\"a\":1}", "[]", "[123]", "[null]", "[\"  \"]")) {
            DocumentPart invalidPart = new DocumentPart("custom-bad", null, DocumentPartType.CUSTOM_CONTENT_1_0,
                    Collections.singletonMap(PartPresetRegistry.CUSTOM_CONTENT_FILES, invalidJson));
            assertThrows(IllegalStateException.class, invalidPart::validate, "Expected failure for files=" + invalidJson);
        }

        // Rejected on non-CUSTOM_CONTENT part types
        DocumentPart annexWithFiles = new DocumentPart("annex-files", createInventoryContexts(), DocumentPartType.ANNEX_1_0,
                Collections.singletonMap(PartPresetRegistry.CUSTOM_CONTENT_FILES, "[\"dita/intro.dita\"]"));
        IllegalStateException exWrongPart = assertThrows(IllegalStateException.class, annexWithFiles::validate);
        assertTrue(exWrongPart.getMessage().contains("files"));
        assertTrue(exWrongPart.getMessage().contains("CUSTOM_CONTENT"));

        DocumentPart vulnWithFiles = new DocumentPart("vuln-files", createInventoryContexts(), DocumentPartType.VULNERABILITY_REPORT_1_0,
                Collections.singletonMap(PartPresetRegistry.CUSTOM_CONTENT_FILES, "[\"dita/intro.dita\"]"));
        assertThrows(IllegalStateException.class, vulnWithFiles::validate);

        // Rejected at document level
        Map<String, String> docParamsWithFiles = new HashMap<>();
        docParamsWithFiles.put(PartPresetRegistry.CUSTOM_CONTENT_FILES, "[\"dita/intro.dita\"]");
        DocumentDescriptor descriptor = createDescriptor(DocumentType.ANNEX, docParamsWithFiles, validPart);
        IllegalStateException exDocFiles = assertThrows(IllegalStateException.class, descriptor::validate);
        assertTrue(exDocFiles.getMessage().contains("files"));
    }

    @Test
    public void testLanguageDisallowedOnPartsAndReportLanguageObsolete() {
        DocumentPart partWithLanguage = new DocumentPart("part-lang", createInventoryContexts(), DocumentPartType.ANNEX_1_0,
                Collections.singletonMap("language", "de"));
        IllegalStateException exPartLang = assertThrows(IllegalStateException.class, partWithLanguage::validate);
        assertTrue(exPartLang.getMessage().contains("language"));

        DocumentPart partWithReportLanguage = new DocumentPart("part-rlang", createInventoryContexts(), DocumentPartType.ANNEX_1_0,
                Collections.singletonMap("reportLanguage", "de"));
        IllegalStateException exPartReportLang = assertThrows(IllegalStateException.class, partWithReportLanguage::validate);
        assertTrue(exPartReportLang.getMessage().contains("reportLanguage"));

        DocumentPart validPart = new DocumentPart("ctx", null, DocumentPartType.CONTEXT_1_0, Collections.emptyMap());

        DocumentDescriptor docWithParamLanguage = createDescriptor(DocumentType.ANNEX, Collections.singletonMap("language", "de"), validPart);
        IllegalStateException exDocParamLang = assertThrows(IllegalStateException.class, docWithParamLanguage::validate);
        assertTrue(exDocParamLang.getMessage().contains("language"));

        DocumentDescriptor docWithReportLanguage = createDescriptor(DocumentType.ANNEX, Collections.singletonMap("reportLanguage", "de"), validPart);
        IllegalStateException exDocReportLang = assertThrows(IllegalStateException.class, docWithReportLanguage::validate);
        assertTrue(exDocReportLang.getMessage().contains("reportLanguage"));
    }

    @Test
    public void testNoticeDefaultsPresetsOverridesAndScoping() {
        DocumentDescriptor descriptor = createDescriptor(null, new HashMap<>());

        // Base default (no preset): prioritization enabled = true regardless of documentType
        DocumentPart noticeDefault = new DocumentPart("notice-default", createInventoryContexts(), DocumentPartType.NOTICE_1_0, Collections.emptyMap());
        noticeDefault.validate();
        Map<String, String> defaultResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(noticeDefault, descriptor);
        assertEquals("true", defaultResolved.get(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));

        // Presets decoupled from documentType
        for (String enabledPreset : Arrays.asList(
                PartPresetRegistry.PRESET_VULNERABILITY,
                PartPresetRegistry.PRESET_EXPLOITABILITY,
                PartPresetRegistry.PRESET_PERIODIC)) {
            DocumentPart noticePart = new DocumentPart("notice-" + enabledPreset, createInventoryContexts(), DocumentPartType.NOTICE_1_0, Collections.emptyMap(), null, enabledPreset);
            noticePart.validate();
            Map<String, String> resolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(noticePart, descriptor);
            assertEquals("true", resolved.get(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));
        }

        DocumentPart noticeSummary = new DocumentPart("notice-summary", createInventoryContexts(), DocumentPartType.NOTICE_1_0, Collections.emptyMap(), null, PartPresetRegistry.PRESET_SUMMARY);
        noticeSummary.validate();
        Map<String, String> summaryResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(noticeSummary, descriptor);
        assertEquals("false", summaryResolved.get(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));

        // Granular part-level override on preset
        DocumentPart noticeOverride = new DocumentPart("notice-override", createInventoryContexts(), DocumentPartType.NOTICE_1_0,
                Collections.singletonMap(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED, "true"), null, PartPresetRegistry.PRESET_SUMMARY);
        noticeOverride.validate();
        Map<String, String> overrideResolved = DocumentDescriptorReportGenerator.resolveEffectiveParams(noticeOverride, descriptor);
        assertEquals("true", overrideResolved.get(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));

        // Invalid preset rejected
        DocumentPart noticeBadPreset = new DocumentPart("notice-bad", createInventoryContexts(), DocumentPartType.NOTICE_1_0, Collections.emptyMap(), null, "unknown");
        assertThrows(IllegalStateException.class, noticeBadPreset::validate);

        // Part-scoped parameter rejected at document level and on non-NOTICE parts
        DocumentDescriptor docWithNoticeParam = createDescriptor(null,
                Collections.singletonMap(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED, "false"), noticeDefault);
        IllegalStateException exDoc = assertThrows(IllegalStateException.class, docWithNoticeParam::validate);
        assertTrue(exDoc.getMessage().contains(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));

        DocumentPart annexWithNoticeParam = new DocumentPart("annex-notice", createInventoryContexts(), DocumentPartType.ANNEX_1_0,
                Collections.singletonMap(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED, "false"));
        IllegalStateException exWrongPart = assertThrows(IllegalStateException.class, annexWithNoticeParam::validate);
        assertTrue(exWrongPart.getMessage().contains(PartPresetRegistry.NOTICE_PRIORITIZATION_ENABLED));
    }
}
