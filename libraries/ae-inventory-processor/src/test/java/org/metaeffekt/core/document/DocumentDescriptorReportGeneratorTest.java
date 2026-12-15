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
package org.metaeffekt.core.document;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.DocumentPartType;
import org.metaeffekt.core.document.model.DocumentType;
import org.metaeffekt.core.document.report.DocumentDescriptorReport;
import org.metaeffekt.core.document.report.DocumentDescriptorReportGenerator;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;
import org.metaeffekt.core.util.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.metaeffekt.core.inventory.InventoryUtils.readInventory;

@Slf4j
public class DocumentDescriptorReportGeneratorTest {
        DocumentDescriptor documentDescriptor = new DocumentDescriptor();
        DocumentDescriptorReportGenerator documentDescriptorReportGenerator = new DocumentDescriptorReportGenerator();

        List<InventoryContext> inventoryContexts = new ArrayList<>();
        List<DocumentPart> documentParts = new ArrayList<>();

        File targetTestDir = new File("target/test-document-descriptor-report-generator");
    @BeforeEach
    public void setup() throws IOException {
        cleanUpTargetTestDir();

        Inventory inventory = new Inventory();
        InventoryContext inventoryContext = new InventoryContext(inventory, "test", "testReportContext", null, null);

        Map<String, String> documentParams = new HashMap<>();
        documentParams.put("targetLicensesDir", "");
        documentParams.put("targetComponentsDir", "");
        String language = "en";
        String identifier = "test";

        inventoryContexts.add(inventoryContext);
        documentDescriptor.setParams(documentParams);
        documentDescriptor.setLanguage(language);
        documentDescriptor.setIdentifier(identifier);

    }

