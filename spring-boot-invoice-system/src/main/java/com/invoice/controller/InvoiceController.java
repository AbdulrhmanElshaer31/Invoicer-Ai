package com.invoice.controller;

import com.invoice.dto.request.GeneratedInvoiceRequest;
import com.invoice.dto.request.UploadedInvoiceRequest;
import com.invoice.dto.response.ApiResponse;
import com.invoice.dto.response.InvoiceResponse;
import com.invoice.entity.User;
import com.invoice.enums.InvoiceType;
import com.invoice.security.CurrentUser;
import com.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Invoice Controller
 * Handles CRUD operations for both generated and uploaded invoices.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    // ======================== GENERATED INVOICES ========================

    /**
     * Create a generated invoice
     * POST /api/invoices/generated
     */
    @PostMapping("/generated")
    public ResponseEntity<ApiResponse<InvoiceResponse>> createGenerated(
            @CurrentUser User user,
            @Valid @RequestBody GeneratedInvoiceRequest request
    ) {
        InvoiceResponse response = invoiceService.createGenerated(user.getId(), request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Invoice created successfully", response));
    }

    /**
     * Update a generated invoice
     * PUT /api/invoices/generated/{id}
     */
    @PutMapping("/generated/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> updateGenerated(
            @CurrentUser User user,
            @PathVariable Long id,
            @Valid @RequestBody GeneratedInvoiceRequest request
    ) {
        InvoiceResponse response = invoiceService.updateGenerated(user.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Invoice updated successfully", response));
    }

    /**
     * Get all generated invoices
     * GET /api/invoices/generated
     */
    @GetMapping("/generated")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getAllGenerated(
            @CurrentUser User user
    ) {
        List<InvoiceResponse> response = invoiceService.getByType(user.getId(), InvoiceType.GENERATED);
        return ResponseEntity.ok(ApiResponse.success("Generated invoices retrieved successfully", response));
    }

    // ======================== UPLOADED INVOICES ========================

    /**
     * Upload an invoice file
     * POST /api/invoices/uploaded
     */
    @PostMapping(value = "/uploaded", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<InvoiceResponse>> uploadInvoice(
            @CurrentUser User user,
            @RequestParam("file") MultipartFile file,
            @RequestParam("amount") String amount,
            @RequestParam("expenseTypeId") Long expenseTypeId,
            @RequestParam("paymentStatus") String paymentStatus,
            @RequestParam("transactionType") String transactionType,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "description", required = false) String description
    ) {
        // Build request from form parameters
        UploadedInvoiceRequest request = UploadedInvoiceRequest.builder()
                .name(name)
                .amount(new java.math.BigDecimal(amount))
                .expenseTypeId(expenseTypeId)
                .paymentStatus(com.invoice.enums.PaymentStatus.valueOf(paymentStatus))
                .transactionType(com.invoice.enums.TransactionType.valueOf(transactionType))
                .description(description)
                .build();

        InvoiceResponse response = invoiceService.uploadInvoice(user.getId(), file, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Invoice uploaded successfully", response));
    }

    /**
     * Get all uploaded invoices
     * GET /api/invoices/uploaded
     */
    @GetMapping("/uploaded")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getAllUploaded(
            @CurrentUser User user
    ) {
        List<InvoiceResponse> response = invoiceService.getByType(user.getId(), InvoiceType.UPLOADED);
        return ResponseEntity.ok(ApiResponse.success("Uploaded invoices retrieved successfully", response));
    }

    // ======================== COMMON OPERATIONS ========================

    /**
     * Get all invoices for current user
     * GET /api/invoices
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getAll(
            @CurrentUser User user
    ) {
        List<InvoiceResponse> response = invoiceService.getAllByUser(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Invoices retrieved successfully", response));
    }

    /**
     * Get invoice by ID
     * GET /api/invoices/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getById(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        InvoiceResponse response = invoiceService.getById(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Invoice retrieved successfully", response));
    }

    /**
     * Delete invoice (soft delete)
     * DELETE /api/invoices/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> delete(
            @CurrentUser User user,
            @PathVariable Long id
    ) {
        invoiceService.delete(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Invoice deleted successfully"));
    }

    /**
     * Preview invoice file (PDF or image)
     * GET /api/invoices/{id}/preview
     */
    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> previewFile(
            @CurrentUser User user,
            @PathVariable Long id
    ) throws MalformedURLException, IOException {
        Path filePath = invoiceService.getFilePath(user.getId(), id);
        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }

        // Determine content type
        String contentType = Files.probeContentType(filePath);
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filePath.getFileName() + "\"")
                .body(resource);
    }

    /**
     * Download invoice file
     * GET /api/invoices/{id}/download
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadFile(
            @CurrentUser User user,
            @PathVariable Long id
    ) throws MalformedURLException, IOException {
        Path filePath = invoiceService.getFilePath(user.getId(), id);
        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }

        String contentType = Files.probeContentType(filePath);
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filePath.getFileName() + "\"")
                .body(resource);
    }
}
