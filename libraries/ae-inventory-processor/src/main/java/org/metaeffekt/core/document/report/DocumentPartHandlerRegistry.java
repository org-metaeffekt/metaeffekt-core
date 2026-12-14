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

import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.DocumentPartType;
import org.metaeffekt.core.document.model.PartPresetRegistry;
import org.metaeffekt.core.inventory.processor.report.configuration.ReportConfigurationParameters;
import org.metaeffekt.core.util.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Central registry mapping every versioned {@link DocumentPartType} to its {@link DocumentPartHandler}.
 * <p>
 * Verifies at class initialization time that every {@link DocumentPartType} enum constant has a registered handler.
 */
public final class DocumentPartHandlerRegistry {

    private static final Map<DocumentPartType, DocumentPartHandler> HANDLERS;

    static {
        Map<DocumentPartType, DocumentPartHandler> handlers = new EnumMap<>(DocumentPartType.class);

        handlers.put(DocumentPartType.ANNEX_1_0_0, new AnnexV1Handler());
        handlers.put(DocumentPartType.INITIAL_LICENSE_DOCUMENTATION_1_0_0, new InitialLicenseDocumentationV1Handler());
        handlers.put(DocumentPartType.LICENSE_DOCUMENTATION_1_0_0, new LicenseDocumentationV1Handler());
        handlers.put(DocumentPartType.VULNERABILITY_REPORT_1_0_0, new VulnerabilityReportV1Handler());
        handlers.put(DocumentPartType.EXPLOITABILITY_REPORT_1_0_0, new ExploitabilityReportV1Handler());
        handlers.put(DocumentPartType.VULNERABILITY_STATISTICS_REPORT_1_0_0, new VulnerabilityStatisticsReportV1Handler());
        handlers.put(DocumentPartType.EXPLOITABILITY_STATISTICS_REPORT_1_0_0, new ExploitabilityStatisticsReportV1Handler());
        handlers.put(DocumentPartType.VULNERABILITY_SUMMARY_PART_1_0_0, new VulnerabilitySummaryPartV1Handler());
        handlers.put(DocumentPartType.VULNERABILITY_SUMMARY_REPORT_1_0_0, new VulnerabilitySummaryReportV1Handler());
        handlers.put(DocumentPartType.CONTEXT_1_0_0, new ContextV1Handler());
        handlers.put(DocumentPartType.PURPOSE_1_0_0, new PurposeV1Handler());
        handlers.put(DocumentPartType.NOTICE_1_0_0, new NoticeV1Handler());
        handlers.put(DocumentPartType.CUSTOM_CONTENT_1_0_0, new CustomContentV1Handler());

        for (DocumentPartType type : DocumentPartType.values()) {
            if (!handlers.containsKey(type)) {
                throw new IllegalStateException("No DocumentPartHandler registered for DocumentPartType: " + type);
            }
        }

        HANDLERS = Collections.unmodifiableMap(handlers);
    }

    private DocumentPartHandlerRegistry() {
    }

    public static DocumentPartHandler getHandler(DocumentPartType partType) {
        if (partType == null) {
            throw new IllegalStateException("DocumentPartType must not be null.");
        }
        DocumentPartHandler handler = HANDLERS.get(partType);
        if (handler == null) {
            throw new IllegalStateException("No DocumentPartHandler registered for DocumentPartType: " + partType);
        }
        return handler;
    }