    @Test
    public void testAnnexTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/annex");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("", "");
        DocumentPartType partType = DocumentPartType.ANNEX_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertFalse(labelsDir.exists(), "Labels directory should not exist for ANNEX");
    }

    @Test
    public void testInitialLicenseDocumentationTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/initial-license-documentation");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("", "");
        DocumentPartType partType = DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.INITIAL_LICENSE_DOCUMENTATION);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertFalse(labelsDir.exists(), "Labels directory should not exist for INITIAL_LICENSE_DOCUMENTATION");
    }

    @Test
    public void testLicenseDocumentationTemplates() throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/license-documentation");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("", "");
        DocumentPartType partType = DocumentPartType.LICENSE_DOCUMENTATION_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.LICENSE_DOCUMENTATION);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertFalse(labelsDir.exists(), "Labels directory should not exist for LICENSE_DOCUMENTATION");
    }

    @Test
    public void testVulnerabilityReportTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/vulnerability-report");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("securityPolicyFile", "security-policy-report.json");
        DocumentPartType partType = DocumentPartType.VULNERABILITY_REPORT_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.VULNERABILITY_REPORT);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertTrue(labelsDir.exists(), "Labels directory should exist for VULNERABILITY_REPORT");
    }

    @Test
    public void testVulnerabilityStatisticsReportTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/vulnerability-statistics-report");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("securityPolicyFile", "security-policy-report.json");
        DocumentPartType partType = DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.VULNERABILITY_REPORT);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertTrue(labelsDir.exists(), "Labels directory should exist for VULNERABILITY_STATISTICS_REPORT");
    }

    @Test
    public void testVulnerabilitySummaryPartTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/vulnerability-summary-part");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("securityPolicyFile", "security-policy-report.json");
        DocumentPartType partType = DocumentPartType.VULNERABILITY_SUMMARY_PART_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.VULNERABILITY_REPORT);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertFalse(labelsDir.exists(), "Labels directory should not exist for VULNERABILITY_SUMMARY_PART alone");
    }

    @Test
    public void testVulnerabilitySummaryReportTemplates () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/vulnerability-summary-part");

        Map<String, String> partParams = new HashMap<>();
        partParams.put("securityPolicyFile", "security-policy-report.json");
        DocumentPartType partType = DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.VULNERABILITY_SUMMARY_REPORT);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());

        File labelsDir = new File(targetReportDir, "resources/svg/labels");
        assertTrue(labelsDir.exists(), "Labels directory should exist for VULNERABILITY_SUMMARY_REPORT");
    }

    @Test
    public void testIntermediateBookMapForMultiAsset () throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/intermediate-bookmap-test");
        File inventoryDir = new File("src/test/resources/document-descriptor/intermediate-bookmap-test");

        Inventory inventory = readInventory(inventoryDir, "*.xlsx");
        InventoryContext inventoryContext = new InventoryContext(inventory, "test", "testReportContext", null, null);
        ArrayList<InventoryContext> inventoryContexts = new ArrayList<>();
        inventoryContexts.add(inventoryContext);

        Map<String, String> partParams = new HashMap<>();
        DocumentPartType partType = DocumentPartType.ANNEX_1_0_0;
        DocumentPart documentPart = new DocumentPart("test", inventoryContexts, partType, partParams);
        documentParts.add(documentPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File expectedFile01 = new File(targetReportDir, "parts/test/map_test.ditamap");
        assertTrue(expectedFile01.exists(), "Expected file does not exist: " + expectedFile01.getAbsolutePath());
        File expectedFile02 = new File(targetReportDir, "parts/test-AID-Project-I-AssetGroup-A_2_0-Asset-AA_1_0/map_test-AID-Project-I-AssetGroup-A_2_0-Asset-AA_1_0.ditamap");
        assertTrue(expectedFile02.exists(), "Expected file does not exist: " + expectedFile02.getAbsolutePath());
        File expectedFile03 = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(expectedFile03.exists(), "Expected file does not exist: " + expectedFile03.getAbsolutePath());
    }

    @Test
    public void testCustomContentTemplates() throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/custom-content");
        File baseDir = new File("target/test-document-descriptor-report-generator/custom-content-source");
        File relativeDita = new File(baseDir, "dita/tpc_intro.dita");
        File absoluteDita = new File(baseDir, "dita/tpc_methodology.dita");

        String velocityLikeContent = "<topic id=\"intro\"><title>Intro $unparsedVelocityVariable #if(true)verbatim#end</title></topic>";
        String secondContent = "<topic id=\"methodology\"><title>Methodology</title></topic>";
        FileUtils.writeStringToFile(relativeDita, velocityLikeContent, StandardCharsets.UTF_8);
        FileUtils.writeStringToFile(absoluteDita, secondContent, StandardCharsets.UTF_8);

        String filesJson = "[\"dita/tpc_intro.dita\", \"" + absoluteDita.getAbsolutePath().replace("\\", "\\\\") + "\"]";
        DocumentPart customPart = new DocumentPart("custom-intro", null, DocumentPartType.CUSTOM_CONTENT_1_0_0, Collections.singletonMap("files", filesJson));
        DocumentPart annexPart = new DocumentPart("annex-part", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap());

        documentParts.add(customPart);
        documentParts.add(annexPart);

        documentDescriptor.setBasePath(baseDir.getAbsolutePath());
        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File copiedIntro = new File(targetReportDir, "parts/custom-intro/tpc_intro.dita");
        File copiedMethodology = new File(targetReportDir, "parts/custom-intro/tpc_methodology.dita");
        assertTrue(copiedIntro.exists(), "Copied relative DITA file should exist");
        assertTrue(copiedMethodology.exists(), "Copied absolute DITA file should exist");

        File partBookmap = new File(targetReportDir, "parts/custom-intro/map_custom-intro.ditamap");
        assertTrue(partBookmap.exists(), "Part bookmap should exist");
        String partBookmapContent = FileUtils.readFileToString(partBookmap, StandardCharsets.UTF_8);
        assertTrue(partBookmapContent.contains("<chapter>"), "Part bookmap should wrap topicrefs in <chapter>");
        assertTrue(partBookmapContent.contains("<topicref href=\"tpc_intro.dita\" />"), "Part bookmap should reference tpc_intro.dita");
        assertTrue(partBookmapContent.contains("<topicref href=\"tpc_methodology.dita\" />"), "Part bookmap should reference tpc_methodology.dita");

        File documentBookmap = new File(targetReportDir, "map_test-document.ditamap");
        assertTrue(documentBookmap.exists(), "Document bookmap should exist");
        String docBookmapContent = FileUtils.readFileToString(documentBookmap, StandardCharsets.UTF_8);
        int customIdx = docBookmapContent.indexOf("parts/custom-intro/map_custom-intro.ditamap");
        int annexIdx = docBookmapContent.indexOf("parts/annex-part/map_annex-part.ditamap");
        assertTrue(customIdx > 0 && annexIdx > customIdx, "CUSTOM_CONTENT part should appear before annex-part in document bookmap");
    }

    @Test
    public void testCustomContentMissingFileValidation() {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/custom-content-missing");
        DocumentPart customPart = new DocumentPart("custom-missing", null, DocumentPartType.CUSTOM_CONTENT_1_0_0,
                Collections.singletonMap("files", "[\"non-existent/file.dita\"]"));
        documentParts.add(customPart);

        documentDescriptor.setBasePath(targetTestDir.getAbsolutePath());
        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        assertThrows(IllegalStateException.class, () -> documentDescriptorReportGenerator.generate(documentDescriptor));
    }

    @Test
    public void testCustomContentInlineTemplates() throws IOException {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/custom-content-inline");

        Map<String, String> inlineContent = new HashMap<>();
        inlineContent.put("title", "Inline Custom Title");
        inlineContent.put("body", "<p>Inline custom paragraph content.</p><section><title>Sub</title><p>Details</p></section>");

        DocumentPart customInlinePart = new DocumentPart("custom-inline", null, DocumentPartType.CUSTOM_CONTENT_1_0_0, Collections.emptyMap(), inlineContent);
        documentParts.add(customInlinePart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        documentDescriptorReportGenerator.generate(documentDescriptor);

        File generatedTopic = new File(targetReportDir, "parts/custom-inline/tpc_custom-content.dita");
        assertTrue(generatedTopic.exists(), "Generated inline DITA topic should exist");
        String topicContent = FileUtils.readFileToString(generatedTopic, StandardCharsets.UTF_8);
        assertTrue(topicContent.contains("<title>Inline Custom Title</title>"));
        assertTrue(topicContent.contains("<p>Inline custom paragraph content.</p><section><title>Sub</title><p>Details</p></section>"));

        File partBookmap = new File(targetReportDir, "parts/custom-inline/map_custom-inline.ditamap");
        assertTrue(partBookmap.exists(), "Part bookmap should exist");
        String partBookmapContent = FileUtils.readFileToString(partBookmap, StandardCharsets.UTF_8);
        assertTrue(partBookmapContent.contains("<chapter>"));
        assertTrue(partBookmapContent.contains("<topicref href=\"tpc_custom-content.dita\" />"));
    }

    @Test
    public void testCustomContentMutualExclusivityValidation() {
        File targetReportDir = new File("target/test-document-descriptor-report-generator/custom-content-both");
        Map<String, String> inlineContent = new HashMap<>();
        inlineContent.put("title", "Title");
        inlineContent.put("body", "<p>Body</p>");

        DocumentPart invalidPart = new DocumentPart("custom-both", null, DocumentPartType.CUSTOM_CONTENT_1_0_0,
                Collections.singletonMap("files", "[\"some/file.dita\"]"), inlineContent);
        documentParts.add(invalidPart);

        documentDescriptor.setDocumentParts(documentParts);
        documentDescriptor.setTargetDocumentDir(targetReportDir);
        documentDescriptor.setDocumentType(DocumentType.ANNEX);

        assertThrows(IllegalStateException.class, () -> documentDescriptorReportGenerator.generate(documentDescriptor));
    }

    @Test
    public void testLabelSvgsDrivenByPartsAndOptionalDocumentType() throws IOException {
        // 1. Document with null documentType and a vulnerability part succeeds and generates labels
        File targetNullDocType = new File("target/test-document-descriptor-report-generator/null-doc-type-vuln");
        DocumentDescriptor nullDocTypeDescriptor = new DocumentDescriptor();
        nullDocTypeDescriptor.setIdentifier("null-type-vuln");
        nullDocTypeDescriptor.setDocumentType(null);
        nullDocTypeDescriptor.setLanguage("en");
        nullDocTypeDescriptor.setTargetDocumentDir(targetNullDocType);
        nullDocTypeDescriptor.setParams(documentDescriptor.getParams());
        Map<String, String> vulnParams = new HashMap<>();
        vulnParams.put("securityPolicyFile", "security-policy-report.json");
        nullDocTypeDescriptor.setDocumentParts(Collections.singletonList(
                new DocumentPart("vuln", inventoryContexts, DocumentPartType.VULNERABILITY_REPORT_1_0_0, vulnParams)));

        documentDescriptorReportGenerator.generate(nullDocTypeDescriptor);
        assertTrue(new File(targetNullDocType, "parts/vuln/map_vuln.ditamap").exists());
        assertTrue(new File(targetNullDocType, "resources/svg/labels").exists(),
                "Labels should be generated for VULNERABILITY_REPORT_1_0_0 even when documentType is null");

        // 2. ANNEX document containing VULNERABILITY_REPORT_1_0_0 generates labels (part-driven)
        File targetAnnexWithVuln = new File("target/test-document-descriptor-report-generator/annex-with-vuln");
        DocumentDescriptor annexWithVuln = new DocumentDescriptor();
        annexWithVuln.setIdentifier("annex-vuln");
        annexWithVuln.setDocumentType(DocumentType.ANNEX);
        annexWithVuln.setLanguage("en");
        annexWithVuln.setTargetDocumentDir(targetAnnexWithVuln);
        annexWithVuln.setParams(documentDescriptor.getParams());
        annexWithVuln.setDocumentParts(Arrays.asList(
                new DocumentPart("vuln", inventoryContexts, DocumentPartType.VULNERABILITY_REPORT_1_0_0, vulnParams),
                new DocumentPart("annex", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap())));

        documentDescriptorReportGenerator.generate(annexWithVuln);
        assertTrue(new File(targetAnnexWithVuln, "resources/svg/labels").exists(),
                "Labels should be generated when VULNERABILITY_REPORT_1_0_0 is present even under ANNEX documentType");

        // Verify handler requiresAssessmentLabelSvgs() contract directly
        assertTrue(org.metaeffekt.core.document.report.DocumentPartHandlerRegistry.getHandler(DocumentPartType.CONTEXT_1_0_0).requiresAssessmentLabelSvgs());
        assertTrue(org.metaeffekt.core.document.report.DocumentPartHandlerRegistry.getHandler(DocumentPartType.EXPLOITABILITY_REPORT_1_0_0).requiresAssessmentLabelSvgs());
        assertTrue(org.metaeffekt.core.document.report.DocumentPartHandlerRegistry.getHandler(DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0_0).requiresAssessmentLabelSvgs());
        assertFalse(org.metaeffekt.core.document.report.DocumentPartHandlerRegistry.getHandler(DocumentPartType.VULNERABILITY_SUMMARY_PART_1_0_0).requiresAssessmentLabelSvgs());
        assertFalse(org.metaeffekt.core.document.report.DocumentPartHandlerRegistry.getHandler(DocumentPartType.NOTICE_1_0_0).requiresAssessmentLabelSvgs());

        // 3. VULNERABILITY_REPORT document containing only ANNEX_1_0_0 does NOT generate labels
        File targetVulnDocOnlyAnnex = new File("target/test-document-descriptor-report-generator/vuln-doc-only-annex");
        DocumentDescriptor vulnDocOnlyAnnex = new DocumentDescriptor();
        vulnDocOnlyAnnex.setIdentifier("vuln-only-annex");
        vulnDocOnlyAnnex.setDocumentType(DocumentType.VULNERABILITY_REPORT);
        vulnDocOnlyAnnex.setLanguage("en");
        vulnDocOnlyAnnex.setTargetDocumentDir(targetVulnDocOnlyAnnex);
        vulnDocOnlyAnnex.setParams(documentDescriptor.getParams());
        vulnDocOnlyAnnex.setDocumentParts(Collections.singletonList(
                new DocumentPart("annex", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap())));

        documentDescriptorReportGenerator.generate(vulnDocOnlyAnnex);
        assertFalse(new File(targetVulnDocOnlyAnnex, "resources/svg/labels").exists(),
                "Labels should not be generated when no part requires assessment labels");
    }

    @Test
    public void testRootBookMapDefaultsAndParameters() throws IOException {
        // 1. Default behavior: static filename document.ditamap, TOC enabled, glossary enabled with language interpolation
        File targetDefault = new File("target/test-document-descriptor-report-generator/root-bookmap-default");
        DocumentDescriptor defaultDescriptor = new DocumentDescriptor();
        defaultDescriptor.setIdentifier("my-report-01");
        defaultDescriptor.setLanguage("en");
        defaultDescriptor.setTargetDocumentDir(targetDefault);
        defaultDescriptor.setParams(new HashMap<>(documentDescriptor.getParams()));
        defaultDescriptor.setDocumentParts(Collections.singletonList(
                new DocumentPart("annex", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap())));

        documentDescriptorReportGenerator.generate(defaultDescriptor);

        File rootBookMap = new File(targetDefault, DocumentDescriptorReport.ROOT_BOOKMAP_FILENAME);
        assertTrue(rootBookMap.exists(), "Expected root bookmap document.ditamap to exist");
        String defaultXml = FileUtils.readFileToString(rootBookMap, StandardCharsets.UTF_8);

        assertTrue(defaultXml.contains("<bookmap id=\"document\" xml:lang=\"en\">"));
        assertTrue(defaultXml.contains("<ph>${product.name} ${product.version}</ph>"));
        assertTrue(defaultXml.contains("<category>${document.name}</category>"));
        assertTrue(defaultXml.contains("<bookpartno>${document.id}</bookpartno>"));
        assertTrue(defaultXml.contains("<year>${document.copyright.year}</year>"));
        assertTrue(defaultXml.contains("<organization>${organization.name}</organization>"));
        assertTrue(defaultXml.contains("<frontmatter>"));
        assertTrue(defaultXml.contains("<toc/>"));
        assertTrue(defaultXml.contains("<topicref href=\"map_my-report-01-document.ditamap\" format=\"ditamap\" />"));
        assertTrue(defaultXml.contains("<backmatter>"));
        assertTrue(defaultXml.contains("<topicref format=\"ditamap\" href=\"glossary/en/gmap_glossary.ditamap\" />"));

        // Verify ordering: title -> bookmeta -> frontmatter -> document ditamap -> backmatter
        int titleIdx = defaultXml.indexOf("<title>");
        int bookmetaIdx = defaultXml.indexOf("<bookmeta>");
        int frontmatterIdx = defaultXml.indexOf("<frontmatter>");
        int docRefIdx = defaultXml.indexOf("map_my-report-01-document.ditamap");
        int backmatterIdx = defaultXml.indexOf("<backmatter>");
        assertTrue(titleIdx < bookmetaIdx && bookmetaIdx < frontmatterIdx
                && frontmatterIdx < docRefIdx && docRefIdx < backmatterIdx);

        // 2. German language + custom glossaryPath with ${language} placeholder + explicit metadata params
        File targetCustom = new File("target/test-document-descriptor-report-generator/root-bookmap-custom");
        Map<String, String> customParams = new HashMap<>(documentDescriptor.getParams());
        customParams.put(DocumentDescriptorReport.PARAM_GLOSSARY_PATH, "custom/glossary/${language}/gmap_custom.ditamap");
        customParams.put("product.name", "Widget & Co");
        customParams.put("product.version", "2.1.0");
        customParams.put("document.name", "Security Report");
        customParams.put("document.id", "DOC-42");
        customParams.put("document.copyright.year", "2026");
        customParams.put("organization.name", "Example Org");

        DocumentDescriptor customDescriptor = new DocumentDescriptor();
        customDescriptor.setIdentifier("de-report");
        customDescriptor.setLanguage("de");
        customDescriptor.setTargetDocumentDir(targetCustom);
        customDescriptor.setParams(customParams);
        customDescriptor.setDocumentParts(Collections.singletonList(
                new DocumentPart("annex", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap())));

        documentDescriptorReportGenerator.generate(customDescriptor);

        String customXml = FileUtils.readFileToString(
                new File(targetCustom, DocumentDescriptorReport.ROOT_BOOKMAP_FILENAME), StandardCharsets.UTF_8);
        assertTrue(customXml.contains("<bookmap id=\"document\" xml:lang=\"de\">"));
        assertTrue(customXml.contains("<ph>Widget &amp; Co 2.1.0</ph>"));
        assertTrue(customXml.contains("<category>Security Report</category>"));
        assertTrue(customXml.contains("<bookpartno>DOC-42</bookpartno>"));
        assertTrue(customXml.contains("<year>2026</year>"));
        assertTrue(customXml.contains("<organization>Example Org</organization>"));
        assertTrue(customXml.contains("<topicref format=\"ditamap\" href=\"custom/glossary/de/gmap_custom.ditamap\" />"));

        // 3. Disable both TOC and glossary via enableToc=false and enableGlossary=false
        File targetDisabled = new File("target/test-document-descriptor-report-generator/root-bookmap-disabled");
        Map<String, String> disabledParams = new HashMap<>(documentDescriptor.getParams());
        disabledParams.put(DocumentDescriptorReport.PARAM_ENABLE_TOC, "false");
        disabledParams.put(DocumentDescriptorReport.PARAM_ENABLE_GLOSSARY, "false");

        DocumentDescriptor disabledDescriptor = new DocumentDescriptor();
        disabledDescriptor.setIdentifier("minimal-doc");
        disabledDescriptor.setLanguage("en");
        disabledDescriptor.setTargetDocumentDir(targetDisabled);
        disabledDescriptor.setParams(disabledParams);
        disabledDescriptor.setDocumentParts(Collections.singletonList(
                new DocumentPart("annex", inventoryContexts, DocumentPartType.ANNEX_1_0_0, Collections.emptyMap())));

        documentDescriptorReportGenerator.generate(disabledDescriptor);

        String disabledXml = FileUtils.readFileToString(
                new File(targetDisabled, DocumentDescriptorReport.ROOT_BOOKMAP_FILENAME), StandardCharsets.UTF_8);
        assertFalse(disabledXml.contains("<frontmatter>"), "Frontmatter should be omitted when enableToc=false");
        assertFalse(disabledXml.contains("<toc/>"), "TOC should be omitted when enableToc=false");
        assertFalse(disabledXml.contains("<backmatter>"), "Backmatter should be omitted when enableGlossary=false");
        assertFalse(disabledXml.contains("<glossarylist>"), "Glossary should be omitted when enableGlossary=false");
        assertTrue(disabledXml.contains("<topicref href=\"map_minimal-doc-document.ditamap\" format=\"ditamap\" />"));
    }


    public void cleanUpTargetTestDir() throws IOException {
        if (targetTestDir.exists()) {
            FileUtils.deleteDirectory(targetTestDir);
        }
        if (targetTestDir.mkdirs()) {
            log.info("Created target report dir: {}", targetTestDir);
        }
    }
}
