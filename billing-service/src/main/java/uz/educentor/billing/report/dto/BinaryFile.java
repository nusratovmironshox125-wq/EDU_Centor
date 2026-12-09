package uz.educentor.billing.report.dto;

public record BinaryFile(String fileName, String contentType, byte[] content) {
}
