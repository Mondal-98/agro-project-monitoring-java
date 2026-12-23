package com.agro.projectmonitoring.service;

import org.apache.pdfbox.Loader;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipInputStream;

record ProjectDocumentFile(String name, String mediaType, byte[] content) {
    static ProjectDocumentFile read(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.length() > 255 || name.lastIndexOf('.') <= 0
                || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid file name");
        }
        if (file.isEmpty() || file.getSize() > 15L * 1024 * 1024) {
            throw new IllegalArgumentException("Each file must be nonempty and at most 15 MB");
        }
        String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        try {
            byte[] bytes = file.getBytes();
            var input = new ByteArrayInputStream(bytes);
            String type = switch (ext) {
                case "pdf" -> {
                    require(bytes.length > 5 && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"));
                    try (var pdf = Loader.loadPDF(bytes)) {
                        require(!pdf.isEncrypted() && pdf.getNumberOfPages() > 0);
                    }
                    yield "application/pdf";
                }
                case "png", "jpg", "jpeg" -> {
                    boolean png = ext.equals("png");
                    try (var stream = new MemoryCacheImageInputStream(input)) {
                        var readers = ImageIO.getImageReaders(stream);
                        require(readers.hasNext());
                        var reader = readers.next();
                        try {
                            require(reader.getFormatName().equalsIgnoreCase(png ? "PNG" : "JPEG"));
                            reader.setInput(stream);
                            require((long) reader.getWidth(0) * reader.getHeight(0) <= 25_000_000);
                            reader.read(0);
                        } finally {
                            reader.dispose();
                        }
                    }
                    yield png ? "image/png" : "image/jpeg";
                }
                case "doc", "xls" -> {
                    boolean word = ext.equals("doc");
                    try (var fs = new POIFSFileSystem(input);
                         var stream = fs.createDocumentInputStream(word ? "WordDocument" : "Workbook")) {
                        require(stream.available() >= 32);
                        int marker = stream.readUShort();
                        require(word ? marker == 0xa5ec : marker == 0x0809);
                    }
                    yield word ? "application/msword" : "application/vnd.ms-excel";
                }
                case "docx", "xlsx" -> {
                    boolean word = ext.equals("docx");
                    checkOfficeArchive(input, word);
                    yield "application/vnd.openxmlformats-officedocument."
                            + (word ? "wordprocessingml.document" : "spreadsheetml.sheet");
                }
                default -> throw new IOException();
            };
            return new ProjectDocumentFile(name, type, bytes);
        } catch (Exception invalid) {
            throw new IllegalArgumentException("Provide a valid PDF, DOC, DOCX, XLS, XLSX, JPG or PNG file");
        }
    }

    private static void require(boolean valid) throws IOException {
        if (!valid) throw new IOException();
    }

    private static void checkOfficeArchive(ByteArrayInputStream input, boolean word) throws Exception {
        String main = word ? "word/document.xml" : "xl/workbook.xml";
        boolean found = false;
        boolean types = false;
        boolean relations = false;
        int remaining = 64 * 1024 * 1024;
        int count = 0;
        try (var zip = new ZipInputStream(input)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                require(++count <= 4096);
                String path = entry.getName();
                require(!path.toLowerCase(Locale.ROOT).endsWith("vbaproject.bin"));
                byte[] data = zip.readNBytes(remaining + 1);
                remaining -= data.length;
                require(remaining >= 0);
                if (path.equals("[Content_Types].xml")) types = xmlRoot(data, "Types");
                if (path.equals("_rels/.rels")) relations = xmlRoot(data, "Relationships");
                if (path.equals(main)) {
                    require(!found);
                    found = xmlRoot(data, word ? "document" : "workbook");
                }
            }
        }
        require(found && types && relations);
    }

    private static boolean xmlRoot(byte[] data, String name) throws Exception {
        var factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        var xml = factory.createXMLStreamReader(new ByteArrayInputStream(data));
        try {
            require(xml.nextTag() == XMLStreamConstants.START_ELEMENT && name.equals(xml.getLocalName()));
            while (xml.hasNext()) xml.next();
            return true;
        } finally {
            xml.close();
        }
    }
}
