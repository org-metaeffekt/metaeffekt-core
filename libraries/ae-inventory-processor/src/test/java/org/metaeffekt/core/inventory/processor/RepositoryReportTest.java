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
package org.metaeffekt.core.inventory.processor;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.metaeffekt.core.inventory.InventoryUtils;
import org.metaeffekt.core.inventory.processor.model.Inventory;
import org.metaeffekt.core.inventory.processor.model.LicenseData;
import org.metaeffekt.core.inventory.processor.model.PatternArtifactFilter;
import org.metaeffekt.core.inventory.processor.reader.InventoryReader;
import org.metaeffekt.core.inventory.processor.report.InventoryReport;
import org.metaeffekt.core.inventory.processor.report.ReportContext;
import org.metaeffekt.core.inventory.processor.report.configuration.CentralSecurityPolicyConfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.csp.CspReportConfiguration;
import org.metaeffekt.core.inventory.processor.report.configuration.ReportConfigurationParameters;
import org.metaeffekt.core.inventory.processor.writer.InventoryWriter;
import org.metaeffekt.core.util.FileUtils;
import org.springframework.util.AntPathMatcher;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RepositoryReportTest {

    private static final File INVENTORY_DIR = new File("src/test/resources/test-inventory-01");
    private static final String INVENTORY_INCLUDES = "*.xls";
    private static final String LICENSES_PATH = "licenses";
    private static final String COMPONENTS_PATH = "components";

    public static final String UTF_8 = "UTF-8";

    @Test
    public void testStringEscaping() {

        InventoryReport inventoryReport = new InventoryReport();

        Assertions.assertEquals("this&amp;that.&#8203;those-&#8203;these_&#8203;which",
                inventoryReport.xmlEscapeArtifactId("this&that.those-these_which"));

        Assertions.assertEquals("this#&#8203;that",
                inventoryReport.xmlEscapeArtifactId("this#that"));

        Assertions.assertEquals("&nbsp;", InventoryReport.xmlEscapeArtifactId(null));
    }

    @Test
    public void testComponentPatterns() throws IOException {
        File inventoryFile = new File(INVENTORY_DIR, "artifact-inventory-01.xls");
        Inventory inventory = new InventoryReader().readInventory(inventoryFile);

        Assertions.assertNotNull(inventory.getComponentPatternData());
        Assertions.assertEquals(6, inventory.getComponentPatternData().size());

        Assertions.assertEquals("org/metaeffekt/core/**/*-org/metaeffekt/core Classes-metaeffekt Core-0.21.0-org/metaeffekt.core/Inventory.class-ABBBCBBASBANSB", inventory.getComponentPatternData().get(0).deriveQualifier());
        Assertions.assertEquals("org/metaeffekt/core/**/*::metaeffekt Core:org/metaeffekt/core Classes::0.21.0::org/metaeffekt.core/Inventory.class:ABBBCBBASBANSB", inventory.getComponentPatternData().get(0).createCompareStringRepresentation());

        File targetFile = new File("target/test-inventory.xls");
        new InventoryWriter().writeInventory(inventory, targetFile);
    }

    @Test
    public void testAntPatternMatcher() {
        String path = "/spring-boot-example/documentation/spring-boot-war/target/bomscan/spring-boot-sample-war-1.5.4.RELEASE-war/org/springframework/boot/loader/LaunchedURLClassLoader.class";
        AntPathMatcher matcher = new AntPathMatcher();
        Assertions.assertTrue(matcher.match("/**/org/springframework/boot/loader/**/*", path));
    }

    @Test
    public void testCreateTestReport002() throws Exception {
        final File inventoryDir = new File("src/test/resources/test-inventory-02");
        final File reportDir = new File("target/test-inventory-02");

        InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .inventoryBomReportEnabled(true)
                .build());

        configureAndCreateReport(inventoryDir, "*.xls",
                inventoryDir, "*.xls",
                reportDir, report);

        // read package report (effective)
        File packageReportEffectiveFile = new File(reportDir, "report/tpc_inventory-package-report-effective.dita");
        String packageReportEffective = FileUtils.readFileToString(packageReportEffectiveFile, FileUtils.ENCODING_UTF_8);

        // check links from package report
        Assertions.assertTrue(
                packageReportEffective.contains
                        ("<xref href=\"tpc_inventory-license-usage.dita#tpc_effective_license_gnu-general-public-license-3.0\""),
                "Expecting references to license chapter."
                );

        // read license overview
        File licenseOverviewFile = new File(reportDir, "report/tpc_inventory-licenses-effective.dita");
        String licenseOverview = FileUtils.readFileToString(licenseOverviewFile, FileUtils.ENCODING_UTF_8);
        Assertions.assertFalse(licenseOverview.contains("<codeph>0</codeph>"), "All artifacts counts must be greater than 0.");

        // read/write inventory
        Inventory inventory = InventoryUtils.readInventory(inventoryDir, "*.xls");
        new InventoryWriter().writeInventory(inventory, new File(reportDir, "output_artifact-inventory.xls"));

        // read rewritten
        Inventory rereadInventory = new InventoryReader().readInventory(new File(reportDir, "output_artifact-inventory.xls"));

        // check selected data in reread inventory
        Assertions.assertEquals("GPL-2.0", rereadInventory.
                findMatchingLicenseData("GNU General Public License 2.0").get(LicenseData.Attribute.ID));
    }

    @Test
    public void testCreateTestReport002_ILD_DE() throws Exception {
        final File inventoryDir = new File("src/test/resources/test-inventory-02");
        final File reportDir = new File("target/test-inventory-02_ILD_DE");

        final InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .assetBomReportEnabled(true)
                .assessmentReportEnabled(false)
                .inventoryBomReportEnabled(false)
                .inventoryDiffReportEnabled(false)
                .inventoryVulnerabilityReportEnabled(false)
                .inventoryVulnerabilityStatisticsReportEnabled(false)
                .inventoryVulnerabilityReportSummaryEnabled(false)
                .reportLanguage("de")
                .failOnUnknown(false)
                .failOnUnknownVersion(false)
                .build());

        prepareReport(inventoryDir, "*.xls*", inventoryDir, "*.xls", reportDir, report);

        report.createReport();

        // read/write inventory
        Inventory inventory = InventoryUtils.readInventory(inventoryDir, "*.xls");
        new InventoryWriter().writeInventory(inventory, new File(reportDir, "output_artifact-inventory.xls"));

        // read rewritten
        Inventory rereadInventory = new InventoryReader().readInventory(new File(reportDir, "output_artifact-inventory.xls"));

        // check selected data in reread inventory
        Assertions.assertEquals("GPL-2.0", rereadInventory.
                findMatchingLicenseData("GNU General Public License 2.0").get(LicenseData.Attribute.ID));
    }

    @Test
    public void testCreateTestReport004() throws Exception {
        File target = new File("target/test-inventory-04");
        target.mkdirs();

        // copy bookmap to enable PDF generation testing
        FileUtils.copyFileToDirectory(new File("src/test/resources/test-inventory-01/bm_test.ditamap"), target);

        File inventoryDir = new File("src/test/resources/test-inventory-04");
        String inventoryIncludes = INVENTORY_INCLUDES;

        InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .failOnUnknown(false)
                .failOnUnknownVersion(false)
                .failOnMissingLicenseFile(false)
                .build());

        report.setReportContext(new ReportContext("test", "Test", "Test Context"));

        report.setReferenceInventoryDir(inventoryDir);
        report.setReferenceInventoryIncludes(inventoryIncludes);
        report.setReferenceLicensesDir(LICENSES_PATH);
        report.setReferenceComponentsDir(COMPONENTS_PATH);

        report.setInventory(InventoryUtils.readInventory(inventoryDir, inventoryIncludes));

        PatternArtifactFilter artifactFilter = new PatternArtifactFilter();
        artifactFilter.addIncludePattern("^org\\.metaeffekt\\..*$:*");
        report.setArtifactFilter(artifactFilter);

        File targetReportPath = new File(target, "report");
        targetReportPath.mkdirs();

        final File targetLicensesDir = new File(target, "licenses");
        final File targetComponentsDir = new File(target, "components");
        report.setTargetLicensesDir(targetLicensesDir);
        report.setTargetComponentsDir(targetComponentsDir);
        report.setTargetReportDir(targetReportPath);

        final boolean valid = report.createReport();
        assertTrue(valid);

        // generate PDF using the following command from terminal:
        // 'mvn initialize -Pgenerate-dita -Dphase.inventory.check=DISABLED -Ddita.source.dir=target/test-inventory-04'
    }

    @Test
    public void testCreateTestReport005() throws IOException {
        File inventoryDir = new File("src/test/resources/test-inventory-05/");
        String inventoryIncludes = INVENTORY_INCLUDES;

        InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .reportLanguage("en")
                .failOnMissingLicense(false)
                .failOnUnknown(false)
                .failOnUnknownVersion(false)
                .build());

        report.setReportContext(new ReportContext("test", "Test", "Test Context"));

        report.setReferenceInventoryDir(inventoryDir);
        report.setReferenceInventoryIncludes(inventoryIncludes);
        report.setReferenceLicensesDir(LICENSES_PATH);
        report.setReferenceComponentsDir(COMPONENTS_PATH);
        report.setInventory(InventoryUtils.readInventory(inventoryDir, inventoryIncludes));

        PatternArtifactFilter artifactFilter = new PatternArtifactFilter();
        artifactFilter.addIncludePattern("^org\\.metaeffekt\\..*$:*");
        report.setArtifactFilter(artifactFilter);

        File target = new File("target/test-inventory-05");
        target.mkdirs();

        File targetReportPath = new File(target, "report");
        targetReportPath.mkdirs();

        File licenseReport = new File(targetReportPath, "tpc_inventory-licenses.dita");
        File componentReport = new File(targetReportPath, "tpc_inventory-component-report.dita");
        File noticeReport = new File(targetReportPath, "tpc_inventory-component-license-details.dita");
        File artifactReport = new File(targetReportPath, "tpc_inventory-artifact-report.dita");

        report.setTargetLicensesDir(new File("licenses"));
        report.setTargetComponentsDir(new File("components"));
        report.setTargetReportDir(targetReportPath);

        final boolean valid = report.createReport();

        // copy bookmap
        FileUtils.copyFileToDirectory(new File("src/test/resources/test-inventory-05/bm_test.ditamap"), target);

        // generate PDF using the following command from terminal:
        // 'mvn initialize -Pgenerate-dita -Dphase.inventory.check=DISABLED -Ddita.source.dir=target/test-inventory-05'
    }

    @Test
    public void testCreateTestReportCertMetaData() throws Exception {
        final File inventoryDir = new File("src/test/resources/test-inventory-cert");
        final File reportDir = new File("target/test-inventory-cert");

        final InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .assessmentReportEnabled(false)
                .inventoryBomReportEnabled(false)
                .inventoryDiffReportEnabled(false)
                .inventoryVulnerabilityReportEnabled(false)
                .inventoryVulnerabilityReportSummaryEnabled(false)
                .assetBomReportEnabled(false)
                .build());

        configureAndCreateReport(inventoryDir, "*.xls", inventoryDir, "*.xls", reportDir, new InventoryReport());

        // put asserts here


    }

    private boolean configureAndCreateReport(File inventoryDir, String inventoryIncludes,
                                             File referenceInventoryDir, String referenceInventoryIncludes,
                                             File reportTarget, InventoryReport report) throws Exception {

        prepareReport(inventoryDir, inventoryIncludes,
                referenceInventoryDir, referenceInventoryIncludes,
                reportTarget, report);

        return report.createReport();
    }

    private void prepareReport(File inventoryDir, String inventoryIncludes,
                               File referenceInventoryDir, String referenceInventoryIncludes,
                               File reportTarget, InventoryReport report) throws IOException {
        report.setReportContext(new ReportContext("test", "Test", "Test Context"));

        report.setReferenceInventoryDir(referenceInventoryDir);
        report.setReferenceInventoryIncludes(referenceInventoryIncludes);

        report.setReferenceLicensesDir(new File(inventoryDir, "licenses").getAbsolutePath());
        report.setReferenceComponentsDir(new File(inventoryDir, "components").getAbsolutePath());

        report.setInventory(InventoryUtils.readInventory(inventoryDir, inventoryIncludes));

        report.setTargetReportDir(new File(reportTarget, "report"));

        final CentralSecurityPolicyConfiguration securityPolicy = report.getSecurityPolicy();
        securityPolicy.getAssessment().setInsignificantThreshold(7);
        securityPolicy.getFilter().getVulnerability().setCvssScore("[{\"min\": 0}]");
        securityPolicy.getFilter().getAdvisory().setTypes("[\"alert\", \"notice\"]");
        securityPolicy.getReport().setVulnerabilityStatusMapper(CspReportConfiguration.VULNERABILITY_STATUS_DISPLAY_MAPPER_ABSTRACTED);

        reportTarget.mkdirs();

        final File targetLicensesDir = new File(reportTarget, "licenses");
        final File targetComponentsDir = new File(reportTarget, "components");
        report.setTargetLicensesDir(targetLicensesDir);
        report.setTargetComponentsDir(targetComponentsDir);

        report.setTargetInventoryDir(reportTarget);
        report.setTargetInventoryPath("result.xls");
    }

    @Disabled
    @Test
    public void testCreateTestReport_External() throws Exception {
        final File inventoryDir = new File("<source>");
        final File reportDir = new File("<target>");

        InventoryReport report = new InventoryReport(ReportConfigurationParameters.builder()
                .reportLanguage("en")
                .inventoryVulnerabilityStatisticsReportEnabled(true)
                .inventoryVulnerabilityReportSummaryEnabled(true)
                .inventoryVulnerabilityReportEnabled(true)
                .hidePriorityInformation(false)
                .build());

        configureAndCreateReport(inventoryDir, "*.xls",
                null, null,
                reportDir, report);
    }

    @Test
    public void xmlEscapeDateStringTest() {
        final InventoryReport report = new InventoryReport();
        Assertions.assertEquals("2020-20-20", InventoryReport.xmlEscapeDate("2020-20-20"));
    }

}
