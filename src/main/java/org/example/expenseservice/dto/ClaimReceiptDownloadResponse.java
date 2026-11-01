package org.example.expenseservice.dto;

public class ClaimReceiptDownloadResponse {

    private final byte[] fileContent;
    private final String fileName;
    private final String contentType;

    public ClaimReceiptDownloadResponse(
            byte[] fileContent,
            String fileName,
            String contentType) {

        this.fileContent = fileContent;
        this.fileName = fileName;
        this.contentType = contentType;
    }

    public byte[] getFileContent() {
        return fileContent;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }
}