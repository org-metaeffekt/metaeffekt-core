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

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.metaeffekt.core.document.model.DocumentDescriptor;
import org.metaeffekt.core.document.model.DocumentPart;
import org.metaeffekt.core.document.model.PartPreset;
import org.metaeffekt.core.document.model.PartPresetRegistry;
import org.metaeffekt.core.inventory.processor.model.AssetMetaData;
import org.metaeffekt.core.inventory.processor.model.InventoryContext;
import org.metaeffekt.core.inventory.processor.report.ReportUtils;
import org.metaeffekt.core.util.FileUtils;
import org.metaeffekt.core.util.PropertiesUtils;
import org.metaeffekt.core.util.RegExUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.*;

/**
 * Class responsible for generating reports for document descriptors. It facilitates the creation of a DITA BookMap
 * and other report-related tasks by integrating with the Velocity templating engine.
 * <p>
 * This class manages the process of applying inventory context information to Velocity templates and producing final
 * reports (typically in DITA format). It reads template resources from the classpath, applies necessary context data,
 * and outputs the results to the specified target directory.
 * </p>
 *
 * @see DocumentDescriptor
 * @see InventoryContext
 * @see org.apache.velocity.Template
 */
@Slf4j
@Getter
@Setter
public class DocumentDescriptorReport {

    /**
     * The target path where to produce the reports.
     */
    private File targetReportDir;

    private static final String SEPARATOR_SLASH = "/";
    private static final String PATTERN_ANY_VT = "**/*.vt";
    private static final String TEMPLATES_BASE_DIR = "/META-INF/templates";
    private static final String TEMPLATES_GENERIC_BASE_DIR = TEMPLATES_BASE_DIR + SEPARATOR_SLASH + "_generic";
    private static final String TEMPLATES_BOOKMAPS_BASE_DIR = TEMPLATES_BASE_DIR + SEPARATOR_SLASH + "bookmaps";

    public static final String TEMPLATE_GROUP_DOCUMENT_BOOKMAP = "document-bookmap";
    public static final String TEMPLATE_GROUP_ROOT_BOOKMAP = "root-bookmap";
    public static final String ROOT_BOOKMAP_FILENAME = "document.ditamap";
    public static final String PARAM_ENABLE_TOC = "enableToc";
    public static final String PARAM_ENABLE_GLOSSARY = "enableGlossary";
    public static final String PARAM_GLOSSARY_PATH = "glossaryPath";
    public static final String DEFAULT_GLOSSARY_PATH_TEMPLATE = "glossary/${language}/gmap_glossary.ditamap";
    public static final String TEMPLATE_GROUP_CONTEXT_BOOKMAP = "context-bookmap";
    public static final String TEMPLATE_GROUP_PURPOSE_BOOKMAP = "purpose-bookmap";
    public static final String TEMPLATE_GROUP_ANNEX_BOOKMAP = "annex-bookmap";
    public static final String TEMPLATE_GROUP_INITIAL_LICENSE_DOCUMENTATION_BOOKMAP = "initial-license-documentation-bookmap";
    public static final String TEMPLATE_GROUP_LICENSE_DOCUMENTATION_BOOKMAP = "license-documentation-bookmap";
    public static final String TEMPLATE_GROUP_VULNERABILITY_REPORT_BOOKMAP = "vulnerability-report-bookmap";
    public static final String TEMPLATE_GROUP_EXPLOITABILITY_REPORT_BOOKMAP = "exploitability-report-bookmap";
    public static final String TEMPLATE_GROUP_VULNERABILITY_STATISTICS_REPORT_BOOKMAP = "vulnerability-statistics-bookmap";
    public static final String TEMPLATE_GROUP_EXPLOITABILITY_STATISTICS_REPORT_BOOKMAP = "exploitability-statistics-bookmap";
    public static final String TEMPLATE_GROUP_VULNERABILITY_SUMMARY_REPORT_BOOKMAP = "vulnerability-summary-bookmap";
    public static final String TEMPLATE_GROUP_CUSTOM_CONTENT_BOOKMAP = "custom-content-bookmap";
    public static final String TEMPLATE_GROUP_PRESET_BOOKMAP = "preset-bookmap";

