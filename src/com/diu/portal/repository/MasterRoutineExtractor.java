package com.diu.portal.repository;

import com.diu.portal.model.Course;
import com.diu.portal.model.Faculty;
import com.diu.portal.model.MasterRoutine;
import com.diu.portal.model.MasterRoutineEntry;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * MasterRoutineExtractor — multi-format automatic extraction and diagnostic validation engine
 * for centralized CSE Department semester master routines.
 *
 * Supported extraction pipelines (pure JDK + Windows WinRT OS OCR where applicable):
 *   1. Excel OOXML (.xlsx): multi-sheet reader with sharedStrings, numeric Excel time/date
 *      conversion, and merged-cell matrix propagation.
 *   2. Legacy Excel / HTML / XML (.xls): SpreadsheetML XML, HTML-table exports, TSV/CSV exports,
 *      and best-effort Windows Excel COM conversion fallback.
 *   3. CSV / TSV / TXT (.csv, .tsv, .txt): RFC-4180 quoted tabular or grid extraction.
 *   4. PDF (.pdf): native FlateDecode stream + BT/ET operator + ToUnicode CMap text/table
 *      reconstruction, with automatic Windows WinRT PdfDocument + OcrEngine fallback for scanned PDFs.
 *   5. Images (.png, .jpg, .jpeg, .bmp, .gif, .webp): Windows WinRT OcrEngine bounding-box
 *      row/column reconstruction.
 *
 * Strictly avoids fabricating uncertain schedule fields: incomplete or OCR-derived uncertain
 * items are flagged with concrete warnings for Admin review before publishing.
 */
public final class MasterRoutineExtractor {

    public static final class ExtractionResult {
        public final List<MasterRoutineEntry> entries = new ArrayList<>();
        public final String extractionMethod;
        public final String logSummary;
        public final boolean uncertainSource;

        public ExtractionResult(String extractionMethod, String logSummary, boolean uncertainSource) {
            this.extractionMethod = extractionMethod;
            this.logSummary = logSummary;
            this.uncertainSource = uncertainSource;
        }
    }

    private static final class TableSheet {
        final String name;
        final List<List<String>> rows = new ArrayList<>();
        final List<MergedSpan> mergedSpans = new ArrayList<>();

        TableSheet(String name) {
            this.name = name != null ? name : "";
        }
    }

    private static final class MergedSpan {
        final int r1, c1, r2, c2;

        MergedSpan(int r1, int c1, int r2, int c2) {
            this.r1 = r1;
            this.c1 = c1;
            this.r2 = r2;
            this.c2 = c2;
        }
    }

    private enum ColRole {
        BATCH, SECTION, BATCH_SECTION, COURSE_CODE, COURSE_NAME,
        FACULTY_NAME, FACULTY_ID, DAY, DATE, TIME, START_TIME, END_TIME, ROOM, SEMESTER, DEPT
    }

    private static final Pattern COURSE_CODE_PATTERN =
            Pattern.compile("\\b([A-Z]{2,5})\\s*[- ]?\\s*(\\d{3,4}[A-Z]?)\\b");
    private static final Pattern TIME_RANGE_PATTERN =
            Pattern.compile("(\\d{1,2}[:.]\\d{2}\\s*(?:AM|PM|am|pm)?)\\s*(?:-|to|–|—)\\s*(\\d{1,2}[:.]\\d{2}\\s*(?:AM|PM|am|pm)?)");
    private static final Pattern SINGLE_TIME_PATTERN =
            Pattern.compile("\\b(\\d{1,2}[:.]\\d{2}\\s*(?:AM|PM|am|pm)?)\\b");
    private static final Pattern ISO_DATE_PATTERN =
            Pattern.compile("\\b(20\\d{2}-\\d{2}-\\d{2})\\b");
    private static final Pattern BATCH_SEC_PAIR_PATTERN =
            Pattern.compile("(?i)\\b(?:batch\\s*[:#-]?\\s*)?(\\d{2,4})(?:\\s*[-_/]\\s*|\\s+sec(?:tion)?\\s*[:#-]?\\s*)(?!(?:AM|PM)\\b)([A-Z0-9]{1,5})\\b");
    private static final Pattern BATCH_WORD_PATTERN =
            Pattern.compile("(?i)\\bbatch\\s*[:#-]?\\s*([A-Z0-9]{2,6})\\b");
    private static final Pattern SECTION_WORD_PATTERN =
            Pattern.compile("(?i)\\bsec(?:tion)?\\s*[:#-]?\\s*([A-Z0-9_]{1,8})\\b");
    private static final Pattern FAC_ID_PATTERN =
            Pattern.compile("\\b(FAC[-_]?\\d+|T\\d{3,5})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROOM_PATTERN =
            Pattern.compile("\\b(?:Room\\s*[:#-]?\\s*)?((?:AB|KT|DSC|SAC|NAC|DM|DT|B|C|R|LAB)[A-Z0-9]{0,3}[- ]\\d{2,4}[A-Z]?|Room[- ]?\\d{2,4}[A-Z]?)\\b",
                    Pattern.CASE_INSENSITIVE);

    private MasterRoutineExtractor() {
    }

    public static boolean isMasterRoutineSupportedFile(File file) {
        if (file == null || !file.exists() || !file.isFile() || file.length() == 0) return false;
        String lower = file.getName().toLowerCase(Locale.ROOT);
        return lower.endsWith(".xlsx") || lower.endsWith(".xls") || lower.endsWith(".xml")
                || lower.endsWith(".csv") || lower.endsWith(".tsv") || lower.endsWith(".txt")
                || lower.endsWith(".pdf")
                || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".bmp") || lower.endsWith(".gif") || lower.endsWith(".webp");
    }

    public static ExtractionResult extractMasterRoutine(File sourceFile,
                                                        String masterRoutineId,
                                                        String department,
                                                        String semester,
                                                        String academicYear,
                                                        List<Course> dbCourses,
                                                        List<Faculty> dbFaculty) throws IOException {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new FileNotFoundException("Routine file not found.");
        }
        String nameLower = sourceFile.getName().toLowerCase(Locale.ROOT);
        ExtractionResult result;
        List<TableSheet> sheets = new ArrayList<>();
        List<String> rawLines = new ArrayList<>();
        String method;
        StringBuilder log = new StringBuilder();
        boolean uncertainSource = false;

        if (nameLower.endsWith(".xlsx")) {
            method = "OOXML Spreadsheet (.xlsx) Parser";
            sheets = parseXlsxFile(sourceFile, log);
        } else if (nameLower.endsWith(".xls") || nameLower.endsWith(".xml")) {
            String head = readPrefixText(sourceFile, 4096).toLowerCase(Locale.ROOT);
            if (head.contains("<html") || head.contains("<table") || head.contains("<tr")) {
                method = "HTML Table Excel (.xls) Parser";
                sheets = parseHtmlTableSheet(Files.readString(sourceFile.toPath(), StandardCharsets.UTF_8), "Sheet1");
            } else if (head.contains("<workbook") || head.contains("schemas-microsoft-com:office:spreadsheet")) {
                method = "SpreadsheetML XML (.xls) Parser";
                sheets = parseSpreadsheetMlXml(sourceFile, log);
            } else if (head.startsWith("pk")) {
                method = "OOXML (.xlsx-stream in .xls) Parser";
                sheets = parseXlsxFile(sourceFile, log);
            } else if (isLikelyTextContent(sourceFile)) {
                method = "Delimited Text Excel (.xls) Parser";
                sheets = parseDelimitedFileToSheet(sourceFile);
            } else {
                // Binary OLE2 .xls -> try Windows Excel COM converter if installed cleanly
                File converted = tryConvertLegacyXlsViaCom(sourceFile, log);
                if (converted != null && converted.exists()) {
                    try {
                        method = "Microsoft Excel COM + OOXML (.xlsx) Parser";
                        sheets = parseXlsxFile(converted, log);
                    } finally {
                        converted.delete();
                    }
                } else {
                    method = "Legacy Binary (.xls) Inspection";
                    uncertainSource = true;
                    rawLines = extractReadableTextRuns(sourceFile);
                    log.append("Binary .xls OLE2 file could not be opened automatically cleanly; manual review/CSV/XLSX export recommended.");
                }
            }
        } else if (nameLower.endsWith(".csv") || nameLower.endsWith(".tsv") || nameLower.endsWith(".txt")) {
            method = nameLower.endsWith(".tsv") ? "Structured TSV Parser"
                    : (nameLower.endsWith(".csv") ? "Structured CSV Parser" : "Text Routine Parser");
            sheets = parseDelimitedFileToSheet(sourceFile);
            if (sheets.isEmpty() || maxColCount(sheets.get(0)) <= 1) {
                rawLines = Files.readAllLines(sourceFile.toPath(), StandardCharsets.UTF_8);
            }
        } else if (nameLower.endsWith(".pdf")) {
            PdfExtraction pdfOut = extractPdfLines(sourceFile, log);
            if (pdfOut.usedOcr) {
                method = "PDF Render (WinRT PdfDocument) + Windows OCR";
                uncertainSource = true;
            } else {
                method = "PDF Content Stream + FlateDecode Parser";
            }
            rawLines = pdfOut.lines;
            for (String ln : rawLines) {
                if (ln.contains("\t") || ln.contains("|")) {
                    // Also construct sheet view from aligned PDF table columns
                    if (sheets.isEmpty()) sheets.add(new TableSheet("PDF_Table"));
                    sheets.get(0).rows.add(Arrays.asList(ln.split("\\t|\\s*\\|\\s*")));
                }
            }
        } else {
            // Image format (.png, .jpg, .jpeg, .bmp, .gif, .webp) -> Windows WinRT OCR
            method = "Windows WinRT OCR (Image Extractor)";
            uncertainSource = true;
            rawLines = extractImageLinesViaWinRtOcr(sourceFile, log);
            for (String ln : rawLines) {
                if (ln.contains("\t")) {
                    if (sheets.isEmpty()) sheets.add(new TableSheet("OCR_Table"));
                    sheets.get(0).rows.add(Arrays.asList(ln.split("\\t")));
                }
            }
        }

        List<MasterRoutineEntry> parsed = new ArrayList<>();
        if (!sheets.isEmpty()) {
            for (TableSheet sheet : sheets) {
                parsed.addAll(extractEntriesFromSheet(
                        sheet, masterRoutineId, department, semester, academicYear, uncertainSource));
            }
        }
        if (parsed.isEmpty() && !rawLines.isEmpty()) {
            parsed.addAll(extractEntriesFromTextLines(
                    rawLines, masterRoutineId, department, semester, academicYear, uncertainSource));
        }

        analyzeAndValidateEntries(parsed, dbCourses, dbFaculty);

        log.append("Method=").append(method)
                .append("; Extracted=").append(parsed.size()).append(" entry/entries");
        if (uncertainSource) {
            log.append(" (OCR/binary extraction flags unconfirmed items for Admin review)");
        }

