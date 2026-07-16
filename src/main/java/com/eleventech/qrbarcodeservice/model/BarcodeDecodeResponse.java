package com.eleventech.qrbarcodeservice.model;

import java.util.List;

public class BarcodeDecodeResponse {

    private String fileName;
    private int totalCodesFound;
    private List<DecodedCode> codes;

    public BarcodeDecodeResponse() {
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getTotalCodesFound() {
        return totalCodesFound;
    }

    public void setTotalCodesFound(int totalCodesFound) {
        this.totalCodesFound = totalCodesFound;
    }

    public List<DecodedCode> getCodes() {
        return codes;
    }

    public void setCodes(List<DecodedCode> codes) {
        this.codes = codes;
    }
}