    /**
     * Creates a report based on the given DocumentDescriptor. This method will generate a DITA BookMap and other reports
     * using the template specified in the report generation process.
     *
     * @param documentDescriptor the descriptor containing document-specific information for the report generation
     * @throws IOException if there is an error reading or writing report files
     */
    protected void createPartBookMap(DocumentDescriptor documentDescriptor) throws IOException {
        for (DocumentPart documentPart : documentDescriptor.getDocumentParts()) {
            DocumentPartHandler handler = DocumentPartHandlerRegistry.getHandler(documentPart.getDocumentPartType());
            PartPreset partPreset = PartPresetRegistry.getPreset(documentPart.getDocumentPartType(), documentPart.getPreset());
            if (partPreset != null && partPreset.hasBookMapTopics()) {
                writePresetBookMap(documentDescriptor, documentPart, new DocumentDescriptorReportAdapters(), partPreset);
                continue;
            }
            String defaultTemplateGroup = handler.getDefaultBookMapTemplateGroup();
            if (defaultTemplateGroup != null) {
                handler.beforeDefaultBookMap(documentPart, documentDescriptor, this);
                writeReports(documentDescriptor, documentPart, new DocumentDescriptorReportAdapters(), defaultTemplateGroup);
            }
        }
    }

    void produceCustomContentTopic(DocumentDescriptor documentDescriptor, DocumentPart documentPart) throws IOException {
        String templateResourcePath = TEMPLATES_BASE_DIR + SEPARATOR_SLASH + "custom-content" + SEPARATOR_SLASH + "tpc_custom-content.dita.vt";
        File targetFile = new File(new File(new File(this.targetReportDir, "parts"), documentPart.getIdentifier()), "tpc_custom-content.dita");
        produceDita(documentDescriptor, documentPart, new DocumentDescriptorReportAdapters(), templateResourcePath, targetFile);
    }

    /**
     * Writes a preset-driven DITA BookMap for a document part whose selected {@link PartPreset} defines
     * explicit topic selection and ordering.
     */
    protected void writePresetBookMap(DocumentDescriptor documentDescriptor, DocumentPart documentPart,
                                      DocumentDescriptorReportAdapters adapters, PartPreset preset)
            throws IOException {
        addPropertiesToAdapter(documentDescriptor, adapters);

        File targetDir = new File(new File(this.targetReportDir, "parts"), documentPart.getIdentifier());
        File targetFile = new File(targetDir, "map_" + documentPart.getIdentifier() + ".ditamap");

        String templateResourcePath = TEMPLATES_BOOKMAPS_BASE_DIR + SEPARATOR_SLASH
                + TEMPLATE_GROUP_PRESET_BOOKMAP + SEPARATOR_SLASH + "map_preset.ditamap.vt";

        Map<String, Object> extraContext = new HashMap<>();
        extraContext.put("bookMapId", "map_" + documentPart.getIdentifier());
        extraContext.put("bookMapTopics", preset.getBookMapTopics());

        produceDita(documentDescriptor, documentPart, adapters, templateResourcePath, targetFile, extraContext);
    }

    /**
     * Creates intermediate bookmaps for parts that were split (have a parentIdentifier).
     */
    protected void createIntermediateBookMaps(DocumentDescriptor documentDescriptor) throws IOException {
        Map<String, List<DocumentPart>> groupedParts = new LinkedHashMap<>();
        for (DocumentPart documentPart : documentDescriptor.getDocumentParts()) {
            if (documentPart.getParentIdentifier() != null) {
                groupedParts.computeIfAbsent(documentPart.getParentIdentifier(), k -> new ArrayList<>()).add(documentPart);
            }
        }

        for (Map.Entry<String, List<DocumentPart>> entry : groupedParts.entrySet()) {
            String parentId = entry.getKey();
            List<DocumentPart> children = entry.getValue();

            File targetDir = new File(new File(this.targetReportDir, "parts"), parentId);
            targetDir.mkdirs();
            File targetFile = new File(targetDir, "map_" + parentId + ".ditamap");

            String templateResourcePath = TEMPLATES_BOOKMAPS_BASE_DIR + SEPARATOR_SLASH + "intermediate-bookmap" + SEPARATOR_SLASH + "map_intermediate.ditamap.vt";

            Map<String, Object> extraContext = new HashMap<>();
            extraContext.put("parentId", parentId);
            extraContext.put("children", children);

            produceDita(documentDescriptor,
                    null,
                    new DocumentDescriptorReportAdapters(),
                    templateResourcePath,
                    targetFile,
                    extraContext);
        }
    }