        result = new ExtractionResult(method, log.toString(), uncertainSource);
        result.entries.addAll(parsed);
        return result;
    }

    // =========================================================================
    //  1. EXCEL .XLSX (PURE JAVA ZIP + XML DOM + MERGED CELL EXPANSION)
    // =========================================================================

    private static List<TableSheet> parseXlsxFile(File file, StringBuilder log) throws IOException {
        List<TableSheet> sheets = new ArrayList<>();
        try (ZipFile zip = new ZipFile(file, StandardCharsets.UTF_8)) {
            List<String> sharedStrings = parseSharedStrings(zip);
            Map<String, String> relTargets = parseWorkbookRels(zip);
            List<Map.Entry<String, String>> orderedSheets = parseWorkbookSheetIndex(zip, relTargets);

            if (orderedSheets.isEmpty()) {
                Enumeration<? extends ZipEntry> en = zip.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (ze.getName().matches("xl/worksheets/sheet\\d+\\.xml")) {
                        orderedSheets.add(Map.entry(ze.getName(), ze.getName()));
                    }
                }
            }

            DocumentBuilder builder = secureXmlBuilder();
            for (Map.Entry<String, String> sheetRef : orderedSheets) {
                String entryPath = sheetRef.getValue();
                ZipEntry ze = zip.getEntry(entryPath);
                if (ze == null && !entryPath.startsWith("xl/")) {
                    ze = zip.getEntry("xl/" + entryPath);
                }
                if (ze == null) continue;

                TableSheet sheet = new TableSheet(sheetRef.getKey());
                try (InputStream is = zip.getInputStream(ze)) {
                    Document doc = builder.parse(is);
                    parseWorksheetXml(doc, sharedStrings, sheet);
                } catch (Exception ex) {
                    log.append("Sheet parse warning (").append(sheetRef.getKey()).append("): ").append(ex.getMessage()).append("; ");
                }
                if (!sheet.rows.isEmpty()) {
                    sheets.add(sheet);
                }
            }
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IOException("Failed to read .xlsx workbook: " + ex.getMessage(), ex);
        }
        return sheets;
    }

    private static List<String> parseSharedStrings(ZipFile zip) throws Exception {
        List<String> list = new ArrayList<>();
        ZipEntry ze = zip.getEntry("xl/sharedStrings.xml");
        if (ze == null) return list;
        DocumentBuilder builder = secureXmlBuilder();
        try (InputStream is = zip.getInputStream(ze)) {
            Document doc = builder.parse(is);
            NodeList siList = doc.getElementsByTagName("si");
            for (int i = 0; i < siList.getLength(); i++) {
                Element si = (Element) siList.item(i);
                NodeList tNodes = si.getElementsByTagName("t");
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < tNodes.getLength(); j++) {
                    sb.append(tNodes.item(j).getTextContent());
                }
                list.add(sb.toString());
            }
        }
        return list;
    }

    private static Map<String, String> parseWorkbookRels(ZipFile zip) throws Exception {
        Map<String, String> map = new HashMap<>();
        ZipEntry ze = zip.getEntry("xl/_rels/workbook.xml.rels");
        if (ze == null) return map;
        DocumentBuilder builder = secureXmlBuilder();
        try (InputStream is = zip.getInputStream(ze)) {
            Document doc = builder.parse(is);
            NodeList rels = doc.getElementsByTagName("Relationship");
            for (int i = 0; i < rels.getLength(); i++) {
                Element el = (Element) rels.item(i);
                String id = el.getAttribute("Id");
                String target = el.getAttribute("Target");
                if (!id.isEmpty() && !target.isEmpty()) {
                    String cleanTarget = target.startsWith("/") ? target.substring(1)
                            : (target.startsWith("xl/") ? target : "xl/" + target);
                    map.put(id, cleanTarget);
                }
            }
        }
        return map;
    }

    private static List<Map.Entry<String, String>> parseWorkbookSheetIndex(ZipFile zip, Map<String, String> rels) throws Exception {
        List<Map.Entry<String, String>> list = new ArrayList<>();
        ZipEntry ze = zip.getEntry("xl/workbook.xml");
        if (ze == null) return list;
        DocumentBuilder builder = secureXmlBuilder();
        try (InputStream is = zip.getInputStream(ze)) {
            Document doc = builder.parse(is);
            NodeList sheets = doc.getElementsByTagName("sheet");
            for (int i = 0; i < sheets.getLength(); i++) {
                Element el = (Element) sheets.item(i);
                String name = el.getAttribute("name");
                String rid = el.getAttribute("r:id");
                if (rid.isEmpty()) rid = el.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id");
                String target = rels.getOrDefault(rid, "xl/worksheets/sheet" + (i + 1) + ".xml");
                list.add(Map.entry(name, target));
            }
        }
        return list;
    }

    private static void parseWorksheetXml(Document doc, List<String> sharedStrings, TableSheet outSheet) {
        Map<Integer, Map<Integer, String>> grid = new TreeMap<>();
        int maxCol = 0;

        NodeList rowNodes = doc.getElementsByTagName("row");
        for (int r = 0; r < rowNodes.getLength(); r++) {
            Element rowEl = (Element) rowNodes.item(r);
            int rowIdx = r;
            String rAttr = rowEl.getAttribute("r");
            if (rAttr != null && !rAttr.isEmpty()) {
                try { rowIdx = Integer.parseInt(rAttr) - 1; } catch (NumberFormatException ignored) {}
            }
            NodeList cellNodes = rowEl.getElementsByTagName("c");
            int sequentialCol = 0;
            for (int c = 0; c < cellNodes.getLength(); c++) {
                Element cellEl = (Element) cellNodes.item(c);
                String ref = cellEl.getAttribute("r");
                int colIdx = (ref != null && !ref.isEmpty()) ? parseColIndexFromRef(ref) : sequentialCol;
                sequentialCol = colIdx + 1;
                maxCol = Math.max(maxCol, colIdx + 1);

                String val = readXlsxCellText(cellEl, sharedStrings);
                if (!val.isEmpty()) {
                    grid.computeIfAbsent(rowIdx, k -> new TreeMap<>()).put(colIdx, val);
                }
            }
        }

        // Parse merged cells and propagate header/span values cleanly
        NodeList merges = doc.getElementsByTagName("mergeCell");
        for (int m = 0; m < merges.getLength(); m++) {
            Element mEl = (Element) merges.item(m);
            String ref = mEl.getAttribute("ref");
            MergedSpan span = parseMergeSpan(ref);
            if (span != null) {
                outSheet.mergedSpans.add(span);
                maxCol = Math.max(maxCol, span.c2 + 1);
                String topLeft = "";
                if (grid.containsKey(span.r1) && grid.get(span.r1).containsKey(span.c1)) {
                    topLeft = grid.get(span.r1).get(span.c1);
                }
                if (!topLeft.isEmpty() && span.c2 - span.c1 <= 12 && span.r2 - span.r1 <= 20) {
                    // Only propagate vertically on row-label columns (c1 == c2) cleanly,
                    // while keeping horizontal merged span metadata for matrix time slots!
                    if (span.c1 == span.c2) {
                        for (int rr = span.r1 + 1; rr <= span.r2; rr++) {
                            grid.computeIfAbsent(rr, k -> new TreeMap<>()).putIfAbsent(span.c1, topLeft);
                        }
                    }
                }
            }
        }

        if (grid.isEmpty()) return;
        int lastRow = ((TreeMap<Integer, Map<Integer, String>>) grid).lastKey();
        for (int r = 0; r <= lastRow; r++) {
            List<String> rowList = new ArrayList<>(Collections.nCopies(maxCol, ""));
            Map<Integer, String> rowMap = grid.get(r);
            if (rowMap != null) {
                for (Map.Entry<Integer, String> e : rowMap.entrySet()) {
                    rowList.set(e.getKey(), e.getValue());
                }
            }
            outSheet.rows.add(rowList);
        }
    }

    private static String readXlsxCellText(Element cellEl, List<String> sharedStrings) {
        String type = cellEl.getAttribute("t");
        if ("inlineStr".equals(type)) {
            NodeList isNodes = cellEl.getElementsByTagName("t");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < isNodes.getLength(); i++) sb.append(isNodes.item(i).getTextContent());
            return sb.toString().trim();
        }
        NodeList vNodes = cellEl.getElementsByTagName("v");
        if (vNodes.getLength() == 0) return "";
        String raw = vNodes.item(0).getTextContent().trim();
        if ("s".equals(type)) {
            try {
                int idx = Integer.parseInt(raw);
                if (idx >= 0 && idx < sharedStrings.size()) return sharedStrings.get(idx).trim();
            } catch (NumberFormatException ignored) {}
        }
        // Check pure fractional numeric Excel time (0 < x < 1) -> HH:MM AM/PM
        if ((type == null || type.isEmpty() || "n".equals(type)) && raw.matches("0?\\.\\d+")) {
            try {
                double frac = Double.parseDouble(raw);
                if (frac > 0.0 && frac < 1.0) {
                    int totalMins = (int) Math.round(frac * 24.0 * 60.0);
                    int hh = (totalMins / 60) % 24;
                    int mm = totalMins % 60;
                    return formatTimeMinutes(hh * 60 + mm);
                }
            } catch (NumberFormatException ignored) {}
        }
        return raw;
    }

    private static int parseColIndexFromRef(String ref) {
        int col = 0;
        for (int i = 0; i < ref.length(); i++) {
            char ch = Character.toUpperCase(ref.charAt(i));
            if (ch >= 'A' && ch <= 'Z') {
                col = col * 26 + (ch - 'A' + 1);
            } else break;
        }
        return Math.max(0, col - 1);
    }

    private static int parseRowIndexFromRef(String ref) {
        String digits = ref.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try { return Math.max(0, Integer.parseInt(digits) - 1); } catch (NumberFormatException e) { return 0; }
    }

    private static MergedSpan parseMergeSpan(String ref) {
        if (ref == null || !ref.contains(":")) return null;
        String[] parts = ref.split(":");
        if (parts.length != 2) return null;
        return new MergedSpan(
                parseRowIndexFromRef(parts[0]), parseColIndexFromRef(parts[0]),
                parseRowIndexFromRef(parts[1]), parseColIndexFromRef(parts[1]));
    }

    // =========================================================================
    //  2. CSV / TSV / HTML / XML / LEGACY XLS / PDF / WINRT OCR EXTRACTORS
    // =========================================================================

    private static List<TableSheet> parseDelimitedFileToSheet(File file) throws IOException {
        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') content = content.substring(1);

        char delim = detectDelimiter(content);
        TableSheet sheet = new TableSheet(file.getName());
        sheet.rows.addAll(parseCsvGrid(content, delim));
        return sheet.rows.isEmpty() ? List.of() : List.of(sheet);
    }

    private static char detectDelimiter(String text) {
        String sample = text.length() > 4000 ? text.substring(0, 4000) : text;
        int commas = countOutsideQuotes(sample, ',');
        int tabs = countOutsideQuotes(sample, '\t');
        int semis = countOutsideQuotes(sample, ';');
        int pipes = countOutsideQuotes(sample, '|');
        if (tabs >= commas && tabs >= semis && tabs >= pipes && tabs > 0) return '\t';
        if (pipes >= commas && pipes >= semis && pipes > 0) return '|';
        if (semis > commas && semis > 0) return ';';
        return ',';
    }

    private static int countOutsideQuotes(String s, char target) {
        boolean inQ = false;
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"') inQ = !inQ;
            else if (!inQ && ch == target) count++;
        }
        return count;
    }

    private static List<List<String>> parseCsvGrid(String content, char delim) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cell.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == delim) {
                    currentRow.add(cell.toString().trim());
                    cell.setLength(0);
                } else if (ch == '\r' || ch == '\n') {
                    if (ch == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') i++;
                    currentRow.add(cell.toString().trim());
                    cell.setLength(0);
                    if (!isRowBlank(currentRow)) {
                        rows.add(currentRow);
                    }
                    currentRow = new ArrayList<>();
                } else {
                    cell.append(ch);
                }
            }
        }
        currentRow.add(cell.toString().trim());
        if (!isRowBlank(currentRow)) rows.add(currentRow);
        return rows;
    }

    private static List<TableSheet> parseSpreadsheetMlXml(File file, StringBuilder log) throws IOException {
        List<TableSheet> list = new ArrayList<>();
        try {
            DocumentBuilder builder = secureXmlBuilder();
            Document doc = builder.parse(file);
            NodeList wsNodes = doc.getElementsByTagName("Worksheet");
            for (int w = 0; w < wsNodes.getLength(); w++) {
                Element ws = (Element) wsNodes.item(w);
                String name = ws.getAttribute("ss:Name");
                if (name.isEmpty()) name = "Sheet" + (w + 1);
                TableSheet sheet = new TableSheet(name);
                NodeList rowNodes = ws.getElementsByTagName("Row");
                for (int r = 0; r < rowNodes.getLength(); r++) {
                    Element rowEl = (Element) rowNodes.item(r);
                    List<String> cells = new ArrayList<>();
                    NodeList childNodes = rowEl.getElementsByTagName("Cell");
                    for (int c = 0; c < childNodes.getLength(); c++) {
                        Element cEl = (Element) childNodes.item(c);
                        String idxAttr = cEl.getAttribute("ss:Index");
                        if (!idxAttr.isEmpty()) {
                            try {
                                int targetIdx = Integer.parseInt(idxAttr) - 1;
                                while (cells.size() < targetIdx) cells.add("");
                            } catch (NumberFormatException ignored) {}
                        }
                        cells.add(cEl.getTextContent().trim());
                    }
                    if (!isRowBlank(cells)) sheet.rows.add(cells);
                }
                if (!sheet.rows.isEmpty()) list.add(sheet);
            }
        } catch (Exception e) {
            log.append("SpreadsheetML XML parse warning: ").append(e.getMessage()).append("; ");
        }
        return list;
    }

    private static List<TableSheet> parseHtmlTableSheet(String html, String name) {
        TableSheet sheet = new TableSheet(name);
        Matcher trM = Pattern.compile("(?is)<tr[^>]*>(.*?)</tr>").matcher(html);
        while (trM.find()) {
            String rowHtml = trM.group(1);
            List<String> row = new ArrayList<>();
            Matcher tdM = Pattern.compile("(?is)<t[dh][^>]*>(.*?)</t[dh]>").matcher(rowHtml);
            while (tdM.find()) {
                String txt = tdM.group(1).replaceAll("(?is)<br\\s*/?>", "\n")
                        .replaceAll("(?is)<[^>]+>", " ")
                        .replace("&amp;", "&").replace("&nbsp;", " ")
                        .replace("&lt;", "<").replace("&gt;", ">")
                        .replaceAll("\\s+", " ").trim();
                row.add(txt);
            }
            if (!isRowBlank(row)) sheet.rows.add(row);
        }
        return sheet.rows.isEmpty() ? List.of() : List.of(sheet);
    }

    private static File tryConvertLegacyXlsViaCom(File xlsFile, StringBuilder log) {
        try {
            File tmpOut = Files.createTempFile("diu_xls_conv_", ".xlsx").toFile();
            tmpOut.delete();
            String ps = "$excel = $null; try { "
                    + "$excel = New-Object -ComObject Excel.Application; "
                    + "$excel.Visible = $false; $excel.DisplayAlerts = $false; "
                    + "$wb = $excel.Workbooks.Open('" + escapePs(xlsFile.getAbsolutePath()) + "', $null, $true); "
                    + "$wb.SaveAs('" + escapePs(tmpOut.getAbsolutePath()) + "', 51); "
                    + "$wb.Close($false); 'CONVERTED_OK' } catch { Write-Output $_.Exception.Message } "
                    + "finally { if ($excel) { $excel.Quit() } }";
            List<String> out = runPowerShell(ps, 20);
            if (tmpOut.exists() && tmpOut.length() > 0) return tmpOut;
            if (!out.isEmpty()) log.append("Excel COM fallback: ").append(String.join(" ", out)).append("; ");
        } catch (Exception ignored) {}
        return null;
    }

    // ---- PDF Native FlateDecode Stream + BT/ET Extractor & WinRT OCR Fallback ----

    private static final class PdfExtraction {
        final List<String> lines = new ArrayList<>();
        boolean usedOcr = false;
    }

    private static PdfExtraction extractPdfLines(File pdfFile, StringBuilder log) throws IOException {
        PdfExtraction out = new PdfExtraction();
        byte[] rawBytes = Files.readAllBytes(pdfFile.toPath());
        String latin = new String(rawBytes, StandardCharsets.ISO_8859_1);

        List<String> decodedStreams = new ArrayList<>();
        Map<String, String> toUnicode = new HashMap<>();

        Matcher sm = Pattern.compile("stream\\r?\\n(.*?)\\r?\\n?endstream", Pattern.DOTALL).matcher(latin);
        while (sm.find()) {
            int start = sm.start(1);
            int end = sm.end(1);
            if (end <= start) continue;
            byte[] slice = Arrays.copyOfRange(rawBytes, start, end);
            String streamHeaderWindow = latin.substring(Math.max(0, sm.start() - 256), sm.start());
            boolean isFlate = streamHeaderWindow.contains("/FlateDecode") || streamHeaderWindow.contains("/Fl");

            byte[] plainBytes = isFlate ? tryInflate(slice) : slice;
            if (plainBytes == null) plainBytes = slice;
            String textStream = new String(plainBytes, StandardCharsets.ISO_8859_1);

            if (textStream.contains("beginbfchar") || textStream.contains("beginbfrange")) {
                parseToUnicodeMap(textStream, toUnicode);
            }
            if (textStream.contains("BT") && (textStream.contains("Tj") || textStream.contains("TJ"))) {
                decodedStreams.add(textStream);
            }
        }

        List<String> textLines = new ArrayList<>();
        for (String stream : decodedStreams) {
            extractLinesFromPdfContentStream(stream, toUnicode, textLines);
        }

        boolean looksReadable = hasScheduleSignals(textLines);
        if (looksReadable) {
            out.lines.addAll(textLines);
            return out;
        }

        // Stage B: Scanned PDF or compressed font PDF -> Windows WinRT PdfDocument + OcrEngine!
        List<String> ocrLines = extractPdfPagesViaWinRtOcr(pdfFile, log);
        if (!ocrLines.isEmpty()) {
            out.usedOcr = true;
            out.lines.addAll(ocrLines);
        } else if (!textLines.isEmpty()) {
            out.lines.addAll(textLines);
        } else {
            out.usedOcr = true;
            log.append("PDF contained no readable text or OCR output.");
        }
        return out;
    }

    private static byte[] tryInflate(byte[] compressed) {
        for (boolean nowrap : new boolean[]{false, true}) {
            Inflater inflater = new Inflater(nowrap);
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                inflater.setInput(compressed);
                byte[] buf = new byte[4096];
                while (!inflater.finished()) {
                    int n = inflater.inflate(buf);
                    if (n == 0) {
                        if (inflater.needsInput()) break;
                        if (inflater.needsDictionary()) break;
                    } else {
                        baos.write(buf, 0, n);
                    }
                }
                if (baos.size() > 0) return baos.toByteArray();
            } catch (Exception ignored) {
            } finally {
                inflater.end();
            }
        }
        return null;
    }

    private static void parseToUnicodeMap(String cmap, Map<String, String> out) {
        Matcher mChar = Pattern.compile("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>").matcher(cmap);
        while (mChar.find()) {
            String srcHex = mChar.group(1).toUpperCase(Locale.ROOT);
            String dstHex = mChar.group(2);
            out.put(srcHex, decodeUtf16Hex(dstHex));
        }
    }

    private static String decodeUtf16Hex(String hex) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 3 < hex.length(); i += 4) {
            int cp = Integer.parseInt(hex.substring(i, i + 4), 16);
            sb.append((char) cp);
        }
        if (sb.length() == 0 && hex.length() == 2) {
            sb.append((char) Integer.parseInt(hex, 16));
        }
        return sb.toString();
    }

    private static void extractLinesFromPdfContentStream(String stream,
                                                         Map<String, String> toUnicode,
                                                         List<String> outLines) {
        // Reconstruct text chunks grouped by Y coordinate so multi-column PDF tables preserve columns
        final class PdfChunk {
            final double x, y;
            final String text;
            PdfChunk(double x, double y, String text) { this.x = x; this.y = y; this.text = text; }
        }
        List<PdfChunk> chunks = new ArrayList<>();

        Matcher btM = Pattern.compile("BT\\b(.*?)\\bET", Pattern.DOTALL).matcher(stream);
        while (btM.find()) {
            String block = btM.group(1);
            double curX = 0, curY = 0;
            StringBuilder lineBuf = new StringBuilder();

            // Tokenize operators row-by-row inside BT..ET
            Pattern opPat = Pattern.compile(
                    "([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+Tm"
                            + "|([-+]?\\d*\\.?\\d+)\\s+([-+]?\\d*\\.?\\d+)\\s+T[dD]"
                            + "|\\((?:\\\\.|[^\\\\()])*\\)\\s*(?:Tj|')"
                            + "|<[0-9A-Fa-f\\s]+>\\s*Tj"
                            + "|\\[(?:[^\\[\\]]|\\((?:\\\\.|[^\\\\()])*\\))*\\]\\s*TJ"
                            + "|\\bT\\*", Pattern.DOTALL);
            Matcher om = opPat.matcher(block);
            while (om.find()) {
                String tok = om.group();
                if (om.group(5) != null && om.group(6) != null) {
                    if (lineBuf.length() > 0) {
                        chunks.add(new PdfChunk(curX, curY, lineBuf.toString().trim()));
                        lineBuf.setLength(0);
                    }
                    curX = Double.parseDouble(om.group(5));
                    curY = Double.parseDouble(om.group(6));
                } else if (om.group(7) != null && om.group(8) != null) {
                    if (lineBuf.length() > 0) {
                        chunks.add(new PdfChunk(curX, curY, lineBuf.toString().trim()));
                        lineBuf.setLength(0);
                    }
                    curX += Double.parseDouble(om.group(7));
                    curY += Double.parseDouble(om.group(8));
                } else if (tok.equals("T*")) {
                    if (lineBuf.length() > 0) {
                        chunks.add(new PdfChunk(curX, curY, lineBuf.toString().trim()));
                        lineBuf.setLength(0);
                    }
                    curY -= 12.0;
                } else if (tok.startsWith("[")) {
                    // TJ array
                    Matcher inner = Pattern.compile("\\(((?:\\\\.|[^\\\\()])*)\\)|<([0-9A-Fa-f\\s]+)>").matcher(tok);
                    while (inner.find()) {
                        if (inner.group(1) != null) lineBuf.append(unescapePdfString(inner.group(1)));
                        else if (inner.group(2) != null) lineBuf.append(decodePdfHexString(inner.group(2), toUnicode));
                    }
                } else if (tok.startsWith("<")) {
                    int end = tok.indexOf('>');
                    if (end > 1) lineBuf.append(decodePdfHexString(tok.substring(1, end), toUnicode));
                } else if (tok.startsWith("(")) {
                    int lastParen = tok.lastIndexOf(')');
                    if (lastParen > 1) lineBuf.append(unescapePdfString(tok.substring(1, lastParen)));
                }
            }
            if (lineBuf.length() > 0) {
                chunks.add(new PdfChunk(curX, curY, lineBuf.toString().trim()));
            }
        }

        if (chunks.isEmpty()) return;
        // Group chunks sharing similar Y within 3pt tolerance, sort top->bottom then left->right
        chunks.sort((a, b) -> {
            if (Math.abs(a.y - b.y) > 3.0) return Double.compare(b.y, a.y);
            return Double.compare(a.x, b.x);
        });

        List<PdfChunk> currentRow = new ArrayList<>();
        double anchorY = chunks.get(0).y;
        for (PdfChunk ch : chunks) {
            if (ch.text.isEmpty()) continue;
            if (Math.abs(ch.y - anchorY) > 3.0) {
                if (!currentRow.isEmpty()) outLines.add(joinPdfRowChunks(currentRow));
                currentRow = new ArrayList<>();
                anchorY = ch.y;
            }
            currentRow.add(ch);
        }
        if (!currentRow.isEmpty()) outLines.add(joinPdfRowChunks(currentRow));
    }

    private static String joinPdfRowChunks(List<?> rowObj) {
        StringBuilder sb = new StringBuilder();
        double prevEndX = -1e9;
        for (Object o : rowObj) {
            // Access via reflection-free typed copy: rowObj always PdfChunk inside same class
            String text;
            double x;
            try {
                var fx = o.getClass().getDeclaredField("x");
                var ft = o.getClass().getDeclaredField("text");
                fx.setAccessible(true);
                ft.setAccessible(true);
                x = fx.getDouble(o);
                text = (String) ft.get(o);
            } catch (Exception e) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append((x - prevEndX > 14.0) ? "\t" : " ");
            }
            sb.append(text);
            prevEndX = x + text.length() * 4.2;
        }
        return sb.toString().trim();
    }

    private static String unescapePdfString(String raw) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char nxt = raw.charAt(++i);
                switch (nxt) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case '(': case ')': case '\\': sb.append(nxt); break;
                    default:
                        if (nxt >= '0' && nxt <= '7') {
                            StringBuilder oct = new StringBuilder().append(nxt);
                            for (int k = 0; k < 2 && i + 1 < raw.length(); k++) {
                                char d = raw.charAt(i + 1);
                                if (d >= '0' && d <= '7') { oct.append(d); i++; } else break;
                            }
                            sb.append((char) Integer.parseInt(oct.toString(), 8));
                        } else {
                            sb.append(nxt);
                        }
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String decodePdfHexString(String hexRaw, Map<String, String> toUnicode) {
        String hex = hexRaw.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (hex.length() % 2 == 1) hex += "0";
        StringBuilder sb = new StringBuilder();
        if (!toUnicode.isEmpty() && hex.length() % 4 == 0) {
            boolean allMapped = true;
            StringBuilder mapped = new StringBuilder();
            for (int i = 0; i < hex.length(); i += 4) {
                String k = hex.substring(i, i + 4);
                String val = toUnicode.get(k);
                if (val == null) { allMapped = false; break; }
                mapped.append(val);
            }
            if (allMapped) return mapped.toString();
        }
        for (int i = 0; i < hex.length(); i += 2) {
            String byteHex = hex.substring(i, i + 2);
            if (toUnicode.containsKey(byteHex)) {
                sb.append(toUnicode.get(byteHex));
            } else {
                int v = Integer.parseInt(byteHex, 16);
                if (v >= 32 && v <= 126) sb.append((char) v);
            }
        }
        return sb.toString();
    }

    private static boolean hasScheduleSignals(List<String> lines) {
        if (lines.isEmpty()) return false;
        int signalLines = 0;
        for (String ln : lines) {
            if (COURSE_CODE_PATTERN.matcher(ln).find()
                    || TIME_RANGE_PATTERN.matcher(ln).find()
                    || findDayInText(ln) != null) {
                signalLines++;
            }
        }
        return signalLines >= 1;
    }

    private static List<String> extractImageLinesViaWinRtOcr(File imageFile, StringBuilder log) {
        String ps = winRtOcrPrelude()
                + "$path = '" + escapePs(imageFile.getAbsolutePath()) + "';\n"
                + "$sf = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($path)) ([Windows.Storage.StorageFile]);\n"
                + "$stream = Await ($sf.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream]);\n"
                + "$dec = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder]);\n"
                + "$bmp = Await ($dec.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap]);\n"
                + "$res = Await ($ocr.RecognizeAsync($bmp)) ([Windows.Media.Ocr.OcrResult]);\n"
                + "EmitOcrLines $res;\n";
        List<String> lines = runPowerShell(ps, 25);
        if (lines.isEmpty()) log.append("WinRT Image OCR returned no readable text; ");
        return lines;
    }

    private static List<String> extractPdfPagesViaWinRtOcr(File pdfFile, StringBuilder log) {
        String ps = winRtOcrPrelude()
                + "[Windows.Data.Pdf.PdfDocument, Windows.Data.Pdf, ContentType=WindowsRuntime] | Out-Null;\n"
                + "$path = '" + escapePs(pdfFile.getAbsolutePath()) + "';\n"
                + "$sf = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($path)) ([Windows.Storage.StorageFile]);\n"
                + "$pdf = Await ([Windows.Data.Pdf.PdfDocument]::LoadFromFileAsync($sf)) ([Windows.Data.Pdf.PdfDocument]);\n"
                + "$maxPages = [Math]::Min($pdf.PageCount, 10);\n"
                + "for ($p = 0; $p -lt $maxPages; $p++) {\n"
                + "  $page = $pdf.GetPage($p);\n"
                + "  $mem = New-Object Windows.Storage.Streams.InMemoryRandomAccessStream;\n"
                + "  $opts = New-Object Windows.Data.Pdf.PdfPageRenderOptions;\n"
                + "  $opts.DestinationWidth = [uint32]([Math]::Min(2800, $page.Size.Width * 2.0));\n"
                + "  AwaitAction ($page.RenderToStreamAsync($mem, $opts));\n"
                + "  $mem.Seek(0);\n"
                + "  $dec = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($mem)) ([Windows.Graphics.Imaging.BitmapDecoder]);\n"
                + "  $bmp = Await ($dec.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap]);\n"
                + "  $res = Await ($ocr.RecognizeAsync($bmp)) ([Windows.Media.Ocr.OcrResult]);\n"
                + "  EmitOcrLines $res;\n"
                + "}\n";
        List<String> lines = runPowerShell(ps, 35);
        if (lines.isEmpty()) log.append("WinRT PDF OCR returned no readable text; ");
        return lines;
    }

    private static String winRtOcrPrelude() {
        return "$ErrorActionPreference = 'Stop';\n"
                + "Add-Type -AssemblyName System.Runtime.WindowsRuntime;\n"
                + "[Windows.Storage.StorageFile, Windows.Storage, ContentType=WindowsRuntime] | Out-Null;\n"
                + "[Windows.Graphics.Imaging.BitmapDecoder, Windows.Graphics.Imaging, ContentType=WindowsRuntime] | Out-Null;\n"
                + "[Windows.Media.Ocr.OcrEngine, Windows.Foundation, ContentType=WindowsRuntime] | Out-Null;\n"
                + "$asTaskOp = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0];\n"
                + "$asTaskAct = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncAction' })[0];\n"
                + "function Await($op, $t) { $task = $asTaskOp.MakeGenericMethod($t).Invoke($null, @($op)); $task.GetAwaiter().GetResult() }\n"
                + "function AwaitAction($act) { $task = $asTaskAct.Invoke($null, @($act)); $task.GetAwaiter().GetResult() }\n"
                + "$ocr = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages();\n"
                + "if ($ocr -eq $null) { throw 'WinRT OCR unavailable' }\n"
                + "function EmitOcrLines($res) {\n"
                + "  $words = @();\n"
                + "  foreach ($ln in $res.Lines) { foreach ($w in $ln.Words) { $words += $w } }\n"
                + "  if ($words.Count -eq 0) { return }\n"
                + "  $sorted = $words | Sort-Object @{Expression={ [Math]::Round($_.BoundingRect.Y / 10.0) }}, @{Expression={ $_.BoundingRect.X }};\n"
                + "  $curRow = @(); $anchorY = $sorted[0].BoundingRect.Y;\n"
                + "  function FlushRow($arr) {\n"
                + "    if ($arr.Count -eq 0) { return }\n"
                + "    $arr = $arr | Sort-Object @{Expression={ $_.BoundingRect.X }};\n"
                + "    $sb = New-Object System.Text.StringBuilder; $prevRight = -1000.0;\n"
                + "    foreach ($w in $arr) {\n"
                + "      $gap = $w.BoundingRect.X - $prevRight;\n"
                + "      if ($sb.Length -gt 0) { if ($gap -gt ([Math]::Max(18.0, $w.BoundingRect.Height * 1.15))) { [void]$sb.Append(\"`t\") } else { [void]$sb.Append(' ') } }\n"
                + "      [void]$sb.Append($w.Text);\n"
                + "      $prevRight = $w.BoundingRect.X + $w.BoundingRect.Width;\n"
                + "    }\n"
                + "    Write-Output ($sb.ToString().Trim());\n"
                + "  }\n"
                + "  foreach ($w in $sorted) {\n"
                + "    if ([Math]::Abs($w.BoundingRect.Y - $anchorY) -gt ([Math]::Max(12.0, $w.BoundingRect.Height * 0.7))) {\n"
                + "      FlushRow $curRow; $curRow = @(); $anchorY = $w.BoundingRect.Y;\n"
                + "    }\n"
                + "    $curRow += $w;\n"
                + "  }\n"
                + "  FlushRow $curRow;\n"
                + "}\n";
    }

    private static List<String> runPowerShell(String scriptBody, int timeoutSec) {
        List<String> lines = new ArrayList<>();
        Path tempPs = null;
        try {
            tempPs = Files.createTempFile("diu_ocr_", ".ps1");
            Files.writeString(tempPs, scriptBody, StandardCharsets.UTF_8);
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", tempPs.toAbsolutePath().toString());
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) lines.add(line.trim());
                }
            }
            proc.waitFor(timeoutSec, TimeUnit.SECONDS);
            if (proc.isAlive()) proc.destroyForcibly();
        } catch (Exception ignored) {
        } finally {
            if (tempPs != null) {
                try { Files.deleteIfExists(tempPs); } catch (IOException ignored) {}
            }
        }
        return lines;
    }

    // =========================================================================
    //  3. TIMETABLE & TABULAR EXTRACTION LOGIC (NO GUESSING!)
    // =========================================================================

    private static List<MasterRoutineEntry> extractEntriesFromSheet(TableSheet sheet,
                                                                    String masterRoutineId,
                                                                    String department,
                                                                    String semester,
                                                                    String academicYear,
                                                                    boolean uncertainSource) {
        List<MasterRoutineEntry> entries = new ArrayList<>();
        if (sheet == null || sheet.rows.isEmpty()) return entries;

        // Detect Timetable Matrix / Grid headers first (rows with >= 2 time-slot columns like 08:30-10:00)
        for (int r = 0; r < Math.min(sheet.rows.size(), 15); r++) {
            List<String> row = sheet.rows.get(r);
            if (detectTimeSlotHeaderRow(row).size() >= 2) {
                extractFromTimetableMatrix(sheet, masterRoutineId, department, semester, academicYear, uncertainSource, entries);
                if (!entries.isEmpty()) return entries;
                break;
            }
        }

        // Next scan for Header-Mapped Tabular Row(s)
        int headerRowIdx = -1;
        Map<Integer, ColRole> colRoles = Map.of();
        for (int r = 0; r < Math.min(sheet.rows.size(), 15); r++) {
            Map<Integer, ColRole> mapped = detectHeaderColumns(sheet.rows.get(r));
            if (mapped.size() >= 3 && (mapped.containsValue(ColRole.COURSE_CODE)
                    || mapped.containsValue(ColRole.COURSE_NAME)
                    || mapped.containsValue(ColRole.TIME)
                    || mapped.containsValue(ColRole.DAY))) {
                headerRowIdx = r;
                colRoles = mapped;
                break;
            }
        }

        if (headerRowIdx >= 0) {
            extractFromTabularRows(sheet, headerRowIdx + 1, colRoles, masterRoutineId,
                    department, semester, academicYear, uncertainSource, entries);
            if (!entries.isEmpty()) return entries;
        }

        // Retry Timetable Matrix layout across remaining rows if time headers appeared deeper in the sheet
        extractFromTimetableMatrix(sheet, masterRoutineId, department, semester, academicYear, uncertainSource, entries);
        if (!entries.isEmpty()) return entries;

        // Fallback: examine flat row strings for explicit course/day/time lines
        List<String> joinedRows = new ArrayList<>();
        for (List<String> row : sheet.rows) {
            String j = String.join(" | ", row).trim();
            if (!j.isEmpty()) joinedRows.add(j);
        }
        extractEntriesFromTextLines(joinedRows, masterRoutineId, department, semester, academicYear, uncertainSource)
                .forEach(entries::add);
        return entries;
    }

    private static Map<Integer, ColRole> detectHeaderColumns(List<String> row) {
        Map<Integer, ColRole> roles = new LinkedHashMap<>();
        for (int c = 0; c < row.size(); c++) {
            String cell = row.get(c) != null ? row.get(c).toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ") : "";
            if (cell.isEmpty()) continue;
            if (cell.matches(".*batch.*sec.*") || cell.equals("class/section") || cell.equals("batch_section")) {
                roles.put(c, ColRole.BATCH_SECTION);
            } else if (cell.contains("batch") || cell.contains("cohort") || cell.contains("intake")) {
                roles.put(c, ColRole.BATCH);
            } else if (cell.equals("sec") || cell.startsWith("section") || cell.equals("group")) {
                roles.put(c, ColRole.SECTION);
            } else if (cell.contains("course code") || cell.equals("code") || cell.equals("course id") || cell.equals("subject code")) {
                roles.put(c, ColRole.COURSE_CODE);
            } else if (cell.contains("course name") || cell.contains("course title") || cell.equals("subject") || cell.equals("title")) {
                roles.put(c, ColRole.COURSE_NAME);
            } else if (cell.equals("course") && !roles.containsValue(ColRole.COURSE_CODE)) {
                roles.put(c, ColRole.COURSE_CODE);
            } else if (cell.contains("faculty id") || cell.contains("teacher id") || cell.contains("fac id") || cell.contains("initial")) {
                roles.put(c, ColRole.FACULTY_ID);
            } else if (cell.contains("faculty") || cell.contains("teacher") || cell.contains("instructor") || cell.contains("lecturer")) {
                roles.put(c, ColRole.FACULTY_NAME);
            } else if (cell.equals("day") || cell.contains("class day") || cell.contains("day of week") || cell.equals("weekday")) {
                roles.put(c, ColRole.DAY);
            } else if (cell.equals("date") || cell.contains("class date") || cell.contains("specific date")) {
                roles.put(c, ColRole.DATE);
            } else if (cell.equals("start") || cell.contains("start time") || cell.equals("from time")) {
                roles.put(c, ColRole.START_TIME);
            } else if (cell.equals("end") || cell.contains("end time") || cell.equals("to time")) {
                roles.put(c, ColRole.END_TIME);
            } else if (cell.contains("time") || cell.contains("slot") || cell.equals("period")) {
                roles.put(c, ColRole.TIME);
            } else if (cell.contains("room") || cell.contains("venue") || cell.contains("classroom")) {
                roles.put(c, ColRole.ROOM);
            } else if (cell.contains("semester") || cell.equals("term")) {
                roles.put(c, ColRole.SEMESTER);
            } else if (cell.contains("dept") || cell.contains("department")) {
                roles.put(c, ColRole.DEPT);
            }
        }
        return roles;
    }

    private static void extractFromTabularRows(TableSheet sheet,
                                               int startRow,
                                               Map<Integer, ColRole> colRoles,
                                               String masterRoutineId,
                                               String department,
                                               String semester,
                                               String academicYear,
                                               boolean uncertainSource,
                                               List<MasterRoutineEntry> out) {
        for (int r = startRow; r < sheet.rows.size(); r++) {
            List<String> row = sheet.rows.get(r);
            if (isRowBlank(row)) continue;

            // Detect repeated header rows across multi-section sheets
            Map<Integer, ColRole> possibleNewHeader = detectHeaderColumns(row);
            if (possibleNewHeader.size() >= 3 && possibleNewHeader.containsValue(ColRole.COURSE_CODE)
                    && (possibleNewHeader.containsValue(ColRole.TIME) || possibleNewHeader.containsValue(ColRole.DAY))) {
                colRoles = possibleNewHeader;
                continue;
            }

            MasterRoutineEntry entry = newEntrySkeleton(masterRoutineId, department, semester, academicYear);
            String combinedTime = "";
            String rawCourseVal = "";
            String rawFacVal = "";

            for (Map.Entry<Integer, ColRole> ce : colRoles.entrySet()) {
                int col = ce.getKey();
                if (col >= row.size()) continue;
                String val = row.get(col) != null ? row.get(col).trim() : "";
                if (val.isEmpty()) continue;

                switch (ce.getValue()) {
                    case BATCH:
                        entry.setBatch(MasterRoutineEntry.normalizeBatch(val));
                        break;
                    case SECTION:
                        String normSec = MasterRoutineEntry.normalizeSection(val);
                        // Also split if section cell says "252-A"
                        applyBatchSectionTokenIfCombined(entry, normSec);
                        break;
                    case BATCH_SECTION:
                        applyBatchSectionTokenIfCombined(entry, val);
                        break;
                    case COURSE_CODE:
                        rawCourseVal = val;
                        splitCourseCodeAndName(val, entry);
                        break;
                    case COURSE_NAME:
                        if (entry.getCourseName().isEmpty()) entry.setCourseName(val);
                        break;
                    case FACULTY_NAME:
                        rawFacVal = val;
                        splitFacultyNameAndId(val, entry);
                        break;
                    case FACULTY_ID:
                        if (entry.getFacultyId().isEmpty()) entry.setFacultyId(val);
                        break;
                    case DAY:
                        DayOfWeek dow = RoutineFileParser.parseDayOfWeek(val);
                        if (dow != null) {
                            entry.setDayOfWeek(dow);
                        } else {
                            String iso = parseFlexibleIsoDate(val);
                            if (iso != null) entry.setSpecificDate(iso);
                        }
                        break;
                    case DATE:
                        String iso = parseFlexibleIsoDate(val);
                        if (iso != null) {
                            entry.setSpecificDate(iso);
                        } else {
                            DayOfWeek maybeDow = RoutineFileParser.parseDayOfWeek(val);
                            if (maybeDow != null) entry.setDayOfWeek(maybeDow);
                        }
                        break;
                    case TIME:
                        combinedTime = val;
                        break;
                    case START_TIME:
                        entry.setStartTime(normalizeTimeToken(val));
                        break;
                    case END_TIME:
                        entry.setEndTime(normalizeTimeToken(val));
                        break;
                    case ROOM:
                        entry.setRoom(val);
                        break;
                    case DEPT:
                        if (!val.isEmpty()) entry.setDepartment(val.toUpperCase(Locale.ROOT));
                        break;
                    default:
                        break;
                }
            }

            if (!combinedTime.isEmpty()) {
                applyTimeRangeToken(combinedTime, entry);
            }
            // If course column had only a title or code without matching, preserve raw text
            if (entry.getCourseCode().isEmpty() && !rawCourseVal.isEmpty()) {
                entry.setCourseName(rawCourseVal);
            }
            if (entry.getFacultyName().isEmpty() && !rawFacVal.isEmpty()) {
                entry.setFacultyName(rawFacVal);
            }

            // Skip banner/divider rows with virtually no schedule data
            if (entry.getCourseCode().isEmpty() && entry.getCourseName().isEmpty()
                    && entry.getStartTime().isEmpty() && entry.getBatch().isEmpty()) {
                continue;
            }
            entry.setRawSourceSnippet(String.join(" | ", row));
            if (uncertainSource) entry.getWarnings().add("UNVERIFIED_OCR");
            out.add(entry);
        }
    }

    private static void extractFromTimetableMatrix(TableSheet sheet,
                                                   String masterRoutineId,
                                                   String department,
                                                   String semester,
                                                   String academicYear,
                                                   boolean uncertainSource,
                                                   List<MasterRoutineEntry> out) {
        // Parse sheet name hints ONLY if explicitly structured (e.g. "Batch 252", "252-A", "Sunday")
        DayOfWeek sheetDayHint = findDayInText(sheet.name);
        String sheetBatchHint = extractBatchHintFromBanner(sheet.name);
        String sheetSectionHint = extractSectionHintFromBanner(sheet.name);

        DayOfWeek activeDay = sheetDayHint;
        String activeBatch = sheetBatchHint;
        String activeSection = sheetSectionHint;

        Map<Integer, String[]> activeTimeCols = new LinkedHashMap<>();
        int matrixBatchCol = -1;
        int matrixSecCol = -1;
        int matrixBatchSecCol = -1;
        int matrixDayCol = -1;

        for (int r = 0; r < sheet.rows.size(); r++) {
            List<String> row = sheet.rows.get(r);
            if (isRowBlank(row)) continue;

            // Check if this row is a Time-Slot Matrix Header (>= 2 columns matching time ranges)
            Map<Integer, String[]> detectedTimeCols = detectTimeSlotHeaderRow(row);
            if (detectedTimeCols.size() >= 2) {
                activeTimeCols = detectedTimeCols;
                Map<Integer, ColRole> hdrRoles = detectHeaderColumns(row);
                matrixBatchCol = findRoleCol(hdrRoles, ColRole.BATCH);
                matrixSecCol = findRoleCol(hdrRoles, ColRole.SECTION);
                matrixBatchSecCol = findRoleCol(hdrRoles, ColRole.BATCH_SECTION);
                matrixDayCol = findRoleCol(hdrRoles, ColRole.DAY);
                continue;
            }

            // Check single-banner context row (e.g. "Batch 252 - Section A", "SUNDAY")
            String rowJoined = String.join(" ", row).trim();
            if (nonEmptyCellCount(row) <= 2) {
                DayOfWeek d = findDayInText(rowJoined);
                if (d != null) activeDay = d;
                String b = extractBatchHintFromBanner(rowJoined);
                if (!b.isEmpty()) activeBatch = b;
                String s = extractSectionHintFromBanner(rowJoined);
                if (!s.isEmpty()) activeSection = s;
                if (d != null || !b.isEmpty() || !s.isEmpty()) continue;
            }

            if (activeTimeCols.isEmpty()) continue;

            // Extract row-level Day & Batch/Section from explicit matrix label columns first, then heuristics
            DayOfWeek rowDay = activeDay;
            String rowBatch = activeBatch;
            String rowSec = activeSection;

            if (matrixDayCol >= 0 && matrixDayCol < row.size()) {
                DayOfWeek d = findDayInText(row.get(matrixDayCol));
                if (d != null) rowDay = d;
            }
            if (matrixBatchCol >= 0 && matrixBatchCol < row.size() && !row.get(matrixBatchCol).trim().isEmpty()) {
                rowBatch = MasterRoutineEntry.normalizeBatch(row.get(matrixBatchCol));
            }
            if (matrixSecCol >= 0 && matrixSecCol < row.size() && !row.get(matrixSecCol).trim().isEmpty()) {
                rowSec = MasterRoutineEntry.normalizeSection(row.get(matrixSecCol));
            }
            if (matrixBatchSecCol >= 0 && matrixBatchSecCol < row.size() && !row.get(matrixBatchSecCol).trim().isEmpty()) {
                Matcher pm = BATCH_SEC_PAIR_PATTERN.matcher(row.get(matrixBatchSecCol).trim());
                if (pm.find()) {
                    rowBatch = pm.group(1).trim();
                    rowSec = pm.group(2).trim();
                }
            }

            for (int c = 0; c < row.size(); c++) {
                if (activeTimeCols.containsKey(c) || c == matrixBatchCol || c == matrixSecCol
                        || c == matrixBatchSecCol || c == matrixDayCol) {
                    continue;
                }
                String cell = row.get(c) != null ? row.get(c).trim() : "";
                if (cell.isEmpty()) continue;
                DayOfWeek d = findDayInText(cell);
                if (d != null) rowDay = d;
                Matcher pairM = BATCH_SEC_PAIR_PATTERN.matcher(cell);
                if (pairM.find()) {
                    rowBatch = pairM.group(1).trim();
                    rowSec = pairM.group(2).trim();
                } else {
                    String b = extractBatchHintFromBanner(cell);
                    if (!b.isEmpty()) rowBatch = b;
                    String s = extractSectionHintFromBanner(cell);
                    if (!s.isEmpty()) rowSec = s;
                    else if (matrixSecCol < 0 && cell.matches("^[A-Za-z0-9_]{1,6}$")
                            && rowDay != findDayInText(cell) && !cell.matches("^\\d{2,4}$")) {
                        rowSec = cell;
                    }
                }
            }

            // Now inspect every time-slot column cell on this row
            for (Map.Entry<Integer, String[]> tc : activeTimeCols.entrySet()) {
                int col = tc.getKey();
                if (col >= row.size()) continue;
                String cellText = row.get(col) != null ? row.get(col).trim() : "";
                if (cellText.isEmpty() || cellText.equalsIgnoreCase("BREAK") || cellText.equals("-")) continue;

                // Extend endTime across horizontal merged span if applicable!
                String startTime = tc.getValue()[0];
                String endTime = tc.getValue()[1];
                for (MergedSpan ms : sheet.mergedSpans) {
                    if (r >= ms.r1 && r <= ms.r2 && col == ms.c1 && ms.c2 > ms.c1) {
                        String[] endColSpan = activeTimeCols.get(ms.c2);
                        if (endColSpan != null && !endColSpan[1].isEmpty()) {
                            endTime = endColSpan[1];
                        }
                    }
                }

                // Multi-class stacked cells separated by "//" or blank line: handle each segment!
                String[] blocks = cellText.split("\\s*//\\s*|\\n\\s*\\n");
                for (String block : blocks) {
                    String bTrim = block.trim();
                    if (bTrim.isEmpty()) continue;

                    MasterRoutineEntry entry = newEntrySkeleton(masterRoutineId, department, semester, academicYear);
                    entry.setDayOfWeek(rowDay);
                    entry.setBatch(rowBatch);
                    entry.setSection(rowSec);
                    entry.setStartTime(startTime);
                    entry.setEndTime(endTime);
                    populateEntryFieldsFromFreeText(bTrim, entry);
                    entry.setRawSourceSnippet(cellText);
                    if (uncertainSource) entry.getWarnings().add("UNVERIFIED_OCR");
                    if (!entry.getCourseCode().isEmpty() || !entry.getRoom().isEmpty()) {
                        out.add(entry);
                    }
                }
            }
        }
    }

    private static int findRoleCol(Map<Integer, ColRole> map, ColRole role) {
        for (Map.Entry<Integer, ColRole> e : map.entrySet()) {
            if (e.getValue() == role) return e.getKey();
        }
        return -1;
    }

    private static Map<Integer, String[]> detectTimeSlotHeaderRow(List<String> row) {
        Map<Integer, String[]> slots = new LinkedHashMap<>();
        for (int c = 0; c < row.size(); c++) {
            String val = row.get(c) != null ? row.get(c).trim() : "";
            Matcher m = TIME_RANGE_PATTERN.matcher(val);
            if (m.find()) {
                slots.put(c, new String[]{ normalizeTimeToken(m.group(1)), normalizeTimeToken(m.group(2)) });
            }
        }
        return slots;
    }

    private static List<MasterRoutineEntry> extractEntriesFromTextLines(List<String> lines,
                                                                        String masterRoutineId,
                                                                        String department,
                                                                        String semester,
                                                                        String academicYear,
                                                                        boolean uncertainSource) {
        List<MasterRoutineEntry> out = new ArrayList<>();
        DayOfWeek currentDay = null;
        String currentBatch = "";
        String currentSection = "";

        for (String rawLine : lines) {
            if (rawLine == null) continue;
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            // Skip generic column header line
            String low = line.toLowerCase(Locale.ROOT);
            if ((low.contains("course") && low.contains("section") && low.contains("room"))
                    || (low.contains("batch") && low.contains("course") && low.contains("time"))) {
                continue;
            }

            // Update context headers when a short heading specifies Day or Batch/Section
            boolean hasCourse = COURSE_CODE_PATTERN.matcher(line).find();
            boolean hasTime = TIME_RANGE_PATTERN.matcher(line).find();
            if (!hasCourse && !hasTime) {
                DayOfWeek d = findDayInText(line);
                if (d != null) currentDay = d;
                String b = extractBatchHintFromBanner(line);
                if (!b.isEmpty()) currentBatch = b;
                String s = extractSectionHintFromBanner(line);
                if (!s.isEmpty()) currentSection = s;
                continue;
            }

            MasterRoutineEntry entry = newEntrySkeleton(masterRoutineId, department, semester, academicYear);
            entry.setDayOfWeek(currentDay);
            entry.setBatch(currentBatch);
            entry.setSection(currentSection);

            // Split tabular line (tab or pipe or >= 2 commas) cleanly if delimited
            if (line.contains("\t") || line.contains("|")) {
                String[] parts = line.split("\\t|\\s*\\|\\s*");
                for (String part : parts) {
                    populateEntryFieldsFromFreeText(part.trim(), entry);
                }
            } else {
                populateEntryFieldsFromFreeText(line, entry);
            }

            entry.setRawSourceSnippet(line);
            if (uncertainSource) entry.getWarnings().add("UNVERIFIED_OCR");
            if (!entry.getCourseCode().isEmpty() || (hasTime && !entry.getBatch().isEmpty())) {
                out.add(entry);
            }
        }
        return out;
    }

    private static void populateEntryFieldsFromFreeText(String text, MasterRoutineEntry entry) {
        if (text == null || text.trim().isEmpty()) return;
        String clean = text.trim();

        Matcher dm = ISO_DATE_PATTERN.matcher(clean);
        if (dm.find() && entry.getSpecificDate().isEmpty()) {
            entry.setSpecificDate(dm.group(1));
        }
        DayOfWeek dow = findDayInText(clean);
        if (dow != null) {
            entry.setDayOfWeek(dow);
        }

        Matcher tm = TIME_RANGE_PATTERN.matcher(clean);
        if (tm.find()) {
            entry.setStartTime(normalizeTimeToken(tm.group(1)));
            entry.setEndTime(normalizeTimeToken(tm.group(2)));
        } else {
            Matcher stm = SINGLE_TIME_PATTERN.matcher(clean);
            if (stm.find() && entry.getStartTime().isEmpty()) {
                entry.setStartTime(normalizeTimeToken(stm.group(1)));
            }
        }

        Matcher cm = COURSE_CODE_PATTERN.matcher(clean);
        if (cm.find() && entry.getCourseCode().isEmpty()) {
            entry.setCourseCode(cm.group(1).toUpperCase(Locale.ROOT) + cm.group(2).toUpperCase(Locale.ROOT));
        }

        Matcher rm = ROOM_PATTERN.matcher(clean);
        if (rm.find() && entry.getRoom().isEmpty()) {
            entry.setRoom(rm.group(1).trim().toUpperCase(Locale.ROOT));
        }

        Matcher facIdM = FAC_ID_PATTERN.matcher(clean);
        if (facIdM.find() && entry.getFacultyId().isEmpty()) {
            entry.setFacultyId(facIdM.group(1).toUpperCase(Locale.ROOT));
        }

        String residual = TIME_RANGE_PATTERN.matcher(clean).replaceAll(" ");
        residual = SINGLE_TIME_PATTERN.matcher(residual).replaceAll(" ");
        residual = ISO_DATE_PATTERN.matcher(residual).replaceAll(" ");
        residual = COURSE_CODE_PATTERN.matcher(residual).replaceAll(" ");
        residual = ROOM_PATTERN.matcher(residual).replaceAll(" ");

        Matcher bsm = BATCH_SEC_PAIR_PATTERN.matcher(residual);
        if (bsm.find()) {
            entry.setBatch(bsm.group(1).trim());
            entry.setSection(bsm.group(2).trim());
        } else {
            String b = extractBatchHintFromBanner(residual);
            if (!b.isEmpty()) entry.setBatch(b);
            String s = extractSectionHintFromBanner(residual);
            if (!s.isEmpty()) entry.setSection(s);
        }

        // Capture residual faculty/course descriptive text ONLY when clearly tagged or multiline
        for (String linePart : clean.split("[\\r\\n]+")) {
            String p = linePart.trim();
            if (p.matches("(?i)^faculty\\s*[:#-].*")) {
                splitFacultyNameAndId(p.replaceFirst("(?i)^faculty\\s*[:#-]\\s*", ""), entry);
            } else if (p.matches("(?i)^(?:course\\s*name|title)\\s*[:#-].*")) {
                entry.setCourseName(p.replaceFirst("(?i)^(?:course\\s*name|title)\\s*[:#-]\\s*", "").trim());
            } else if (p.matches("(?i)^room\\s*[:#-].*")) {
                entry.setRoom(p.replaceFirst("(?i)^room\\s*[:#-]\\s*", "").trim());
            }
        }

        // Handle remaining descriptive text cleanly without misclassifying course titles as faculty names
        if (!clean.contains("|") && !clean.contains("\t")) {
            String stripped = residual;
            stripped = BATCH_SEC_PAIR_PATTERN.matcher(stripped).replaceAll("");
            stripped = BATCH_WORD_PATTERN.matcher(stripped).replaceAll("");
            stripped = SECTION_WORD_PATTERN.matcher(stripped).replaceAll("");
            stripped = FAC_ID_PATTERN.matcher(stripped).replaceAll("");
            stripped = stripped.replaceAll("(?i)\\b(sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b", "");
            stripped = stripped.replaceAll("[\\[\\]()|,;\\-]+", " ").replaceAll("\\s+", " ").trim();
            if (stripped.length() >= 3 && stripped.matches(".*[A-Za-z]{2,}.*") && !stripped.matches("^\\d+$")) {
                boolean hasAnyScheduleTokens = !entry.getCourseCode().isEmpty()
                        && (!entry.getStartTime().isEmpty() || !entry.getRoom().isEmpty() || entry.getDayOfWeek() != null);
                if (!entry.getCourseCode().isEmpty() && entry.getCourseName().isEmpty()
                        && !hasAnyScheduleTokens && !stripped.matches("(?i).*\\b(dr|prof|md|mr|ms|mrs|lecturer)\\b.*")) {
                    entry.setCourseName(stripped);
                } else if (entry.getFacultyName().isEmpty()) {
                    entry.setFacultyName(stripped);
                }
            }
        }
    }

    // =========================================================================
    //  4. DIAGNOSTIC VALIDATION, DB MATCHING, DUPLICATE & CONFLICT DETECTION
    // =========================================================================

    /**
     * Re-evaluates DB relationships (Course, Faculty) and detects ALL missing info,
     * duplicate classes, section/faculty/room time overlaps, and invalid time ranges.
     * Mutates entries in-place cleanly without inventing any schedule data.
     */
    public static void analyzeAndValidateEntries(List<MasterRoutineEntry> entries,
                                                 List<Course> dbCourses,
                                                 List<Faculty> dbFaculty) {
        if (entries == null) return;
        List<Course> courses = dbCourses != null ? dbCourses : List.of();
        List<Faculty> faculties = dbFaculty != null ? dbFaculty : List.of();

        // Pass 1: Clear old computed warnings (keep UNVERIFIED_OCR ONLY if not adminConfirmed), resolve exact DB keys
        for (MasterRoutineEntry e : entries) {
            boolean hadOcrFlag = !e.isAdminConfirmed() && e.getWarnings().contains("UNVERIFIED_OCR");
            e.getWarnings().clear();
            if (hadOcrFlag) e.getWarnings().add("UNVERIFIED_OCR");

            // Exact Course lookup (by normalized courseCode/courseId)
            String normCode = normalizeCode(e.getCourseCode());
            Course matchedCourse = null;
            if (!normCode.isEmpty()) {
                for (Course c : courses) {
                    if (normCode.equals(normalizeCode(c.getCourseId()))
                            || normCode.equals(normalizeCode(c.getCourseCode()))) {
                        matchedCourse = c;
                        break;
                    }
                }
            }
            if (matchedCourse != null) {
                e.setCourseId(matchedCourse.getCourseId());
                if (e.getCourseCode().isEmpty()) e.setCourseCode(matchedCourse.getCourseCode());
                if (e.getCourseName().isEmpty()) e.setCourseName(matchedCourse.getCourseName());
            } else {
                e.setCourseId(null);
            }

            // Strict unambiguous Faculty lookup (facultyId first, then full name; NEVER random guess)
            Faculty matchedFac = resolveFacultyUnambiguously(e, faculties);
            if (matchedFac != null) {
                e.setFacultyUserId(matchedFac.getUserId());
                if (e.getFacultyId().isEmpty()) e.setFacultyId(matchedFac.getFacultyId());
                if (e.getFacultyName().isEmpty() || !e.getFacultyId().isEmpty()) {
                    e.setFacultyName(matchedFac.getName());
                }
            } else {
                e.setFacultyUserId(null);
            }

            // Missing field diagnostics
            if (e.getBatch().isEmpty()) e.getWarnings().add("MISSING_BATCH");
            if (e.getSection().isEmpty()) e.getWarnings().add("MISSING_SECTION");
            if (e.getCourseCode().isEmpty()) e.getWarnings().add("MISSING_COURSE_CODE");
            else if (matchedCourse == null) e.getWarnings().add("COURSE_NOT_IN_DB");
            if (e.getCourseName().isEmpty()) e.getWarnings().add("MISSING_COURSE_NAME");

            if (e.getFacultyName().isEmpty() && e.getFacultyId().isEmpty()) {
                e.getWarnings().add("MISSING_FACULTY");
            } else if (matchedFac == null) {
                e.getWarnings().add("FACULTY_NOT_IN_DB");
            }

            if (e.getDayOfWeek() == null && e.getSpecificDate().isEmpty()) {
                e.getWarnings().add("MISSING_DAY_OR_DATE");
            }
            if (e.getStartTime().isEmpty()) e.getWarnings().add("MISSING_START_TIME");
            if (e.getEndTime().isEmpty()) e.getWarnings().add("MISSING_END_TIME");
            if (e.getRoom().isEmpty() || "TBD".equalsIgnoreCase(e.getRoom())) {
                e.getWarnings().add("MISSING_ROOM");
            }

            int[] range = parseTimeRangeMinutes(e.getStartTime(), e.getEndTime());
            if (!e.getStartTime().isEmpty() && !e.getEndTime().isEmpty() && range != null && range[1] <= range[0]) {
                e.getWarnings().add("INVALID_TIME_RANGE");
            }
        }

        // Pass 2: Pairwise Duplicate Class & Time Conflict checks (Section clash, Faculty clash, Room clash)
        for (int i = 0; i < entries.size(); i++) {
            MasterRoutineEntry a = entries.get(i);
            for (int j = i + 1; j < entries.size(); j++) {
                MasterRoutineEntry b = entries.get(j);
                if (!sameScheduleDayOrDate(a, b)) continue;

                String aCode = normalizeCode(a.getCourseCode());
                String bCode = normalizeCode(b.getCourseCode());
                String aSecKey = a.getCanonicalSectionKey().toUpperCase(Locale.ROOT);
                String bSecKey = b.getCanonicalSectionKey().toUpperCase(Locale.ROOT);

                boolean exactTimeMatch = !a.getStartTime().isEmpty()
                        && a.getStartTime().equalsIgnoreCase(b.getStartTime())
                        && a.getEndTime().equalsIgnoreCase(b.getEndTime());

                // Exact duplicate check: same Section + Day + Time + Course
                if (exactTimeMatch && !aSecKey.isEmpty() && aSecKey.equals(bSecKey)
                        && !aCode.isEmpty() && aCode.equals(bCode)) {
                    addWarningUnique(a, "DUPLICATE_CLASS");
                    addWarningUnique(b, "DUPLICATE_CLASS");
                    continue;
                }

                int[] ra = parseTimeRangeMinutes(a.getStartTime(), a.getEndTime());
                int[] rb = parseTimeRangeMinutes(b.getStartTime(), b.getEndTime());
                boolean overlap = (ra != null && rb != null && ra[0] < rb[1] && rb[0] < ra[1]) || exactTimeMatch;
                if (!overlap) continue;

                // Section time conflict (same Batch+Section has 2 classes overlapping)
                if (!aSecKey.isEmpty() && aSecKey.equals(bSecKey)) {
                    addWarningUnique(a, "TIME_CONFLICT_SECTION");
                    addWarningUnique(b, "TIME_CONFLICT_SECTION");
                }
                // Faculty time conflict (same teacher assigned 2 different classes at overlapping time)
                String aFacKey = facultyConflictKey(a);
                String bFacKey = facultyConflictKey(b);
                if (!aFacKey.isEmpty() && aFacKey.equals(bFacKey) && !aSecKey.equals(bSecKey)) {
                    addWarningUnique(a, "TIME_CONFLICT_FACULTY");
                    addWarningUnique(b, "TIME_CONFLICT_FACULTY");
                }
                // Room time conflict (same classroom allocated twice simultaneously)
                String aRoom = a.getRoom().toUpperCase(Locale.ROOT);
                String bRoom = b.getRoom().toUpperCase(Locale.ROOT);
                if (!aRoom.isEmpty() && !"TBD".equals(aRoom) && aRoom.equals(bRoom)) {
                    addWarningUnique(a, "TIME_CONFLICT_ROOM");
                    addWarningUnique(b, "TIME_CONFLICT_ROOM");
                }
            }
        }

        // Pass 3: Assign final confidenceStatus
        for (MasterRoutineEntry e : entries) {
            boolean fatalMissing = e.getBatch().isEmpty() || e.getSection().isEmpty()
                    || e.getCourseCode().isEmpty()
                    || (e.getDayOfWeek() == null && e.getSpecificDate().isEmpty())
                    || e.getStartTime().isEmpty();
            boolean hardError = e.getWarnings().contains("INVALID_TIME_RANGE")
                    || e.getWarnings().contains("DUPLICATE_CLASS");

            if (fatalMissing || hardError) {
                e.setConfidenceStatus(MasterRoutineEntry.CONF_ERROR);
            } else if (e.isAdminConfirmed()) {
                e.setConfidenceStatus(MasterRoutineEntry.CONF_VERIFIED);
            } else if (!e.getWarnings().isEmpty()) {
                e.setConfidenceStatus(MasterRoutineEntry.CONF_NEEDS_VERIFICATION);
            } else {
                e.setConfidenceStatus(MasterRoutineEntry.CONF_AUTO_EXTRACTED);
            }
        }
    }

    private static Faculty resolveFacultyUnambiguously(MasterRoutineEntry e, List<Faculty> faculties) {
        if (e.getFacultyUserId() != null) {
            for (Faculty f : faculties) {
                if (Objects.equals(e.getFacultyUserId(), f.getUserId())) return f;
            }
        }
        String fId = e.getFacultyId();
        if (!fId.isEmpty()) {
            for (Faculty f : faculties) {
                if (f.getFacultyId() != null && fId.equalsIgnoreCase(f.getFacultyId().trim())) return f;
            }
        }
        String fName = e.getFacultyName();
        if (!fName.isEmpty()) {
            String low = fName.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            for (Faculty f : faculties) {
                if (f.getName() != null && f.getName().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").equals(low)) {
                    return f;
                }
            }
            // Check exact unique substring match only if unambiguous (count == 1)
            if (low.length() >= 4) {
                List<Faculty> partial = new ArrayList<>();
                for (Faculty f : faculties) {
                    if (f.getName() != null && f.getName().toLowerCase(Locale.ROOT).contains(low)) {
                        partial.add(f);
                    }
                }
                if (partial.size() == 1) return partial.get(0);
            }
        }
        return null;
    }

    private static String facultyConflictKey(MasterRoutineEntry e) {
        if (e.getFacultyUserId() != null && !e.getFacultyUserId().isEmpty()) return "U:" + e.getFacultyUserId();
        if (!e.getFacultyId().isEmpty()) return "I:" + e.getFacultyId().toUpperCase(Locale.ROOT);
        if (!e.getFacultyName().isEmpty()) return "N:" + e.getFacultyName().toUpperCase(Locale.ROOT);
        return "";
    }

    private static boolean sameScheduleDayOrDate(MasterRoutineEntry a, MasterRoutineEntry b) {
        if (!a.getSpecificDate().isEmpty() && !b.getSpecificDate().isEmpty()) {
            return a.getSpecificDate().equals(b.getSpecificDate());
        }
        if (a.getDayOfWeek() != null && b.getDayOfWeek() != null) {
            return a.getDayOfWeek() == b.getDayOfWeek();
        }
        return false;
    }

    private static void addWarningUnique(MasterRoutineEntry e, String w) {
        if (!e.getWarnings().contains(w)) e.getWarnings().add(w);
    }

    // =========================================================================
    //  5. TEXT / TIME / DATE PARSING UTILITIES
    // =========================================================================

    public static int[] parseTimeRangeMinutes(String startStr, String endStr) {
        int s = parseTimeToMinutes(startStr);
        int e = parseTimeToMinutes(endStr);
        if (s < 0) return null;
        if (e < 0) e = s + 60;
        // Standard academic day heuristic: 01:00..06:59 without AM/PM when following morning start means PM
        if (endStr != null && !endStr.toUpperCase(Locale.ROOT).contains("AM")
                && !endStr.toUpperCase(Locale.ROOT).contains("PM") && e < s && e < 8 * 60) {
            e += 12 * 60;
        }
        return new int[]{s, e};
    }

    public static int parseTimeToMinutes(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return -1;
        String clean = timeStr.trim().toUpperCase(Locale.ROOT).replace('.', ':');
        Matcher m = Pattern.compile("^(\\d{1,2}):(\\d{2})(?:\\s*(AM|PM))?$").matcher(clean);
        if (!m.find()) return -1;
        try {
            int hh = Integer.parseInt(m.group(1));
            int mm = Integer.parseInt(m.group(2));
            String ampm = m.group(3);
            if ("PM".equals(ampm) && hh < 12) hh += 12;
            else if ("AM".equals(ampm) && hh == 12) hh = 0;
            else if (ampm == null && hh >= 1 && hh <= 6) hh += 12; // Academic hours 1-6 without AM/PM -> 13:00-18:00
            if (hh < 0 || hh > 23 || mm < 0 || mm > 59) return -1;
            return hh * 60 + mm;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String formatTimeMinutes(int mins) {
        int hh = (mins / 60) % 24;
        int mm = mins % 60;
        String ampm = hh >= 12 ? "PM" : "AM";
        int h12 = hh % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.ENGLISH, "%02d:%02d %s", h12, mm, ampm);
    }

    private static String normalizeTimeToken(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "";
        String t = raw.trim().replace('.', ':');
        int mins = parseTimeToMinutes(t);
        if (mins >= 0) return formatTimeMinutes(mins);
        return t;
    }

    private static void applyTimeRangeToken(String token, MasterRoutineEntry entry) {
        Matcher m = TIME_RANGE_PATTERN.matcher(token);
        if (m.find()) {
            if (entry.getStartTime().isEmpty()) entry.setStartTime(normalizeTimeToken(m.group(1)));
            if (entry.getEndTime().isEmpty()) entry.setEndTime(normalizeTimeToken(m.group(2)));
        } else {
            Matcher single = SINGLE_TIME_PATTERN.matcher(token);
            if (single.find() && entry.getStartTime().isEmpty()) {
                entry.setStartTime(normalizeTimeToken(single.group(1)));
            }
        }
    }

    private static void applyBatchSectionTokenIfCombined(MasterRoutineEntry entry, String val) {
        if (val == null || val.trim().isEmpty()) return;
        Matcher m = BATCH_SEC_PAIR_PATTERN.matcher(val.trim());
        if (m.find()) {
            if (entry.getBatch().isEmpty()) entry.setBatch(m.group(1).trim());
            entry.setSection(m.group(2).trim());
        } else if (entry.getSection().isEmpty()) {
            entry.setSection(MasterRoutineEntry.normalizeSection(val));
        }
    }

    private static void splitCourseCodeAndName(String raw, MasterRoutineEntry entry) {
        if (raw == null || raw.trim().isEmpty()) return;
        Matcher m = COURSE_CODE_PATTERN.matcher(raw);
        if (m.find()) {
            String code = m.group(1).toUpperCase(Locale.ROOT) + m.group(2).toUpperCase(Locale.ROOT);
            entry.setCourseCode(code);
            String remainder = raw.substring(m.end()).replaceFirst("^[\\s\\-:—|]+", "").trim();
            if (!remainder.isEmpty() && entry.getCourseName().isEmpty()) {
                entry.setCourseName(remainder);
            }
        } else {
            entry.setCourseCode(raw.trim());
        }
    }

    private static void splitFacultyNameAndId(String raw, MasterRoutineEntry entry) {
        if (raw == null || raw.trim().isEmpty()) return;
        Matcher fm = FAC_ID_PATTERN.matcher(raw);
        if (fm.find()) {
            entry.setFacultyId(fm.group(1).toUpperCase(Locale.ROOT));
            String stripped = raw.replace(fm.group(0), "").replaceAll("[()\\[\\]]", "").replaceAll("\\s+", " ").trim();
            if (!stripped.isEmpty()) entry.setFacultyName(stripped);
        } else {
            entry.setFacultyName(raw.trim());
        }
    }

    private static String extractBatchHintFromBanner(String text) {
        if (text == null) return "";
        Matcher m = BATCH_WORD_PATTERN.matcher(text);
        if (m.find()) return m.group(1).trim();
        Matcher pm = BATCH_SEC_PAIR_PATTERN.matcher(text);
        if (pm.find()) return pm.group(1).trim();
        return "";
    }

    private static String extractSectionHintFromBanner(String text) {
        if (text == null) return "";
        Matcher m = SECTION_WORD_PATTERN.matcher(text);
        if (m.find()) return m.group(1).trim();
        Matcher pm = BATCH_SEC_PAIR_PATTERN.matcher(text);
        if (pm.find()) return pm.group(2).trim();
        return "";
    }

    public static DayOfWeek findDayInText(String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile(
                        "(?i)\\b(sunday|sun|monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat)\\b")
                .matcher(text);
        if (m.find()) return RoutineFileParser.parseDayOfWeek(m.group(1));
        return null;
    }

    private static String parseFlexibleIsoDate(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String clean = raw.trim();
        try {
            return LocalDate.parse(clean).toString();
        } catch (Exception ignored) {}
        String[] fmts = {"dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy", "dd-MMM-yyyy", "dd MMM yyyy", "yyyy/MM/dd"};
        for (String pat : fmts) {
            try {
                return LocalDate.parse(clean, DateTimeFormatter.ofPattern(pat, Locale.ENGLISH)).toString();
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static String normalizeCode(String code) {
        return code == null ? "" : code.replaceAll("[\\s\\-_]+", "").toUpperCase(Locale.ROOT);
    }

    private static MasterRoutineEntry newEntrySkeleton(String masterRoutineId,
                                                       String department,
                                                       String semester,
                                                       String academicYear) {
        MasterRoutineEntry entry = new MasterRoutineEntry();
        entry.setEntryId("MRE-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT));
        entry.setMasterRoutineId(masterRoutineId);
        entry.setDepartment(department);
        entry.setSemester(semester);
        entry.setAcademicYear(academicYear);
        return entry;
    }

    private static DocumentBuilder secureXmlBuilder() throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
        dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        dbf.setNamespaceAware(false);
        return dbf.newDocumentBuilder();
    }

    private static String readPrefixText(File f, int maxBytes) throws IOException {
        byte[] buf = new byte[(int) Math.min(maxBytes, f.length())];
        try (InputStream is = new FileInputStream(f)) {
            int n = is.read(buf);
            return n > 0 ? new String(buf, 0, n, StandardCharsets.UTF_8) : "";
        }
    }

    private static boolean isLikelyTextContent(File f) throws IOException {
        byte[] buf = new byte[(int) Math.min(2048, f.length())];
        try (InputStream is = new FileInputStream(f)) {
            int n = is.read(buf);
            if (n <= 0) return false;
            int printable = 0;
            for (int i = 0; i < n; i++) {
                int b = buf[i] & 0xFF;
                if (b == 9 || b == 10 || b == 13 || (b >= 32 && b <= 126) || b >= 128) printable++;
            }
            return printable >= n * 0.90;
        }
    }

    private static List<String> extractReadableTextRuns(File f) throws IOException {
        byte[] all = Files.readAllBytes(f.toPath());
        List<String> runs = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (byte b : all) {
            int u = b & 0xFF;
            if (u >= 32 && u <= 126) sb.append((char) u);
            else {
                if (sb.length() >= 4) runs.add(sb.toString().trim());
                sb.setLength(0);
            }
        }
        if (sb.length() >= 4) runs.add(sb.toString().trim());
        return runs;
    }

    private static int maxColCount(TableSheet s) {
        int m = 0;
        for (List<String> r : s.rows) m = Math.max(m, r.size());
        return m;
    }

    private static boolean isRowBlank(List<String> row) {
        for (String c : row) {
            if (c != null && !c.trim().isEmpty()) return false;
        }
        return true;
    }

    private static int nonEmptyCellCount(List<String> row) {
        int c = 0;
        for (String s : row) if (s != null && !s.trim().isEmpty()) c++;
        return c;
    }

    private static String escapePs(String s) {
        return s == null ? "" : s.replace("'", "''");
    }
}
