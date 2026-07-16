package com.eleventech.qrbarcodeservice.model;

import java.util.Arrays;

public class DecodedCode {

    private String type;
    private String content;
    private int pageNumber;
    private int rotationApplied;
    private double[] boundingBox;

    public DecodedCode() {
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public int getRotationApplied() {
        return rotationApplied;
    }

    public void setRotationApplied(int rotationApplied) {
        this.rotationApplied = rotationApplied;
    }

    public double[] getBoundingBox() {
        return boundingBox;
    }

    public void setBoundingBox(double[] boundingBox) {
        this.boundingBox = boundingBox;
    }

    @Override
    public String toString() {
        return "DecodedCode{" +
                "type='" + type + '\'' +
                ", content='" + content + '\'' +
                ", pageNumber=" + pageNumber +
                ", rotationApplied=" + rotationApplied +
                ", boundingBox=" + Arrays.toString(boundingBox) +
                '}';
    }
}