    /**
     * Method for creating the bookMap for the final document. This bookMap contains references to each part bookMap.
     *
     * @param documentDescriptor the descriptor containing document-specific information for the report generation
     * @throws IOException if there is an error reading or writing report files
     */
    protected void createDocumentBookMap(DocumentDescriptor documentDescriptor) throws IOException {
        // Collect the file names of the generated part bookmaps.
        List<String> partBookMaps = new ArrayList<>();
        Set<String> processedParents = new HashSet<>();

        for (DocumentPart documentPart : documentDescriptor.getDocumentParts()) {
            if (documentPart.getParentIdentifier() != null) {
                String parentId = documentPart.getParentIdentifier();
                if (!processedParents.contains(parentId)) {
                    String bookMapFilename = "map_" + parentId + ".ditamap";
                    partBookMaps.add("parts/" + parentId + "/" + bookMapFilename);
                    processedParents.add(parentId);
                }
            } else {
                String bookMapFilename = "map_" + documentPart.getIdentifier() + ".ditamap";
                partBookMaps.add("parts/" + documentPart.getIdentifier() + "/" + bookMapFilename);
            }
        }

        // Specify the overall document bookmap template and target file.
        String templateResourcePath = TEMPLATES_BOOKMAPS_BASE_DIR + SEPARATOR_SLASH + TEMPLATE_GROUP_DOCUMENT_BOOKMAP + SEPARATOR_SLASH + "map_document.ditamap.vt";
        File targetFile = new File(this.targetReportDir, "map_" + documentDescriptor.getIdentifier() + "-document.ditamap");

        log.info("Producing Dita for template [{}]", templateResourcePath);

        // Build extra context with the list of part bookmaps.
        Map<String, Object> extraContext = new HashMap<>();
        extraContext.put("partBookMaps", partBookMaps);

        // Call the unified produceBookMapDita() method.
        produceDita(documentDescriptor,
                null,
                new DocumentDescriptorReportAdapters(),
                templateResourcePath,
                targetFile,
                extraContext);
    }