    public static class AnnexV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryBomReportEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "inventory-report.properties";
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_ANNEX_BOOKMAP;
        }
    }

    public static class InitialLicenseDocumentationV1Handler implements DocumentPartHandler {
        @Override
        public void validatePart(DocumentPart part) {
            if (part.getInventoryContexts() != null && part.getInventoryContexts().size() > 1) {
                throw new IllegalStateException("The part '" + part.getDocumentPartType() + "' currently does not support multiple input inventories.");
            }
        }

        @Override
        public boolean preserveMultiAssetContext() {
            return true;
        }

        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.assetBomReportEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "asset-report.properties";
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_INITIAL_LICENSE_DOCUMENTATION_BOOKMAP;
        }
    }

    public static class LicenseDocumentationV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryBomReportEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "inventory-report.properties";
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_LICENSE_DOCUMENTATION_BOOKMAP;
        }
    }

    public static class VulnerabilityReportV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryVulnerabilityReportEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "vulnerability-report.properties";
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_VULNERABILITY_REPORT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class ExploitabilityReportV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryExploitabilityReportEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "vulnerability-report.properties";
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_EXPLOITABILITY_REPORT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class VulnerabilityStatisticsReportV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryVulnerabilityStatisticsReportEnabled(true);
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_VULNERABILITY_STATISTICS_REPORT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class ExploitabilityStatisticsReportV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryExploitabilityStatisticsReportEnabled(true);
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_EXPLOITABILITY_STATISTICS_REPORT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class VulnerabilitySummaryPartV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.inventoryVulnerabilityReportSummaryEnabled(true);
        }

        @Override
        public String getPropertiesFilename() {
            return "vulnerability-summary.properties";
        }
    }

    public static class VulnerabilitySummaryReportV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.assessmentReportEnabled(true);
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_VULNERABILITY_SUMMARY_REPORT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class ContextV1Handler implements DocumentPartHandler {
        @Override
        public boolean supportsInventorylessReport() {
            return true;
        }

        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.documentContextEnabled(true);
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_CONTEXT_BOOKMAP;
        }

        @Override
        public boolean requiresAssessmentLabelSvgs() {
            return true;
        }
    }

    public static class PurposeV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.documentPurposeEnabled(true);
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_PURPOSE_BOOKMAP;
        }
    }

    public static class NoticeV1Handler implements DocumentPartHandler {
        @Override
        public void configureReport(DocumentPart part, DocumentDescriptor descriptor, Map<String, String> mergedParams,
                                    ReportConfigurationParameters.ReportConfigurationParametersBuilder builder) {
            builder.documentNoticeEnabled(true);
        }
    }

    public static class CustomContentV1Handler implements DocumentPartHandler {
        @Override
        public void validatePart(DocumentPart part) {
            String filesParam = part.getParams() != null ? part.getParams().get(PartPresetRegistry.CUSTOM_CONTENT_FILES) : null;
            boolean hasFiles = filesParam != null;
            boolean hasContent = part.getContent() != null && !part.getContent().isEmpty();
            if (hasFiles && hasContent) {
                throw new IllegalStateException("The part '" + part.getIdentifier() + "' of type '" + part.getDocumentPartType() + "' must specify either parameter 'files' or 'content', not both.");
            }
            if (!hasFiles && !hasContent) {
                throw new IllegalStateException("The part '" + part.getIdentifier() + "' of type '" + part.getDocumentPartType() + "' must specify either parameter 'files' or 'content'.");
            }
            if (hasFiles) {
                DocumentPart.parseCustomContentFiles(filesParam, part.getIdentifier());
            }
            if (hasContent) {
                String title = part.getContent().get("title");
                String body = part.getContent().get("body");
                if (title == null || title.trim().isEmpty()) {
                    throw new IllegalStateException("The part '" + part.getIdentifier() + "' of type '" + part.getDocumentPartType() + "' must specify a non-empty 'title' in 'content'.");
                }
                if (body == null || body.trim().isEmpty()) {
                    throw new IllegalStateException("The part '" + part.getIdentifier() + "' of type '" + part.getDocumentPartType() + "' must specify a non-empty 'body' in 'content'.");
                }
            }
        }

        @Override
        public void validateInDescriptor(DocumentPart part, DocumentDescriptor descriptor) {
            for (String filePath : part.getCustomContentFiles()) {
                String resolvedPath = DocumentDescriptorReportGenerator.resolveAgainstBasePath(filePath, descriptor.getBasePath());
                File resolvedFile = resolvedPath != null ? new File(resolvedPath) : null;
                if (resolvedFile == null || !resolvedFile.exists() || !resolvedFile.isFile()) {
                    throw new IllegalStateException("Referenced custom content file does not exist: " + filePath);
                }
            }
        }

        @Override
        public boolean skipAssetDerivation() {
            return true;
        }

        @Override
        public boolean handleCustomGeneration(DocumentPart part, DocumentDescriptor descriptor) throws IOException {
            File targetPartDir = new File(new File(descriptor.getTargetDocumentDir(), "parts"), part.getIdentifier());
            if (!targetPartDir.exists() && !targetPartDir.mkdirs()) {
                throw new IOException("Failed to create directory: " + targetPartDir.getAbsolutePath());
            }
            for (String filePath : part.getCustomContentFiles()) {
                String resolvedPath = DocumentDescriptorReportGenerator.resolveAgainstBasePath(filePath, descriptor.getBasePath());
                File sourceFile = new File(resolvedPath);
                File targetFile = new File(targetPartDir, sourceFile.getName());
                FileUtils.copyFile(sourceFile, targetFile);
            }
            return true;
        }

        @Override
        public String getDefaultBookMapTemplateGroup() {
            return DocumentDescriptorReport.TEMPLATE_GROUP_CUSTOM_CONTENT_BOOKMAP;
        }

        @Override
        public void beforeDefaultBookMap(DocumentPart part, DocumentDescriptor descriptor, DocumentDescriptorReport report) throws IOException {
            if (part.getContent() != null && !part.getContent().isEmpty()) {
                report.produceCustomContentTopic(descriptor, part);
            }
        }
    }
}