    /**
     * Creates the top-level static root bookmap ({@value #ROOT_BOOKMAP_FILENAME}) in {@link #targetReportDir} that
     * embeds {@code map_<documentIdentifier>-document.ditamap} into a complete DITA bookmap structure with title,
     * bookmeta, optional frontmatter/TOC, and optional backmatter/glossary.
     *
     * @param documentDescriptor the descriptor containing document-specific information for report generation
     * @throws IOException if there is an error reading or writing report files
     */
    protected void createRootBookMap(DocumentDescriptor documentDescriptor) throws IOException {
        final Map<String, String> docParams = documentDescriptor.getParams();

        String documentLanguage = documentDescriptor.getLanguage();
        if (documentLanguage == null || documentLanguage.trim().isEmpty()) {
            documentLanguage = "en";
        } else {
            documentLanguage = documentLanguage.trim();
        }

        final boolean enableToc = parseBooleanParam(docParams, PARAM_ENABLE_TOC, true);
        final boolean enableGlossary = parseBooleanParam(docParams, PARAM_ENABLE_GLOSSARY, true);

        final String rawGlossaryPath = (docParams != null) ? docParams.get(PARAM_GLOSSARY_PATH) : null;
        final String glossaryPathTemplate = (rawGlossaryPath != null && !rawGlossaryPath.trim().isEmpty())
                ? rawGlossaryPath.trim()
                : DEFAULT_GLOSSARY_PATH_TEMPLATE;
        final String resolvedGlossaryPath = glossaryPathTemplate.replace("${language}", documentLanguage);

        final String documentBookMapHref = "map_" + documentDescriptor.getIdentifier() + "-document.ditamap";
        final String templateResourcePath = TEMPLATES_BOOKMAPS_BASE_DIR + SEPARATOR_SLASH
                + TEMPLATE_GROUP_ROOT_BOOKMAP + SEPARATOR_SLASH + ROOT_BOOKMAP_FILENAME + ".vt";
        final File targetFile = new File(this.targetReportDir, ROOT_BOOKMAP_FILENAME);

        log.info("Producing Dita for template [{}]", templateResourcePath);

        final Map<String, Object> extraContext = new HashMap<>();
        extraContext.put("documentLanguage", StringEscapeUtils.escapeXml10(documentLanguage));
        extraContext.put("productName", resolveMetadataParam(docParams, "product.name"));
        extraContext.put("productVersion", resolveMetadataParam(docParams, "product.version"));
        extraContext.put("documentName", resolveMetadataParam(docParams, "document.name"));
        extraContext.put("documentId", resolveMetadataParam(docParams, "document.id"));
        extraContext.put("documentCopyrightYear", resolveMetadataParam(docParams, "document.copyright.year"));
        extraContext.put("organizationName", resolveMetadataParam(docParams, "organization.name"));
        extraContext.put("enableToc", enableToc);
        extraContext.put("enableGlossary", enableGlossary);
        extraContext.put("documentBookMapHref", StringEscapeUtils.escapeXml10(documentBookMapHref));
        extraContext.put("glossaryPath", StringEscapeUtils.escapeXml10(resolvedGlossaryPath));

        produceDita(documentDescriptor,
                null,
                new DocumentDescriptorReportAdapters(),
                templateResourcePath,
                targetFile,
                extraContext);
    }

    private static boolean parseBooleanParam(Map<String, String> params, String key, boolean defaultValue) {
        if (params == null) {
            return defaultValue;
        }
        final String value = params.get(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static String resolveMetadataParam(Map<String, String> params, String key) {
        if (params != null && params.get(key) != null) {
            return StringEscapeUtils.escapeXml10(params.get(key));
        }
        return "${" + key + "}";
    }

    protected void createImprint(DocumentDescriptor documentDescriptor) throws IOException {

        Map<String, TreeSet<String>> assetMap = createAssetNameToVersionMap(documentDescriptor);

        String templateResourcePath = TEMPLATES_GENERIC_BASE_DIR + "/imprint/tpc_imprint.dita.vt";
        File targetFile = new File(this.targetReportDir + "/imprint", "tpc_imprint.dita");

        log.info("Producing Dita for template [{}]", templateResourcePath);

        Map<String, Object> extraContext = new HashMap<>();
        extraContext.put("assetMap", assetMap);

        boolean excludeAssetsFromImprint = false;
        if (documentDescriptor.getParams() != null) {
            excludeAssetsFromImprint = Boolean.parseBoolean(documentDescriptor.getParams().get("excludeAssetsFromImprint"));
        }
        extraContext.put("excludeAssetsFromImprint", excludeAssetsFromImprint);

        produceDita(documentDescriptor,
                null,
                new DocumentDescriptorReportAdapters(),
                templateResourcePath,
                targetFile,
                extraContext);
    }

    private Map<String, TreeSet<String>> createAssetNameToVersionMap(DocumentDescriptor documentDescriptor) {
        Map<String, TreeSet<String>> assetMap = new TreeMap<>();
        for (DocumentPart documentPart : documentDescriptor.getDocumentParts()) {
            if (documentPart.getInventoryContexts() == null) {
                continue;
            }
            for (InventoryContext inventoryContext : documentPart.getInventoryContexts()) {
                for (AssetMetaData assetMetaData : inventoryContext.getInventory().getAssetMetaData()) {
                    if (assetMetaData.isPrimary()) {
                        String assetName = assetMetaData.get(AssetMetaData.Attribute.NAME);
                        String assetVersion = assetMetaData.get(AssetMetaData.Attribute.VERSION);

                        if (assetName == null || assetVersion == null) {
                            continue;
                        }

                        assetMap.computeIfAbsent(assetName, k -> new TreeSet<>()).add(assetVersion);
                    }
                }
            }
        }
        return assetMap;
    }

    /**
     * Adapter class for holding properties related to document report generation.
     * <p>This class acts as a container for properties associated with each inventory context. It allows dynamic
     * manipulation and management of properties during the report creation process.</p>
     */
    @Setter
    @Getter
    public static class DocumentDescriptorReportAdapters {

        private Map<String, Properties> propertiesMap = new HashMap<>();

        private DocumentDescriptorReportAdapters() {
        }
    }

    /**
     * Adds inventory-specific properties to the given {@link DocumentDescriptorReportAdapters} object.
     * This method loads the properties from the inventory's report properties file and adds them to the context used
     * in DITA creation.
     *
     * @param documentDescriptor the document descriptor used to extract inventory contexts
     * @param adapters           the adapters object to which the properties will be added
     */
    private void addPropertiesToAdapter(DocumentDescriptor documentDescriptor, DocumentDescriptorReportAdapters adapters) {
        for (DocumentPart documentPart : documentDescriptor.getDocumentParts()) {
            if (documentPart.getInventoryContexts() == null || documentPart.getInventoryContexts().isEmpty()) {
                continue;
            }

            DocumentPartHandler handler = DocumentPartHandlerRegistry.getHandler(documentPart.getDocumentPartType());
            String propertiesFilename = handler.getPropertiesFilename();

            if (propertiesFilename != null) {
                final File targetDir = new File(new File(targetReportDir, "parts"), documentPart.getIdentifier());
                final File propertiesFile = new File(targetDir, propertiesFilename);
                final Properties properties = PropertiesUtils.loadPropertiesFile(propertiesFile, true);
                adapters.getPropertiesMap().put(documentPart.getIdentifier(), properties);
            }
        }
    }

    /**
     * Writes the generated reports based on the provided document descriptor and adapters.
     * <p>This method resolves Velocity template files and applies them to generate reports in the target report
     * directory. It iterates through all relevant templates and produces the final report output.</p>
     *
     * @param documentDescriptor the document descriptor containing the metadata for report generation
     * @param adapters           the adapters holding additional properties to be used in the templates
     * @param templateGroup      the group of templates to be applied for report generation
     * @param documentPart       the part of a document for which the report will be written
     * @throws IOException if there is an error reading templates or writing reports
     */
    protected void writeReports(DocumentDescriptor documentDescriptor, DocumentPart documentPart,
                                DocumentDescriptorReportAdapters adapters, String templateGroup)
            throws IOException {

        addPropertiesToAdapter(documentDescriptor, adapters);

        final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        final String vtClasspathResourcePattern = TEMPLATES_BOOKMAPS_BASE_DIR + SEPARATOR_SLASH + templateGroup + SEPARATOR_SLASH + PATTERN_ANY_VT;
        final Resource[] resources = resolver.getResources(vtClasspathResourcePattern);
        final Resource parentResource = resolver.getResource(TEMPLATES_BOOKMAPS_BASE_DIR);
        final String parentPath = parentResource.getURI().toASCIIString();

        for (Resource r : resources) {
            String filePath = r.getURI().toASCIIString();
            String path = filePath.replace(parentPath, "");
            filePath = TEMPLATES_BOOKMAPS_BASE_DIR + path;
            String originalFileName = Objects.requireNonNull(r.getFilename()).replace(".vt", "");

            // Modify filename only if it starts with "map_"
            String targetFileName;
            if (originalFileName.startsWith("map_")) {
                targetFileName = "map_" + documentPart.getIdentifier() + ".ditamap";
            } else {
                targetFileName = originalFileName;
            }

            File relPath = new File(path.replace("/" + templateGroup + "/", "")).getParentFile();
            final File targetReportPath = new File(new File(new File(this.targetReportDir, "parts"), documentPart.getIdentifier()), new File(relPath, targetFileName).toString());

            produceDita(documentDescriptor, documentPart, adapters, filePath, targetReportPath);
        }
    }

    /**
     * Produces a DITA report by applying a Velocity template to the given context data and writing the result to the target file.
     *
     * @param documentDescriptor   the document descriptor containing the metadata for report generation
     * @param adapters             the adapters containing properties to be used in the report
     * @param templateResourcePath the path to the Velocity template resource
     * @param target               the file where the generated report will be saved
     * @param documentPart         the part of the document for which the bookMap will be generated
     * @throws IOException if there is an error during the report generation process
     */
    private void produceDita(DocumentDescriptor documentDescriptor,
                             DocumentPart documentPart,
                             DocumentDescriptorReportAdapters adapters,
                             String templateResourcePath,
                             File target,
                             Map<String, Object> extraContext) throws IOException {

        log.info("Producing Dita for template [{}]", templateResourcePath);
        final Properties properties = new Properties();
        properties.put(Velocity.RESOURCE_LOADERS, "class, file");
        properties.put("resource.loader.class.class", ClasspathResourceLoader.class.getName());
        properties.put(Velocity.INPUT_ENCODING, FileUtils.ENCODING_UTF_8);

        final VelocityEngine velocityEngine = new VelocityEngine(properties);
        final Template template = velocityEngine.getTemplate(templateResourcePath);
        final StringWriter sw = new StringWriter();
        final VelocityContext context = new VelocityContext();
        final ReportUtils reportUtils = new ReportUtils();
        reportUtils.setContext(context);
        reportUtils.setLang(documentDescriptor.getLanguage());

        // Add common context entries.
        context.put("targetReportDir", this.targetReportDir);
        context.put("RegExUtils", RegExUtils.class);
        context.put("utils", reportUtils);
        context.put("Double", Double.class);
        context.put("Float", Float.class);
        context.put("String", String.class);

        context.put("documentDescriptor", documentDescriptor);
        if (documentPart != null) {
            context.put("documentPart", documentPart);
            List<String> customContentFiles = documentPart.getCustomContentFiles();
            if (!customContentFiles.isEmpty()) {
                List<String> customFiles = new ArrayList<>();
                for (String filePath : customContentFiles) {
                    customFiles.add(new File(filePath).getName());
                }
                context.put("customFiles", customFiles);
            } else if (documentPart.getContent() != null && !documentPart.getContent().isEmpty()) {
                context.put("customFiles", Collections.singletonList("tpc_custom-content.dita"));
                context.put("title", documentPart.getContent().get("title"));
                context.put("body", documentPart.getContent().get("body"));
            }
        }
        context.put("documentDescriptorReportAdapters", adapters);

        // Add any additional context provided.
        if (extraContext != null) {
            for (Map.Entry<String, Object> entry : extraContext.entrySet()) {
                context.put(entry.getKey(), entry.getValue());
            }
        }

        template.merge(context, sw);

        FileUtils.write(target, sw.toString(), "UTF-8");
    }

    /**
     * Overloaded produceBookMapDita() for cases where no extra context is required.
     *
     * @param documentDescriptor   the document descriptor containing the metadata for report generation
     * @param documentPart         the part of the document for which the bookMap will be generated
     * @param adapters             the adapters containing properties to be used in the report
     * @param templateResourcePath the path to the Velocity template resource
     * @param target               the file where the generated report will be saved
     */
    private void produceDita(DocumentDescriptor documentDescriptor,
                             DocumentPart documentPart,
                             DocumentDescriptorReportAdapters adapters,
                             String templateResourcePath,
                             File target) throws IOException {
        produceDita(documentDescriptor, documentPart, adapters, templateResourcePath, target, Collections.emptyMap());
    }
}


